package app.muzik.download

import android.content.Context
import androidx.core.content.edit

const val FOLLOW_STATUS = "follow_status"
private const val STALE_CHECK_MS = 10 * 60_000L

data class FollowStatus(val checkedAt: Long = 0, val added: Int = 0, val checking: Boolean = false)

fun followStatus(values: Map<String, *>, now: Long): Map<String, FollowStatus> {
    val result = mutableMapOf<String, FollowStatus>()
    for ((key, value) in values) {
        val id = key.substringAfter('-')
        val status = result[id] ?: FollowStatus()
        result[id] = when {
            value !is Number -> status
            key.startsWith("checked-") -> status.copy(checkedAt = value.toLong())
            key.startsWith("added-") -> status.copy(added = value.toInt())
            key.startsWith("checking-") -> status.copy(checking = now - value.toLong() in 0 until STALE_CHECK_MS)
            else -> status
        }
    }
    return result
}

fun forgetFollowStatus(context: Context, id: String) {
    context.getSharedPreferences(FOLLOW_STATUS, Context.MODE_PRIVATE).edit {
        remove("checked-$id")
        remove("added-$id")
        remove("checking-$id")
        remove("releases-$id")
    }
}
