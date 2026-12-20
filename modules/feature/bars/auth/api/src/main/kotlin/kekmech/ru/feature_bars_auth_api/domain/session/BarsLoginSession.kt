package kekmech.ru.feature_bars_auth_api.domain.session

import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethodId
import kotlinx.coroutines.flow.StateFlow

/**
 * Interactive multi-step BARS login state machine.
 */
public interface BarsLoginSession {

    public val state: StateFlow<BarsLoginState>

    public suspend fun submitCredentials(username: String, password: String)

    public suspend fun chooseVerificationMethod(id: VerificationMethodId)

    public suspend fun submitCode(code: String)

    public suspend fun resendCode()

    public suspend fun chooseSubaccount(id: BarsSubaccountId)

    public suspend fun back()

    public fun cancel()
}
