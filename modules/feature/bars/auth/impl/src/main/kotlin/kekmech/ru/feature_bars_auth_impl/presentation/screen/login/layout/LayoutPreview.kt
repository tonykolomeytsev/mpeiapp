package kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout

import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginError
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginStep
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethodId
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.BarsLoginActions

// Helpers for the previews of the layouts in this package

internal object NoOpActions : BarsLoginActions {
    override fun onBack() = Unit
    override fun onClose() = Unit
    override fun onRetry() = Unit
    override fun onSubmitCredentials(username: String, password: String) = Unit
    override fun onChooseVerificationMethod(id: VerificationMethodId) = Unit
    override fun onSubmitCode(code: String) = Unit
    override fun onResendCode() = Unit
    override fun onChooseSubaccount(id: BarsSubaccountId) = Unit
}

internal fun previewLoginState(
    step: BarsLoginStep,
    error: BarsLoginError? = null,
    isWorking: Boolean = false,
): BarsLoginState = BarsLoginState(step = step, isWorking = isWorking, error = error)
