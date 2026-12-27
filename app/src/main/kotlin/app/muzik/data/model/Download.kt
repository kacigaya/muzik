package app.muzik.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

enum class DownloadState { QUEUED, DONE, FAILED }

@Entity(
    tableName = "downloads",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = ForeignKey.CASCADE)],
)
data class Download(@PrimaryKey val trackId: String, val state: DownloadState, val createdAt: Long, val failure: String? = null)
