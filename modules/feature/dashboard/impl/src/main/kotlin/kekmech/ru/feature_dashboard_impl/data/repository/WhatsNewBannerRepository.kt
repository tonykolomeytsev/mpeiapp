package kekmech.ru.feature_dashboard_impl.data.repository

/**
 * Remembers whether the user dismissed the "What's new" banner on the dashboard
 */
internal class WhatsNewBannerRepository {

    private var isDismissed = false // No "What's new" screen for this release

    fun isBannerVisible(): Boolean = !isDismissed

    fun dismissBanner() {
        isDismissed = true
    }

    private companion object {

        const val IS_DISMISSED_KEY = "dashboard_whats_new_banner_dismissed_v2.7.0"
    }
}
