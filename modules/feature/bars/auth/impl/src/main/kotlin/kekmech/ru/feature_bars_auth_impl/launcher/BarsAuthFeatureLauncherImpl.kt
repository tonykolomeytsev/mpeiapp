package kekmech.ru.feature_bars_auth_impl.launcher

import kekmech.ru.feature_bars_auth_api.BarsAuthFeatureLauncher
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_impl.navigation.BarsAccountsScreenKey
import kekmech.ru.feature_bars_auth_impl.navigation.BarsLoginScreenKey
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router

internal class BarsAuthFeatureLauncherImpl(
    private val router: Router,
) : BarsAuthFeatureLauncher {

    override fun launchAccounts() {
        router.executeCommand(AddScreenForward(BarsAccountsScreenKey))
    }

    override fun launchLogin(accountId: BarsAccountId?) {
        router.executeCommand(AddScreenForward(BarsLoginScreenKey(accountId?.value)))
    }
}
