package kekmech.ru.lib_navigation.swipe_back

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val SWIPE_BACK_CANCEL_DURATION_MS = 180

/**
 * Wraps navigation content in a stationary container that detects left-to-right horizontal
 * swipe-back gestures from anywhere on screen and dispatches them into [DirectNavigationEventInput].
 *
 * Keeping the gesture detector outside the translating scenes avoids coordinate feedback jitter
 * while `NavDisplay` slides the closing screen. Children run first on [PointerEventPass.Main],
 * so horizontal pagers, scrollable rows, vertical lists, and swipe-to-delete items keep priority;
 * once swipe-back locks, it switches to [PointerEventPass.Initial] to cancel pending child clicks.
 *
 * Individual destinations can opt out dynamically via [DisableSwipeBack].
 */
@Composable
public fun SwipeBackContainer(
    enabled: () -> Boolean,
    modifier: Modifier = Modifier,
    onSwipeStart: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val directInput = remember { DirectNavigationEventInput() }
    val controller = remember { SwipeBackController() }
    DisposableEffect(dispatcher, directInput) {
        dispatcher?.addInput(directInput)
        onDispose { dispatcher?.removeInput(directInput) }
    }

    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnSwipeStart by rememberUpdatedState(onSwipeStart)
    val flingVelocityThresholdPxPerSec = with(LocalDensity.current) {
        SWIPE_BACK_FLING_VELOCITY_THRESHOLD_DP.dp.toPx()
    }

    CompositionLocalProvider(LocalSwipeBackController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(dispatcher, directInput, controller, flingVelocityThresholdPxPerSec) {
                    detectSwipeBackGestures(
                        canStart = { canStartSwipeBack(dispatcher, controller, currentEnabled) },
                        flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
                        directInput = directInput,
                        onSwipeStart = { currentOnSwipeStart() },
                    )
                },
        ) {
            content()
        }
    }
}

private suspend fun PointerInputScope.detectSwipeBackGestures(
    canStart: () -> Boolean,
    flingVelocityThresholdPxPerSec: Float,
    directInput: DirectNavigationEventInput,
    onSwipeStart: () -> Unit,
) {
    var activeSession = false
    try {
        coroutineScope {
            val cancelScope = this
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Main,
                )
                // Guard against starting a second gesture while a previous cancel animation is
                // still running in cancelScope, even if dispatcher.transitionState already reset
                if (activeSession || !canStart()) return@awaitEachGesture
                val velocityTracker = VelocityTracker().apply {
                    addPosition(down.uptimeMillis, down.position)
                }
                val startChange = awaitSwipeBackLock(down, velocityTracker, canStart)
                    ?: return@awaitEachGesture
                val initialDragOffsetPx =
                    startChange.position.x - down.position.x - viewConfiguration.touchSlop
                onSwipeStart()
                activeSession = true
                val outcome = trackSwipeBackDrag(
                    startChange = startChange,
                    initialDragOffsetPx = initialDragOffsetPx,
                    velocityTracker = velocityTracker,
                    flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
                    directInput = directInput,
                )
                when (outcome) {
                    is SwipeBackOutcome.Completed -> {
                        activeSession = false
                        directInput.backCompleted()
                    }
                    is SwipeBackOutcome.Cancelled -> cancelScope.launch {
                        animateSwipeBackCancel(outcome, directInput)
                        activeSession = false
                        directInput.backCancelled()
                    }
                }
            }
        }
    } finally {
        if (activeSession) {
            directInput.backCancelled()
        }
    }
}

private fun canStartSwipeBack(
    dispatcher: NavigationEventDispatcher?,
    controller: SwipeBackController,
    enabled: () -> Boolean,
): Boolean {
    if (dispatcher == null || !controller.isEnabled || !enabled()) return false
    return dispatcher.transitionState.value !is NavigationEventTransitionState.InProgress
}

private suspend fun AwaitPointerEventScope.awaitSwipeBackLock(
    down: PointerInputChange,
    velocityTracker: VelocityTracker,
    canStart: () -> Boolean,
): PointerInputChange? {
    val touchSlop = viewConfiguration.touchSlop
    var lockedChange: PointerInputChange? = null
    var resolved = false

    while (!resolved) {
        val event = awaitPointerEvent(pass = PointerEventPass.Main)
        val change = event.changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed || change.isConsumed) {
            resolved = true
        } else {
            val offset = change.position - down.position
            velocityTracker.addPosition(change.uptimeMillis, change.position)
            when (classifyDragSlop(offset.x, offset.y, touchSlop)) {
                DragSlopDecision.Pending -> Unit
                DragSlopDecision.Reject -> resolved = true
                DragSlopDecision.AcceptSwipeBack -> {
                    if (canStart()) {
                        change.consume()
                        lockedChange = change
                    }
                    resolved = true
                }
            }
        }
    }
    return lockedChange
}

