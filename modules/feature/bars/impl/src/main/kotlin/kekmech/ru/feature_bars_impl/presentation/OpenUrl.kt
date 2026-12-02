package kekmech.ru.feature_bars_impl.presentation

import android.content.ActivityNotFoundException
import androidx.compose.ui.platform.UriHandler
import timber.log.Timber

/** Opens [url] in the system browser, logging instead of crashing if no browser handles it. */
internal fun UriHandler.openUrlSafely(url: String) {
    try {
        openUri(url)
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "No activity found to open %s", url)
    } catch (e: IllegalArgumentException) {
        // AndroidUriHandler wraps ActivityNotFoundException in IllegalArgumentException
        Timber.w(e, "Failed to open %s", url)
    }
}
