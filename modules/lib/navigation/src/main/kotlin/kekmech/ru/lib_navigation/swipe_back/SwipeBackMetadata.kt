package kekmech.ru.lib_navigation.swipe_back

import androidx.navigation3.runtime.NavEntry
import kekmech.ru.lib_navigation.bottomTab
import kekmech.ru.lib_navigation.isBottomSheet

private const val SWIPE_BACK_ENABLED_METADATA_KEY = "mpeix.swipeBackEnabled"

/**
 * `NavEntry` metadata that disables the app-wide swipe-back gesture ([SwipeBackContainer])
 * for the entire screen. System back navigation (OS edge gesture and hardware back button)
 * is unaffected.
 *
 * Prefer this over [DisableSwipeBack] when the whole destination should never allow app-wide
 * swipe-back; use [DisableSwipeBack] when opt-out depends on dynamic UI state (for example,
 * alongside a conditional `BackHandler`).
 *
 * ```kotlin
 * entry<SomeScreenKey>(metadata = swipeBackDisabled()) { SomeScreenEntry(it) }
 * ```
 *
 * @see isSwipeBackEnabled
 * @see DisableSwipeBack
 */
public fun swipeBackDisabled(): Map<String, Any> =
    mapOf(SWIPE_BACK_ENABLED_METADATA_KEY to false)

/**
 * Whether the app-wide swipe-back gesture ([SwipeBackContainer]) is statically allowed on this
 * entry.
 *
 * Enabled by default for regular screens; disabled for tab roots, bottom sheets, and entries
 * registered with [swipeBackDisabled]. Screens can also opt out dynamically at runtime via
 * [DisableSwipeBack].
 *
 * @see swipeBackDisabled
 * @see DisableSwipeBack
 */
public val NavEntry<*>.isSwipeBackEnabled: Boolean
    get() = (metadata[SWIPE_BACK_ENABLED_METADATA_KEY] as? Boolean)
        ?: (bottomTab == null && !isBottomSheet)