private suspend fun AwaitPointerEventScope.trackSwipeBackDrag(
    startChange: PointerInputChange,
    initialDragOffsetPx: Float,
    velocityTracker: VelocityTracker,
    flingVelocityThresholdPxPerSec: Float,
    directInput: DirectNavigationEventInput,
): SwipeBackOutcome {
    val widthPx = size.width.toFloat().coerceAtLeast(1f)
    var dragOffsetPx = initialDragOffsetPx.coerceIn(0f, widthPx)
    var lastPosition = startChange.position
    val initialProgress = calculateSwipeBackProgress(dragOffsetPx, widthPx)
    directInput.backStarted(swipeBackNavigationEvent(lastPosition, initialProgress))
    if (initialProgress > 0f) {
        directInput.backProgressed(swipeBackNavigationEvent(lastPosition, initialProgress))
    }

    var outcome: SwipeBackOutcome? = null
    while (outcome == null) {
        // Initial pass runs before children, cancelling pending press/click states and
        // keeping vertical lists from interfering once swipe-back is active
        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == startChange.id }
        when {
            change == null || change.isConsumed -> {
                val progress = calculateSwipeBackProgress(dragOffsetPx, widthPx)
                outcome = SwipeBackOutcome.Cancelled(progress, lastPosition)
            }
            !change.pressed -> {
                change.consume()
                lastPosition = change.position
                val progress = calculateSwipeBackProgress(dragOffsetPx, widthPx)
                val completed = shouldCompleteSwipeBack(
                    progress = progress,
                    velocityXPxPerSec = velocityTracker.calculateVelocity().x,
                    flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
                )
                outcome = if (completed) {
                    SwipeBackOutcome.Completed
                } else {
                    SwipeBackOutcome.Cancelled(progress, lastPosition)
                }
            }
            else -> {
                dragOffsetPx = (dragOffsetPx + change.positionChange().x).coerceIn(0f, widthPx)
                lastPosition = change.position
                velocityTracker.addPosition(change.uptimeMillis, lastPosition)
                change.consume()
                val progress = calculateSwipeBackProgress(dragOffsetPx, widthPx)
                directInput.backProgressed(swipeBackNavigationEvent(lastPosition, progress))
            }
        }
    }
    return outcome
}

/**
 * Smoothly animates `progress` back to `0f` via `backProgressed` before dispatching
 * `backCancelled()`, mirroring Android SystemUI. Calling `backCancelled()` directly at a
 * non-zero progress causes Navigation 3 `1.2.2`'s `NavDisplay` to switch transition specs
 * mid-cancel and leave a stuck horizontal offset after `snapTo(scene)`.
 */
private suspend fun animateSwipeBackCancel(
    outcome: SwipeBackOutcome.Cancelled,
    directInput: DirectNavigationEventInput,
) {
    if (outcome.progress > 0f) {
        animate(
            initialValue = outcome.progress,
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = SWIPE_BACK_CANCEL_DURATION_MS,
                easing = FastOutSlowInEasing,
            ),
        ) { value, _ ->
            directInput.backProgressed(swipeBackNavigationEvent(outcome.position, value))
        }
    } else {
        directInput.backProgressed(swipeBackNavigationEvent(outcome.position, 0f))
    }
    // Wait for NavDisplay's LaunchedEffect(previousScene, progress) to commit seekTo(0f)
    // before backCancelled() flips inPredictiveBack to false and snaps to the scene
    withFrameNanos { }
    withFrameNanos { }
}

private fun swipeBackNavigationEvent(position: Offset, progress: Float): NavigationEvent =
    NavigationEvent(
        touchX = position.x,
        touchY = position.y,
        progress = progress,
        swipeEdge = NavigationEvent.EDGE_LEFT,
    )

private sealed interface SwipeBackOutcome {
    data object Completed : SwipeBackOutcome
    data class Cancelled(val progress: Float, val position: Offset) : SwipeBackOutcome
}
