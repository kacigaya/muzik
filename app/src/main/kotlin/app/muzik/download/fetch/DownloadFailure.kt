package app.muzik.download.fetch

import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import java.io.IOException

internal enum class DownloadFailure(val message: String, val retry: Boolean = false) {
    BLOCKED("YouTube bot check"),
    UNAVAILABLE("Not available on YouTube"),
    TOO_LARGE("File too large"),
    CONNECTION("Connection dropped", retry = true),
    OTHER("Download failed", retry = true),
}

internal fun downloadFailure(cause: Throwable): DownloadFailure {
    val causes = generateSequence(cause) { it.cause }.toList()
    return when {
        causes.any { it is SignInConfirmNotBotException || it is ReCaptchaException } -> DownloadFailure.BLOCKED
        causes.any { it is ContentNotAvailableException } -> DownloadFailure.UNAVAILABLE
        causes.any { it is FileTooLargeException } -> DownloadFailure.TOO_LARGE
        causes.any { it is IOException } -> DownloadFailure.CONNECTION
        else -> DownloadFailure.OTHER
    }
}
