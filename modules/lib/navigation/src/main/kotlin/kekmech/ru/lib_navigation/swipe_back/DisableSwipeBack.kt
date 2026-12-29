package kekmech.ru.lib_navigation.swipe_back

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf

internal class SwipeBackController {

    private val disableTokens = mutableSetOf<Any>()

    val isEnabled: Boolean
        get() = disableTokens.isEmpty()

    fun disable(token: Any) {
        disableTokens.add(token)
    }

    fun enable(token: Any) {
        disableTokens.remove(token)
    }
}

internal val LocalSwipeBackController = staticCompositionLocalOf<SwipeBackController?> { null }

/**
 * Dynamically disables the app-wide swipe-back gesture ([SwipeBackContainer]) while [enabled]
 * is `true` and this composable stays in composition.
 *
 * Use this alongside conditional `BackHandler`s or transient interactive states where `NavDisplay`
 * cannot animate a predictive pop. For screens that should never allow app-wide swipe-back
 * regardless of state, prefer static `NavEntry` metadata via [swipeBackDisabled].
 *
 * System back navigation (OS edge gesture and hardware back button) is unaffected. Safe no-op
 * outside [SwipeBackContainer] (e.g. in Compose previews).
 *
 * @see swipeBackDisabled
 * @see isSwipeBackEnabled
 */
@Composable
public fun DisableSwipeBack(enabled: Boolean = true) {
    if (!enabled) return
    val controller = LocalSwipeBackController.current ?: return
    DisposableEffect(controller) {
        val token = Any()
        controller.disable(token)
        onDispose { controller.enable(token) }
    }
}
