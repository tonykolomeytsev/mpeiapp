package kekmech.ru.feature_bars_sdk_impl.data.mapper

import io.github.tonykolomeytsev.mpeix.sdk.Account
import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.AccountStatus
import io.github.tonykolomeytsev.mpeix.sdk.LoginError
import io.github.tonykolomeytsev.mpeix.sdk.LoginState
import io.github.tonykolomeytsev.mpeix.sdk.LoginStep
import io.github.tonykolomeytsev.mpeix.sdk.Profile
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.Resend
import io.github.tonykolomeytsev.mpeix.sdk.Subaccount
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import io.github.tonykolomeytsev.mpeix.sdk.VerificationKind as SdkVerificationKind
import io.github.tonykolomeytsev.mpeix.sdk.VerificationMethod as SdkVerificationMethod
import io.github.tonykolomeytsev.mpeix.sdk.VerificationMethodId as SdkVerificationMethodId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginError
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginStep
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.ResendOption
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationKind
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethod
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethodId

internal fun AccountId.toDomain(): BarsAccountId = BarsAccountId(value)
internal fun BarsAccountId.toSdk(): AccountId = AccountId(value)

internal fun SubaccountId.toDomain(): BarsSubaccountId = BarsSubaccountId(value)
internal fun BarsSubaccountId.toSdk(): SubaccountId = SubaccountId(value)

internal fun ProfileId.toDomain(): BarsProfileId =
    BarsProfileId(accountId = accountId.toDomain(), subaccountId = subaccountId.toDomain())

internal fun BarsProfileId.toSdk(): ProfileId =
    ProfileId(accountId = accountId.toSdk(), subaccountId = subaccountId.toSdk())

internal fun VerificationMethodId.toSdk(): SdkVerificationMethodId = SdkVerificationMethodId(value)
internal fun SdkVerificationMethodId.toDomain(): VerificationMethodId = VerificationMethodId(value)

internal fun Account.toDomain(): BarsAccount =
    BarsAccount(
        id = id.toDomain(),
        username = username,
        displayName = displayName,
        status = status.toDomain(),
        subaccounts = subaccounts.map(Subaccount::toDomain),
        lastSignedInAt = lastSignedInAt?.toJavaInstant(),
    )

internal fun AccountStatus.toDomain(): BarsAccountStatus =
    when (this) {
        AccountStatus.Unfinished -> BarsAccountStatus.Unfinished
        AccountStatus.SignedIn -> BarsAccountStatus.SignedIn
        AccountStatus.SessionExpired -> BarsAccountStatus.SessionExpired
        AccountStatus.SignedOut -> BarsAccountStatus.SignedOut
    }

internal fun Subaccount.toDomain(): BarsSubaccount =
    BarsSubaccount(
        id = id.toDomain(),
        title = title,
        group = group,
        educationLevel = educationLevel,
    )

internal fun Profile.toDomain(): BarsProfile =
    BarsProfile(
        id = id.toDomain(),
        fullName = fullName,
        lastName = lastName,
        firstName = firstName,
        middleName = middleName,
        group = group,
        educationLevel = educationLevel,
    )

internal fun LoginState.toDomain(): BarsLoginState =
    BarsLoginState(
        step = step.toDomain(),
        isWorking = isWorking,
        error = error?.toDomain(),
    )

internal fun LoginStep.toDomain(): BarsLoginStep =
    when (this) {
        is LoginStep.EnterCredentials -> BarsLoginStep.EnterCredentials(prefilledUsername)
        is LoginStep.ChooseVerificationMethod -> BarsLoginStep.ChooseVerificationMethod(
            methods = methods.map(SdkVerificationMethod::toDomain),
        )
        is LoginStep.EnterCode -> BarsLoginStep.EnterCode(
            method = method.toDomain(),
            resend = resend.toDomain(),
            canChangeMethod = canChangeMethod,
        )
        is LoginStep.ChooseSubaccount -> BarsLoginStep.ChooseSubaccount(
            subaccounts = subaccounts.map(Subaccount::toDomain),
        )
        is LoginStep.Completed -> BarsLoginStep.Completed(profileId.toDomain())
        is LoginStep.Aborted -> BarsLoginStep.Aborted(reason.toDomain())
    }

internal fun SdkVerificationMethod.toDomain(): VerificationMethod =
    VerificationMethod(
        id = id.toDomain(),
        kind = kind.toDomain(),
        label = label,
    )

internal fun SdkVerificationKind.toDomain(): VerificationKind =
    when (this) {
        SdkVerificationKind.Telegram -> VerificationKind.Telegram
        SdkVerificationKind.Vk -> VerificationKind.Vk
        SdkVerificationKind.Max -> VerificationKind.Max
        SdkVerificationKind.Totp -> VerificationKind.Totp
        SdkVerificationKind.TemporaryCode -> VerificationKind.TemporaryCode
        SdkVerificationKind.Unknown -> VerificationKind.Unknown
    }

internal fun Resend.toDomain(): ResendOption =
    when (this) {
        is Resend.Unsupported -> ResendOption.Unsupported
        is Resend.AvailableAt -> ResendOption.AvailableAt(at.toJavaInstant())
    }

internal fun LoginError.toDomain(): BarsLoginError =
    when (this) {
        is LoginError.InvalidCredentials -> BarsLoginError.InvalidCredentials
        is LoginError.InvalidCode -> BarsLoginError.InvalidCode
        is LoginError.CodeExpired -> BarsLoginError.CodeExpired
        is LoginError.AttemptExpired -> BarsLoginError.AttemptExpired
        is LoginError.Rejected -> BarsLoginError.Rejected(message)
        is LoginError.Sdk -> BarsLoginError.Remote(error.toDomain())
    }
