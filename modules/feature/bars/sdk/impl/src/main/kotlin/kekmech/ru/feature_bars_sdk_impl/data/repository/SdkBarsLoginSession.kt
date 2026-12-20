package kekmech.ru.feature_bars_sdk_impl.data.repository

import io.github.tonykolomeytsev.mpeix.sdk.LoginAttempt
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethodId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.feature_bars_sdk_impl.data.sdk.MappedStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class SdkBarsLoginSession(
    private val attempt: LoginAttempt,
) : BarsLoginSession {

    override val state: StateFlow<BarsLoginState> =
        MappedStateFlow(attempt.state) { it.toDomain() }

    override suspend fun submitCredentials(username: String, password: String) {
        attempt.submitCredentials(username, password)
    }

    override suspend fun chooseVerificationMethod(id: VerificationMethodId) {
        attempt.chooseVerificationMethod(id.toSdk())
    }

    override suspend fun submitCode(code: String) {
        attempt.submitCode(code)
    }

    override suspend fun resendCode() {
        attempt.resendCode()
    }

    override suspend fun chooseSubaccount(id: BarsSubaccountId) {
        attempt.chooseSubaccount(id.toSdk())
    }

    override suspend fun back() {
        attempt.back()
    }

    override fun cancel() {
        attempt.cancel()
    }
}
