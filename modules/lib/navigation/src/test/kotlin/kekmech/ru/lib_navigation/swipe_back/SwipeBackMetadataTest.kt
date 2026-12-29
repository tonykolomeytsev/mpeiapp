package kekmech.ru.lib_navigation.swipe_back

import android.os.Parcel
import androidx.navigation3.runtime.entryProvider
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.lib_navigation.DashboardTabKey
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.bottomSheetEntry
import kekmech.ru.lib_navigation.tabEntry

class SwipeBackMetadataTest : BehaviorSpec({
    val provider = entryProvider<ScreenKey> {
        entry<RegularScreenKey> {}
        entry<DisabledScreenKey>(metadata = swipeBackDisabled()) {}
        entry<ComposedMetadataScreenKey>(metadata = mapOf("custom" to 42) + swipeBackDisabled()) {}
        tabEntry(DashboardTabKey) {}
        bottomSheetEntry<SheetScreenKey> {}
    }

    Given("NavEntry swipe-back metadata resolution") {
        When("A regular screen is registered without swipe-back metadata") {
            val enabled = provider(RegularScreenKey).isSwipeBackEnabled
            Then("App-wide swipe-back is enabled by default") {
                enabled shouldBe true
            }
        }

        When("A screen is registered with swipeBackDisabled()") {
            val enabled = provider(DisabledScreenKey).isSwipeBackEnabled
            Then("App-wide swipe-back is disabled") {
                enabled shouldBe false
            }
        }

        When("swipeBackDisabled() is combined with other metadata entries") {
            val enabled = provider(ComposedMetadataScreenKey).isSwipeBackEnabled
            Then("App-wide swipe-back stays disabled") {
                enabled shouldBe false
            }
        }

        When("A screen is registered as a tab root via tabEntry") {
            val enabled = provider(DashboardTabKey).isSwipeBackEnabled
            Then("App-wide swipe-back is disabled") {
                enabled shouldBe false
            }
        }

        When("A screen is registered as a bottom sheet via bottomSheetEntry") {
            val enabled = provider(SheetScreenKey).isSwipeBackEnabled
            Then("App-wide swipe-back is disabled") {
                enabled shouldBe false
            }
        }
    }
})

private sealed class StubScreenKey : ScreenKey {
    override fun describeContents(): Int = 0
    override fun writeToParcel(dest: Parcel, flags: Int) = Unit
}

private data object RegularScreenKey : StubScreenKey()
private data object DisabledScreenKey : StubScreenKey()
private data object ComposedMetadataScreenKey : StubScreenKey()
private data object SheetScreenKey : StubScreenKey()
