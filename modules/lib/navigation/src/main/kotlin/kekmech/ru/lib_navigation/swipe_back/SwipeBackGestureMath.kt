package kekmech.ru.lib_navigation.swipe_back

import kotlin.math.abs

// Horizontal movement must exceed vertical movement by this ratio (~33° cone) to lock swipe-back
internal const val SWIPE_BACK_HORIZONTAL_SLOPE_RATIO = 1.5f

// Dragging at least 30% of the screen width completes back navigation on release
internal const val SWIPE_BACK_COMPLETE_PROGRESS_THRESHOLD = 0.3f

// Minimum drag progress required before a fast rightward fling completes back navigation
internal const val SWIPE_BACK_MIN_FLING_PROGRESS = 0.05f

// Horizontal velocity threshold (dp/s) for completing or cancelling swipe-back on fling
internal const val SWIPE_BACK_FLING_VELOCITY_THRESHOLD_DP = 400f

// Bounds for the fast return-to-origin animation when a swipe-back is cancelled
internal const val SWIPE_BACK_CANCEL_MIN_DURATION_MS = 140
internal const val SWIPE_BACK_CANCEL_MAX_DURATION_MS = 220

internal enum class DragSlopDecision {
    Pending,
    AcceptSwipeBack,
    Reject,
}

internal fun classifyDragSlop(
    totalDx: Float,
    totalDy: Float,
    touchSlop: Float,
): DragSlopDecision {
    val absDx = abs(totalDx)
    val absDy = abs(totalDy)
    return when {
        absDx <= touchSlop && absDy <= touchSlop -> DragSlopDecision.Pending
        totalDx > touchSlop && totalDx > absDy * SWIPE_BACK_HORIZONTAL_SLOPE_RATIO ->
            DragSlopDecision.AcceptSwipeBack
        else -> DragSlopDecision.Reject
    }
}

internal fun calculateSwipeBackProgress(
    dragOffsetPx: Float,
    containerWidthPx: Float,
): Float = if (containerWidthPx <= 0f) 0f else (dragOffsetPx / containerWidthPx).coerceIn(0f, 1f)

internal fun shouldCompleteSwipeBack(
    progress: Float,
    velocityXPxPerSec: Float,
    flingVelocityThresholdPxPerSec: Float,
): Boolean = when {
    velocityXPxPerSec < -flingVelocityThresholdPxPerSec -> false
    velocityXPxPerSec > flingVelocityThresholdPxPerSec && progress >= SWIPE_BACK_MIN_FLING_PROGRESS -> true
    else -> progress >= SWIPE_BACK_COMPLETE_PROGRESS_THRESHOLD
}

internal fun calculateSwipeBackCancelDurationMs(progress: Float): Int {
    val clamped = progress.coerceIn(0f, 1f)
    val span = SWIPE_BACK_CANCEL_MAX_DURATION_MS - SWIPE_BACK_CANCEL_MIN_DURATION_MS
    return (SWIPE_BACK_CANCEL_MIN_DURATION_MS + span * clamped).toInt()
}
