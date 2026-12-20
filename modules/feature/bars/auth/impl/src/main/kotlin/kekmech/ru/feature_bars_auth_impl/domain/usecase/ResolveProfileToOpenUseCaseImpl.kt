package kekmech.ru.feature_bars_auth_impl.domain.usecase

import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase

internal class ResolveProfileToOpenUseCaseImpl(
    private val authRepository: BarsAuthRepository,
) : ResolveProfileToOpenUseCase {

    override fun invoke(account: BarsAccount): BarsProfileId? =
        invoke(account = account, currentProfileId = authRepository.getCurrentProfileId())

    override fun invoke(
        account: BarsAccount,
        currentProfileId: BarsProfileId?,
    ): BarsProfileId? {
        if (account.status != BarsAccountStatus.SignedIn) return null
        val subaccount = account.subaccounts.firstOrNull {
            currentProfileId?.accountId == account.id && it.id == currentProfileId.subaccountId
        } ?: account.subaccounts.lastOrNull() ?: return null
        return BarsProfileId(account.id, subaccount.id)
    }
}
