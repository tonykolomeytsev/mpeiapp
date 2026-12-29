package kekmech.ru.mpeiapp.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import kekmech.ru.lib_navigation.BottomSheetSceneStrategy
import kekmech.ru.lib_navigation.LocalRouter
import kekmech.ru.lib_navigation.NavEntries
import kekmech.ru.lib_navigation.PopBackStack
import kekmech.ru.lib_navigation.Router
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.TabScreenKey
import kekmech.ru.lib_navigation.bottomTab
import kekmech.ru.lib_navigation.decorator.PREDICTIVE_BACK_DURATION_MS
import kekmech.ru.lib_navigation.decorator.rememberPredictiveBackScrimNavEntryDecorator
import kekmech.ru.lib_navigation.swipe_back.SwipeBackContainer
import kekmech.ru.mpeiapp.ui.main.rememberMainTabsSceneStrategy
import kekmech.ru.ui_theme.theme.MpeixTheme

// Telegram Android-style short horizontal shift + alpha for forward and pop transitions
private const val SCREEN_TRANSITION_DURATION_MS = 220

// Entering/exiting screen shifts by 1/8 of the width (~12.5%)
private const val SCREEN_SHIFT_DIVIDER = 8

// Underlying screen moves subtly in parallax by 1/16 of the width (~6.25%)
private const val SCREEN_PARALLAX_DIVIDER = 16

// Revealed screen starts 1/8 of the width away during predictive back; deeper than
// SCREEN_PARALLAX_DIVIDER because the closing screen slides the full width instead of 1/8
private const val PREDICTIVE_BACK_PARALLAX_DIVIDER = 8

/**
 * Корень приложения: все экраны живут в одном back stack'е [Router].
 */
@Composable
fun App(
    router: Router,
    navEntries: List<NavEntries>,
) {
    // Back stack пуст только пока MainActivity не открыла первый экран
    if (router.backStack.isEmpty()) return
    val entryProvider = remember(navEntries) {
        entryProvider<ScreenKey> {
            navEntries.forEach { with(it) { register() } }
        }
    }
    val bottomSheetStrategy = remember { BottomSheetSceneStrategy<ScreenKey>() }
    val resultEventBus = rememberResultEventBus()
    val saveableStateHolder = rememberSaveableStateHolder()
    val canDrawScrim = { router.backStack.lastOrNull() !is TabScreenKey }
    val mainTabsStrategy = rememberMainTabsSceneStrategy(
        backStack = router.backStack,
        entryProvider = entryProvider,
        saveableStateHolder = saveableStateHolder,
        canDrawScrim = canDrawScrim,
    )
    val keyboardController = LocalSoftwareKeyboardController.current
    var activeBottomSheetCount by remember { mutableIntStateOf(0) }
    // The only theme of the app's screens: they don't wrap themselves in MpeixTheme.
    // It also covers scenes drawn outside of the screens, e.g. the bottom sheet container
    MpeixTheme {
        CompositionLocalProvider(
            LocalRouter provides router,
            LocalResultEventBus provides resultEventBus,
        ) {
            SwipeBackContainer(
                enabled = {
                    router.backStack.size > 1 &&
                        router.backStack.lastOrNull() !is TabScreenKey &&
                        activeBottomSheetCount == 0
                },
                onSwipeStart = { keyboardController?.hide() },
            ) {
                NavDisplay(
                    backStack = router.backStack,
                    // Shows through while screens cross-fade. Taken from the palette,
                    // the XML window background only mirrors it for the frames before Compose
                    modifier = Modifier.background(MpeixTheme.palette.surface),
                    onBack = { router.executeCommand(PopBackStack()) },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                        // Screens pass results to each other through LocalResultEventBus
                        rememberResultEventBusNavEntryDecorator(resultEventBus),
                        rememberPredictiveBackScrimNavEntryDecorator(
                            canDrawScrim = canDrawScrim,
                            onBottomSheetActiveChange = { isActive ->
                                val delta = if (isActive) 1 else -1
                                activeBottomSheetCount = (activeBottomSheetCount + delta).coerceAtLeast(0)
                            },
                        ),
                        rememberSystemNavBarScrimNavEntryDecorator(),
                    ),
                    sceneStrategies = listOf(bottomSheetStrategy, mainTabsStrategy),
                    transitionSpec = { forwardScreenTransition() },
                    popTransitionSpec = { popScreenTransition() },
                    // Swipe edge is ignored: closing screen always slides to the right, whichever edge the gesture starts from
                    predictivePopTransitionSpec = { predictivePopTransition() },
                    entryProvider = entryProvider,
                )
            }
        }
    }
}

private fun AnimatedContentTransitionScope<Scene<ScreenKey>>.forwardScreenTransition(): ContentTransform {
    // Switching between tabs is instant, like it was with the bottom navigation view
    if (isTabSwitch()) return EnterTransition.None togetherWith ExitTransition.None
    val slideSpec = tween<IntOffset>(SCREEN_TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(SCREEN_TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)
    return ContentTransform(
        targetContentEnter = slideInHorizontally(slideSpec) { width -> width / SCREEN_SHIFT_DIVIDER } +
            fadeIn(fadeSpec),
        initialContentExit = slideOutHorizontally(slideSpec) { width -> -width / SCREEN_PARALLAX_DIVIDER },
    )
}

private fun AnimatedContentTransitionScope<Scene<ScreenKey>>.popScreenTransition(): ContentTransform {
    if (isTabSwitch()) return EnterTransition.None togetherWith ExitTransition.None
    val slideSpec = tween<IntOffset>(SCREEN_TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(SCREEN_TRANSITION_DURATION_MS, easing = FastOutSlowInEasing)
    return ContentTransform(
        targetContentEnter = slideInHorizontally(slideSpec) { width -> -width / SCREEN_PARALLAX_DIVIDER },
        initialContentExit = slideOutHorizontally(slideSpec) { width -> width / SCREEN_SHIFT_DIVIDER } +
            fadeOut(fadeSpec),
        // Closing screen stays on top of the screen it reveals
        targetContentZIndex = -1f,
    )
}

/**
 * Closing screen follows the thumb: while the gesture is in progress NavDisplay seeks this
 * transition by the gesture progress, so linear easing keeps the screen right under the finger.
 */
private fun AnimatedContentTransitionScope<Scene<ScreenKey>>.predictivePopTransition(): ContentTransform {
    if (isTabSwitch()) return EnterTransition.None togetherWith ExitTransition.None
    val spec = tween<IntOffset>(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
    return ContentTransform(
        // Previous screen moves slightly from behind, like in the system back animation
        targetContentEnter = slideInHorizontally(spec) { width -> -width / PREDICTIVE_BACK_PARALLAX_DIVIDER },
        initialContentExit = slideOutHorizontally(spec) { width -> width },
        // Closing screen stays on top of the screen it reveals
        targetContentZIndex = -1f,
    )
}

private fun AnimatedContentTransitionScope<Scene<ScreenKey>>.isTabSwitch(): Boolean =
    initialState.entries.lastOrNull()?.bottomTab != null &&
        targetState.entries.lastOrNull()?.bottomTab != null
