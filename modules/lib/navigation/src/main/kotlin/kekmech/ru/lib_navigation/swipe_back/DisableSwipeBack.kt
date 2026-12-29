package kekmech.ru.lib_navigation.swipe_back

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf

internal class SwipeBackController {
    var disabledCount = 0
    val isEnabled: Boolean get() = disabledCount == 0
}

internal val LocalSwipeBackController = staticCompositionLocalOf<SwipeBackController?> { null }

/**
 * Dynamically disables the app-wide swipe-back gesture ([SwipeBackContainer]) while [enabled]
 * is `true` and this composable stays in composition.
 *
 * Use this alongside conditional `BackHandler`s or transient interactive states where `NavDisplay`
 * cannot animate a predictive pop.
 *
 * Note: this disables swipe-back for the entire enclosing [SwipeBackContainer], not only for the
 * calling destination. That works while only the top screen stays in composition; if a screen
 * using `DisableSwipeBack` is ever kept alive behind another screen, swipe-back will remain
 * disabled for the foreground screen as well.
 *
 * System back navigation (OS edge gesture and hardware back button) is unaffected. Safe no-op
 * outside [SwipeBackContainer] (e.g. in Compose previews).
 */
@Composable
public fun DisableSwipeBack(enabled: Boolean = true) {
    if (!enabled) return
    val controller = LocalSwipeBackController.current ?: return
    DisposableEffect(controller) {
        controller.disabledCount++
        onDispose { controller.disabledCount-- }
    }
}
