package app.muzik.data

import android.content.Context
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.muzik.MuzikApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val WORK_NAME = "listenbrainz"
private const val ENDPOINT = "https://api.listenbrainz.org/1/submit-listens"

@Entity(tableName = "pending_listens", indices = [Index("account")])
data class PendingListen(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val account: String,
    val listenedAt: Long,
    val title: String,
    val artist: String,
    val album: String?,
)

internal data class ScrobbleStatus(val enabled: Boolean, val error: String? = null)
private data class Authorization(val account: String, val token: String)
internal enum class ListenDelivery { DONE, RETRY, REJECTED }

internal class Scrobbles(private val app: MuzikApp) {
    private val preferences = app.getSharedPreferences("listenbrainz", Context.MODE_PRIVATE)
    private val changes = Mutex()

    @Volatile
    private var authorization = preferences.getString("token", null)?.let { token ->
        preferences.getString("account", null)?.let { Authorization(it, token) }
    }

    private val _status = MutableStateFlow(ScrobbleStatus(authorization != null))
    val status = _status.asStateFlow()
    val account get() = authorization?.account

    fun schedule() {
        if (authorization == null) return
        val request = OneTimeWorkRequestBuilder<ScrobbleWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    suspend fun configure(token: String?) = changes.withLock {
        require(token == null || validListenBrainzToken(token))
        if (token != authorization?.token) {
            val next = token?.let { Authorization(UUID.randomUUID().toString(), it) }
            check(withContext(Dispatchers.IO) {
                preferences.edit().putString("token", next?.token).putString("account", next?.account).commit()
            })
            authorization = next
            _status.value = ScrobbleStatus(next != null)
            WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME).result.await()
            app.dao.deleteListensExcept(next?.account.orEmpty())
        }
        _status.value = ScrobbleStatus(authorization != null)
        schedule()
    }

    suspend fun add(account: String, track: Track, listenedAt: Long) = changes.withLock {
        if (account != authorization?.account || track.title.isBlank() || track.artist.isBlank()) return@withLock
        app.dao.queueListen(PendingListen(account = account, listenedAt = listenedAt, title = track.title.take(500), artist = track.artist.take(500), album = track.album?.take(500)))
        schedule()
    }

    suspend fun send(): ListenDelivery {
        val current = authorization ?: return ListenDelivery.DONE
        val result = sendQueuedListens(app.dao, app.http, current.account, current.token) { authorization == current }
        if (authorization == current) {
            _status.value = ScrobbleStatus(
                true,
                if (result == ListenDelivery.REJECTED) "ListenBrainz rejected the request. Check the token. Queued listens stay on this phone." else null,
            )
        }
        return result
    }
}

internal fun validListenBrainzToken(token: String): Boolean =
    token.length in 1..200 && token.all { it in '!'..'~' }

internal suspend fun sendQueuedListens(
    dao: MusicDao,
    http: OkHttpClient,
    account: String,
    token: String,
    enabled: () -> Boolean,
): ListenDelivery {
    val client = http.newBuilder().followRedirects(false).build()
    while (enabled()) {
        val batch = dao.queuedListens(account)
        if (batch.isEmpty() || !enabled()) return ListenDelivery.DONE
        val request = Request.Builder().url(ENDPOINT)
            .header("Authorization", "Token $token")
            .header("User-Agent", "Muzik")
            .post(listenJson(batch).toRequestBody("application/json".toMediaType()))
            .build()
        val code = try {
            client.newCall(request).statusCode()
        } catch (_: IOException) {
            return ListenDelivery.RETRY
        }
        when {
            code in 200..299 -> dao.deleteListens(batch.map { it.id })
            code == 408 || code == 429 || code in 500..599 -> return ListenDelivery.RETRY
            else -> return ListenDelivery.REJECTED
        }
    }
    return ListenDelivery.DONE
}

private fun listenJson(batch: List<PendingListen>) = buildJsonObject {
    put("listen_type", if (batch.size == 1) "single" else "import")
    putJsonArray("payload") {
        for (listen in batch) addJsonObject {
            put("listened_at", listen.listenedAt)
            putJsonObject("track_metadata") {
                put("track_name", listen.title)
                put("artist_name", listen.artist)
                listen.album?.takeIf(String::isNotBlank)?.let { put("release_name", it) }
            }
        }
    }
}.toString()

private suspend fun Call.statusCode(): Int = suspendCancellableCoroutine { result ->
    result.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) = result.resumeWithException(e)
        override fun onResponse(call: Call, response: Response) = response.use { result.resume(it.code) }
    })
}

class ScrobbleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when ((applicationContext as MuzikApp).scrobbles.send()) {
        ListenDelivery.DONE -> Result.success()
        ListenDelivery.RETRY -> Result.retry()
        ListenDelivery.REJECTED -> Result.failure()
    }
}
