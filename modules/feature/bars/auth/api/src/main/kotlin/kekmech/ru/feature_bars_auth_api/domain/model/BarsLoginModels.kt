package kekmech.ru.feature_bars_auth_api.domain.model

import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import java.time.Instant

public data class BarsLoginState(
    val step: BarsLoginStep,
    /** A request for the current step is running. Disable inputs, show progress. */
    val isWorking: Boolean,
    /** Error of the last action on the current step. Cleared by the next action. */
    val error: BarsLoginError?,
)

public sealed interface BarsLoginStep {

    public data class EnterCredentials(val prefilledUsername: String?) : BarsLoginStep

    public data class ChooseVerificationMethod(val methods: List<VerificationMethod>) : BarsLoginStep

    public data class EnterCode(
        val method: VerificationMethod,
        val resend: ResendOption,
        val canChangeMethod: Boolean,
    ) : BarsLoginStep

    public data class ChooseSubaccount(val subaccounts: List<BarsSubaccount>) : BarsLoginStep

    public data class Completed(val profileId: BarsProfileId) : BarsLoginStep

    public data class Aborted(val reason: BarsLoginError) : BarsLoginStep
}

@JvmInline
public value class VerificationMethodId(public val value: String)

public data class VerificationMethod(
    val id: VerificationMethodId,
    val kind: VerificationKind,
    val label: String,
)

public enum class VerificationKind {
    Telegram,
    Vk,
    Max,
    Totp,
    TemporaryCode,
    Unknown,
}

public sealed interface ResendOption {
    public data object Unsupported : ResendOption
    public data class AvailableAt(val at: Instant) : ResendOption
}

public sealed interface BarsLoginError {
    public data object InvalidCredentials : BarsLoginError
    public data object InvalidCode : BarsLoginError
    public data object CodeExpired : BarsLoginError
    public data object AttemptExpired : BarsLoginError
    public data object TooManyCodeAttempts : BarsLoginError
    public data class Rejected(val message: String?) : BarsLoginError
    public data class Remote(val error: BarsError) : BarsLoginError
}
