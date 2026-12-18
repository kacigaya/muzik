package app.muzik.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

private const val DOWNLOADS = "https://github.com/kacigaya/muzik/releases/download"

private fun release(tag: String, draft: Boolean = false, host: String = DOWNLOADS, body: String = "Notes ${tag.removePrefix("v")}"): String {
    val version = tag.removePrefix("v")
    return """{"tag_name":"$tag","draft":$draft,"body":"$body","assets":[
        {"name":"muzik-$version.apk","browser_download_url":"$host/$tag/muzik-$version.apk"},
        {"name":"SHA256SUMS.txt","browser_download_url":"$host/$tag/SHA256SUMS.txt"}]}"""
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdatesTest {
    @Test
    fun picksTheNewestStableReleaseAboveTheInstalledVersion() {
        val json = "[${release("v0.6.0")},${release("v0.10.0-alpha.1")},${release("v0.9.0")},${release("v0.11.0", draft = true)},${release("0.12.0")}]"
        val update = newestUpdate(json, "0.6.0")
        assertEquals("0.9.0", update?.version)
        assertEquals("$DOWNLOADS/v0.9.0/muzik-0.9.0.apk", update?.apkUrl)
        assertEquals("Notes 0.9.0", update?.notes)
        assertNull(newestUpdate(json, "0.9.0"))
    }

    @Test
    fun dropsTheInstallFooterFromTheNotes() {
        val body = "- New About page.\\r\\n\\r\\nRequires Android 8.0 or later. Install `muzik-0.9.0.apk` over the previous version. Use `SHA256SUMS.txt` to check the file."
        assertEquals("- New About page.", newestUpdate("[${release("v0.9.0", body = body)}]", "0.6.0")?.notes)
    }

    @Test
    fun offersPreReleasesOnlyToPreReleaseInstalls() {
        val json = "[${release("v0.7.0-alpha.2")},${release("v0.7.0-beta.1")}]"
        assertNull(newestUpdate(json, "0.6.0"))
        assertEquals("0.7.0-beta.1", newestUpdate(json, "0.7.0-alpha.1")?.version)
    }

    @Test
    fun ignoresAssetsOutsideTheRepository() {
        assertNull(newestUpdate("[${release("v0.9.0", host = "https://example.com/kacigaya/muzik/releases/download")}]", "0.6.0"))
        assertNull(newestUpdate("[${release("v0.9.0")}]", "not a version"))
    }

    @Test
    fun readsTheChecksumForTheApk() {
        val hash = "a".repeat(64)
        val sums = "${"b".repeat(64)}  muzik-0.8.0.apk\n${hash.uppercase()} *muzik-0.9.0.apk\n"
        assertEquals(hash, expectedSha256(sums, "muzik-0.9.0.apk"))
        assertNull(expectedSha256("short  muzik-0.9.0.apk", "muzik-0.9.0.apk"))
        assertNull(expectedSha256(sums, "muzik-1.0.0.apk"))
    }

    @Test
    fun findsTheNewestVersionAcrossReleasePages() {
        val pages = mutableListOf<String?>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val page = request.url.queryParameter("page")
            pages.add(page)
            val version = if (page == "1") "v0.8.0" else "v0.9.0"
            val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK").body("[${release(version)}]".toResponseBody())
            if (page == "1") response.header("Link", "<https://api.github.com/repos/kacigaya/muzik/releases?page=2>; rel=\"next\"")
            response.build()
        }.build()
        val updates = Updates(ApplicationProvider.getApplicationContext<Context>(), client, "Muzik/test")
        assertEquals("0.9.0", runBlocking { updates.latest("0.6.0") }?.version)
        assertEquals(listOf("1", "2"), pages)
    }

    @Test
    fun deletesUnverifiedFilesOnFailureAndCancellation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val update = requireNotNull(newestUpdate("[${release("v0.9.0")}]", "0.6.0"))
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val response = Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            when (request.url.toString()) {
                update.sumsUrl -> response.code(200).message("OK")
                    .body("${"a".repeat(64)}  muzik-0.9.0.apk".toResponseBody())
                update.apkUrl -> response.code(302).message("Found")
                    .header("Location", "https://objects.githubusercontent.com/muzik.apk").body("".toResponseBody())
                "https://objects.githubusercontent.com/muzik.apk" -> response.code(200).message("OK")
                    .body("APK bytes".toResponseBody())
                else -> error("Unexpected URL")
            }.build()
        }.build()
        val updates = Updates(context, client, "Muzik/test")
        val previous = File(dir, "previous.apk").apply { writeText("previous installer file") }
        assertThrows(IOException::class.java) {
            runBlocking { updates.download(update) {} }
        }
        assertEquals(listOf(previous), dir.listFiles()?.toList())
        assertThrows(CancellationException::class.java) {
            runBlocking { updates.download(update) { throw CancellationException() } }
        }
        assertEquals(listOf(previous), dir.listFiles()?.toList())
    }
}
