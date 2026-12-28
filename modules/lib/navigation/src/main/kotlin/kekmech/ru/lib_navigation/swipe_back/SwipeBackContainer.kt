package kekmech.ru.lib_navigation.swipe_back

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * Wraps navigation content in a stationary container that detects left-to-right horizontal
 * swipe-back gestures from anywhere on screen and dispatches them into [DirectNavigationEventInput].
 *
 * Keeping the gesture detector outside the translating scenes avoids coordinate feedback jitter
 * while `NavDisplay` slides the closing screen. Children run first on [PointerEventPass.Main],
 * so horizontal pagers, scrollable rows, vertical lists, and swipe-to-delete items keep priority;
 * once swipe-back locks, it switches to [PointerEventPass.Initial] to cancel pending child clicks.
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
    DisposableEffect(dispatcher, directInput) {
        dispatcher?.addInput(directInput)
        onDispose { dispatcher?.removeInput(directInput) }
    }

    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnSwipeStart by rememberUpdatedState(onSwipeStart)
    val flingVelocityThresholdPxPerSec = with(LocalDensity.current) {
        SWIPE_BACK_FLING_VELOCITY_THRESHOLD_DP.dp.toPx()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(dispatcher, directInput, flingVelocityThresholdPxPerSec) {
                val canStart = { canStartSwipeBack(dispatcher, currentEnabled) }
                while (currentCoroutineContext().isActive) {
                    var gestureActive = false
                    try {
                        val outcome = awaitPointerEventScope {
                            val session = awaitSwipeBackStart(canStart) ?: return@awaitPointerEventScope null
                            gestureActive = true
                            trackSwipeBackDrag(
                                session = session,
                                flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
                                directInput = directInput,
                                onSwipeStart = { currentOnSwipeStart() },
                            )
                        } ?: continue

                        finishSwipeBack(outcome, directInput)
                        gestureActive = false
                    } finally {
                        if (gestureActive) {
                            directInput.backCancelled()
                        }
                    }
                }
            },
    ) {
        content()
    }
}

private fun canStartSwipeBack(
    dispatcher: NavigationEventDispatcher?,
    enabled: () -> Boolean,
): Boolean {
    if (dispatcher == null || !enabled()) return false
    return dispatcher.transitionState.value !is NavigationEventTransitionState.InProgress
}

private suspend fun AwaitPointerEventScope.awaitSwipeBackStart(
    canStart: () -> Boolean,
): SwipeBackSession? {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
    if (!canStart()) return null

    val touchSlop = viewConfiguration.touchSlop
    val velocityTracker = VelocityTracker().apply {
        addPosition(down.uptimeMillis, Offset.Zero)
    }
    var totalDx = 0f
    var totalDy = 0f
    var session: SwipeBackSession? = null
    var resolved = false

    while (!resolved) {
        val event = awaitPointerEvent(pass = PointerEventPass.Main)
        val change = event.changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed || change.isConsumed) {
            resolved = true
        } else {
            val delta = change.positionChange()
            totalDx += delta.x
            totalDy += delta.y
            velocityTracker.addPosition(change.uptimeMillis, Offset(totalDx, 0f))
            when (classifyDragSlop(totalDx, totalDy, touchSlop)) {
                DragSlopDecision.Pending -> Unit
                DragSlopDecision.Reject -> resolved = true
                DragSlopDecision.AcceptSwipeBack -> {
                    if (canStart()) {
                        change.consume()
                        session = SwipeBackSession(
                            pointerId = down.id,
                            rawDx = totalDx,
                            dragOffsetPx = (totalDx - touchSlop).coerceAtLeast(0f),
                            position = change.position,
                            velocityTracker = velocityTracker,
                        )
                    }
                    resolved = true
                }
            }
        }
    }
    return session
}

private suspend fun AwaitPointerEventScope.trackSwipeBackDrag(
    session: SwipeBackSession,
    flingVelocityThresholdPxPerSec: Float,
    directInput: DirectNavigationEventInput,
    onSwipeStart: () -> Unit,
): SwipeBackOutcome {
    val widthPx = size.width.toFloat().coerceAtLeast(1f)
    onSwipeStart()
    val initialProgress = calculateSwipeBackProgress(session.dragOffsetPx, widthPx)
    directInput.backStarted(swipeBackNavigationEvent(session.position, initialProgress))
    if (initialProgress > 0f) {
        directInput.backProgressed(swipeBackNavigationEvent(session.position, initialProgress))
    }

    return awaitSwipeBackRelease(
        session = session,
        widthPx = widthPx,
        flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
        directInput = directInput,
    )
}

private suspend fun AwaitPointerEventScope.awaitSwipeBackRelease(
    session: SwipeBackSession,
    widthPx: Float,
    flingVelocityThresholdPxPerSec: Float,
    directInput: DirectNavigationEventInput,
): SwipeBackOutcome {
    var lastPosition = session.position
    var outcome: SwipeBackOutcome? = null
    while (outcome == null) {
        // Initial pass runs before children, cancelling pending press/click states and
        // keeping vertical lists from interfering once swipe-back is active
        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == session.pointerId }
        when {
            change == null || change.isConsumed -> {
                val progress = calculateSwipeBackProgress(session.dragOffsetPx, widthPx)
                outcome = SwipeBackOutcome.Cancelled(progress, lastPosition)
            }
            !change.pressed -> {
                change.consume()
                lastPosition = change.position
                val progress = calculateSwipeBackProgress(session.dragOffsetPx, widthPx)
                val velocityX = session.velocityTracker.calculateVelocity().x
                val completed = shouldCompleteSwipeBack(
                    progress = progress,
                    velocityXPxPerSec = velocityX,
                    flingVelocityThresholdPxPerSec = flingVelocityThresholdPxPerSec,
                )
                outcome = if (completed) {
                    SwipeBackOutcome.Completed
                } else {
                    SwipeBackOutcome.Cancelled(progress, lastPosition)
                }
            }
            else -> {
                val dx = change.positionChange().x
                session.rawDx += dx
                session.dragOffsetPx = (session.dragOffsetPx + dx).coerceIn(0f, widthPx)
                lastPosition = change.position
                session.velocityTracker.addPosition(change.uptimeMillis, Offset(session.rawDx, 0f))
                change.consume()
                val progress = calculateSwipeBackProgress(session.dragOffsetPx, widthPx)
                directInput.backProgressed(swipeBackNavigationEvent(lastPosition, progress))
            }
        }
    }
    return outcome
}

/**
 * Completes or cancels the active predictive back session.
 *
 * On cancel, mirrors Android SystemUI by smoothly animating `progress` back to `0f` via
 * `backProgressed` before dispatching `backCancelled()`. Calling `backCancelled()` directly
 * at a non-zero progress causes Navigation 3 `1.2.2`'s `NavDisplay` to switch transition specs
 * mid-cancel and leave a stuck horizontal offset after `snapTo(scene)`.
 */
private suspend fun finishSwipeBack(
    outcome: SwipeBackOutcome,
    directInput: DirectNavigationEventInput,
) {
    when (outcome) {
        is SwipeBackOutcome.Completed -> directInput.backCompleted()
        is SwipeBackOutcome.Cancelled -> {
            if (outcome.progress > 0f) {
                animate(
                    initialValue = outcome.progress,
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = calculateSwipeBackCancelDurationMs(outcome.progress),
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
            directInput.backCancelled()
        }
    }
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

private class SwipeBackSession(
    val pointerId: PointerId,
    var rawDx: Float,
    var dragOffsetPx: Float,
    val position: Offset,
    val velocityTracker: VelocityTracker,
)
