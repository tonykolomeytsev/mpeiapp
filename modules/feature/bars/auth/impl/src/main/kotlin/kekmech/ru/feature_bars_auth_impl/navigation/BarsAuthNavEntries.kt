package kekmech.ru.feature_bars_auth_impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts.BarsAccountsEntry
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.BarsLoginEntry
import kekmech.ru.lib_navigation.NavEntries
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.bottomSheetEntry

internal class BarsAuthNavEntries : NavEntries {

    override fun EntryProviderScope<ScreenKey>.register() {
        bottomSheetEntry<BarsAccountsScreenKey> { BarsAccountsEntry() }
        entry<BarsLoginScreenKey> { BarsLoginEntry(it) }
    }
}
