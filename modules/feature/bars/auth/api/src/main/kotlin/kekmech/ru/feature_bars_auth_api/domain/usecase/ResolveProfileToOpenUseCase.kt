package kekmech.ru.feature_bars_auth_api.domain.usecase

import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId

/**
 * Resolves which [BarsProfileId] a signed-in [BarsAccount] should open with:
 * the currently active subaccount if it belongs to this account, otherwise its last subaccount.
 * Returns `null` if the account has no active session or no subaccounts.
 */
public interface ResolveProfileToOpenUseCase {

    public operator fun invoke(account: BarsAccount): BarsProfileId?

    public operator fun invoke(
        account: BarsAccount,
        currentProfileId: BarsProfileId?,
    ): BarsProfileId?
}
