package kekmech.ru.lib_navigation.swipe_back

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class SwipeBackControllerTest : BehaviorSpec({
    Given("SwipeBackController dynamic opt-out tokens") {
        When("No disable tokens are active") {
            val controller = SwipeBackController()
            Then("Swipe-back is enabled by default") {
                controller.isEnabled shouldBe true
            }
        }

        When("A single token disables and then re-enables swipe-back") {
            val controller = SwipeBackController()
            val token = Any()

            controller.disable(token)
            val disabledState = controller.isEnabled

            controller.enable(token)
            val restoredState = controller.isEnabled

            Then("Swipe-back toggles off and back on") {
                disabledState shouldBe false
                restoredState shouldBe true
            }
        }

        When("Multiple concurrent callers disable swipe-back") {
            val controller = SwipeBackController()
            val first = Any()
            val second = Any()

            controller.disable(first)
            controller.disable(second)
            controller.enable(first)
            val afterFirstRelease = controller.isEnabled

            controller.enable(second)
            val afterAllReleased = controller.isEnabled

            Then("Swipe-back stays disabled until all tokens are released") {
                afterFirstRelease shouldBe false
                afterAllReleased shouldBe true
            }
        }

        When("An unknown or already-released token is released") {
            val controller = SwipeBackController()
            val active = Any()
            val unknown = Any()

            controller.disable(active)
            controller.enable(unknown)
            val afterUnknownRelease = controller.isEnabled

            controller.enable(active)
            controller.enable(active)
            val afterDoubleRelease = controller.isEnabled

            Then("Extra releases are safe no-ops") {
                afterUnknownRelease shouldBe false
                afterDoubleRelease shouldBe true
            }
        }
    }
})
