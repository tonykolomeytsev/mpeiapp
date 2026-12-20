package kekmech.ru.feature_bars_study_impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import kekmech.ru.feature_bars_study_impl.presentation.screen.details.BarsDetailsScreen
import kekmech.ru.lib_navigation.NavEntries
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.bottomSheetEntry

internal class BarsStudyNavEntries : NavEntries {

    override fun EntryProviderScope<ScreenKey>.register() {
        bottomSheetEntry<BarsDetailsScreenKey> { BarsDetailsScreen(it) }
    }
}
