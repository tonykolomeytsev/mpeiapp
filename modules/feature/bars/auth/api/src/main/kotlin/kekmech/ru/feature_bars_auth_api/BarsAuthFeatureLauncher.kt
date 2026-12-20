package kekmech.ru.feature_bars_auth_api

import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId

public interface BarsAuthFeatureLauncher {

    public fun launchAccounts()

    public fun launchLogin(accountId: BarsAccountId? = null)
}
