package kekmech.ru.lib_navigation.decorator

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.Ref
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.isBottomSheet
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// Duration of the predictive back animation after the finger is released
public const val PREDICTIVE_BACK_DURATION_MS: Int = 220

private const val PREDICTIVE_BACK_SCRIM_MAX_ALPHA = 0.25f

/**
 * Draws a subtle black dim scrim over the revealed screen during predictive back gestures.
 *
 * The scrim alpha is animated on [LocalNavAnimatedContentScope]'s transition so it tracks
 * gesture progress 1:1 while dragging and continues fading smoothly on completion or cancellation
 * without snapping when the finger lifts.
 *
 * Bottom sheets are skipped because overlay scenes render outside `AnimatedContent`.
 */
@Composable
public fun rememberPredictiveBackScrimNavEntryDecorator(
    canDrawScrim: () -> Boolean,
    onBottomSheetActiveChange: (Boolean) -> Unit = {},
): NavEntryDecorator<ScreenKey> {
    val currentCanDrawScrim by rememberUpdatedState(canDrawScrim)
    val currentOnBottomSheetActiveChange by rememberUpdatedState(onBottomSheetActiveChange)
    return remember {
        NavEntryDecorator { entry ->
            if (entry.isBottomSheet) {
                DisposableEffect(Unit) {
                    currentOnBottomSheetActiveChange(true)
                    onDispose { currentOnBottomSheetActiveChange(false) }
                }
                entry.Content()
            } else {
                PredictiveBackScrimContainer(
                    canDrawScrim = { currentCanDrawScrim() },
                    content = { entry.Content() },
                )
            }
        }
    }
}

@Composable
public fun PredictiveBackScrimContainer(
    canDrawScrim: () -> Boolean,
    content: @Composable () -> Unit,
) {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val isGestureInProgress by remember(dispatcher) {
        dispatcher?.transitionState
            ?.map { state -> state is NavigationEventTransitionState.InProgress }
            ?.distinctUntilChanged()
            ?: flowOf(false)
    }.collectAsState(
        initial = dispatcher?.transitionState?.value is NavigationEventTransitionState.InProgress,
    )
    val transition = LocalNavAnimatedContentScope.current.transition
    val wasPredictiveReveal = remember { Ref<Boolean>() }
    val isEnteringDuringGesture = isGestureInProgress &&
        transition.currentState == EnterExitState.PreEnter &&
        transition.targetState == EnterExitState.Visible
    val isPredictiveReveal = when {
        isEnteringDuringGesture && canDrawScrim() -> true
        transition.currentState == transition.targetState -> false
        else -> wasPredictiveReveal.value == true
    }
    SideEffect { wasPredictiveReveal.value = isPredictiveReveal }
    val scrimAlpha = transition.animateFloat(
        // Use snap() when not in predictive back so instant transitions aren't stretched to 220ms
        transitionSpec = {
            if (isPredictiveReveal) {
                tween(PREDICTIVE_BACK_DURATION_MS, easing = LinearEasing)
            } else {
                snap()
            }
        },
        label = "PredictiveBackScrimAlpha",
    ) { state ->
        if (state == EnterExitState.PreEnter && isPredictiveReveal) {
            PREDICTIVE_BACK_SCRIM_MAX_ALPHA
        } else {
            0f
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                val alpha = scrimAlpha.value
                if (alpha > 0f) {
                    drawRect(Color.Black, alpha = alpha)
                }
            },
    ) {
        content()
    }
}
