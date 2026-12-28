package kekmech.ru.lib_navigation.swipe_back

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class SwipeBackGestureMathTest : BehaviorSpec({
    Given("Drag slop classification") {
        val touchSlop = 24f

        When("Movement stays within touch slop in both axes") {
            val decision = classifyDragSlop(totalDx = 24f, totalDy = 10f, touchSlop = touchSlop)
            Then("Gesture stays pending") {
                decision shouldBe DragSlopDecision.Pending
            }
        }

        When("User drags cleanly left-to-right past touch slop") {
            val decision = classifyDragSlop(totalDx = 30f, totalDy = 10f, touchSlop = touchSlop)
            Then("Swipe-back is accepted") {
                decision shouldBe DragSlopDecision.AcceptSwipeBack
            }
        }

        When("User drags right-to-left past touch slop") {
            val decision = classifyDragSlop(totalDx = -30f, totalDy = 0f, touchSlop = touchSlop)
            Then("Swipe-back is rejected") {
                decision shouldBe DragSlopDecision.Reject
            }
        }

        When("User drags vertically past touch slop") {
            val decision = classifyDragSlop(totalDx = 10f, totalDy = 30f, touchSlop = touchSlop)
            Then("Swipe-back is rejected") {
                decision shouldBe DragSlopDecision.Reject
            }
        }

        When("User drags diagonally right without exceeding horizontal slope ratio") {
            val decision = classifyDragSlop(totalDx = 30f, totalDy = 25f, touchSlop = touchSlop)
            Then("Swipe-back is rejected in favor of vertical scroll") {
                decision shouldBe DragSlopDecision.Reject
            }
        }

        When("User drags diagonally right at exact slope boundary") {
            val decision = classifyDragSlop(totalDx = 30f, totalDy = 20f, touchSlop = touchSlop)
            Then("Swipe-back requires strictly steeper horizontal dominance") {
                decision shouldBe DragSlopDecision.Reject
            }
        }
    }

    Given("Swipe-back progress calculation") {
        When("Drag offset is within container width") {
            val progress = calculateSwipeBackProgress(dragOffsetPx = 270f, containerWidthPx = 1080f)
            Then("Progress equals ratio of offset to width") {
                progress shouldBe 0.25f
            }
        }

        When("Drag offset is negative or exceeds container width") {
            val belowZero = calculateSwipeBackProgress(dragOffsetPx = -40f, containerWidthPx = 1080f)
            val aboveWidth = calculateSwipeBackProgress(dragOffsetPx = 1500f, containerWidthPx = 1080f)
            Then("Progress is clamped to 0..1") {
                belowZero shouldBe 0f
                aboveWidth shouldBe 1f
            }
        }

        When("Container width is zero or negative") {
            val zeroWidth = calculateSwipeBackProgress(dragOffsetPx = 100f, containerWidthPx = 0f)
            val negativeWidth = calculateSwipeBackProgress(dragOffsetPx = 100f, containerWidthPx = -10f)
            Then("Progress safely falls back to 0") {
                zeroWidth shouldBe 0f
                negativeWidth shouldBe 0f
            }
        }
    }

    Given("Swipe-back release completion decision") {
        val flingThreshold = 1000f

        When("Released below 30% distance with low velocity") {
            val complete = shouldCompleteSwipeBack(
                progress = 0.29f,
                velocityXPxPerSec = 200f,
                flingVelocityThresholdPxPerSec = flingThreshold,
            )
            Then("Swipe-back cancels") {
                complete shouldBe false
            }
        }

        When("Released at or above 30% distance with low velocity") {
            val complete = shouldCompleteSwipeBack(
                progress = 0.3f,
                velocityXPxPerSec = 0f,
                flingVelocityThresholdPxPerSec = flingThreshold,
            )
            Then("Swipe-back completes") {
                complete shouldBe true
            }
        }

        When("Flung quickly to the right past minimum fling progress") {
            val complete = shouldCompleteSwipeBack(
                progress = 0.08f,
                velocityXPxPerSec = 1200f,
                flingVelocityThresholdPxPerSec = flingThreshold,
            )
            Then("Swipe-back completes even below 30% distance") {
                complete shouldBe true
            }
        }

        When("Flung quickly to the right with tiny progress below minimum fling progress") {
            val complete = shouldCompleteSwipeBack(
                progress = 0.02f,
                velocityXPxPerSec = 1500f,
                flingVelocityThresholdPxPerSec = flingThreshold,
            )
            Then("Accidental micro-jiggle does not complete") {
                complete shouldBe false
            }
        }

        When("Flung back to the left even after dragging past 30%") {
            val complete = shouldCompleteSwipeBack(
                progress = 0.6f,
                velocityXPxPerSec = -1200f,
                flingVelocityThresholdPxPerSec = flingThreshold,
            )
            Then("Explicit leftward fling cancels back navigation") {
                complete shouldBe false
            }
        }
    }

    Given("Swipe-back cancel animation duration") {
        When("Cancelled at 0%, 20%, and 100% progress") {
            val atZero = calculateSwipeBackCancelDurationMs(0f)
            val atTwenty = calculateSwipeBackCancelDurationMs(0.2f)
            val atFull = calculateSwipeBackCancelDurationMs(1f)
            Then("Duration scales smoothly within configured bounds") {
                atZero shouldBe SWIPE_BACK_CANCEL_MIN_DURATION_MS
                atTwenty shouldBe 156
                atFull shouldBe SWIPE_BACK_CANCEL_MAX_DURATION_MS
            }
        }

        When("Progress is out of range") {
            val belowZero = calculateSwipeBackCancelDurationMs(-0.5f)
            val aboveOne = calculateSwipeBackCancelDurationMs(1.5f)
            Then("Duration clamps to min and max bounds") {
                belowZero shouldBe SWIPE_BACK_CANCEL_MIN_DURATION_MS
                aboveOne shouldBe SWIPE_BACK_CANCEL_MAX_DURATION_MS
            }
        }
    }
})
