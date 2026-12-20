package kekmech.ru.feature_bars_sdk_impl

import io.github.tonykolomeytsev.mpeix.sdk.Account
import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.AccountStatus
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.LoginError
import io.github.tonykolomeytsev.mpeix.sdk.LoginState
import io.github.tonykolomeytsev.mpeix.sdk.LoginStep
import io.github.tonykolomeytsev.mpeix.sdk.Profile
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.Resend
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.Subaccount
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import io.github.tonykolomeytsev.mpeix.sdk.VerificationKind as SdkVerificationKind
import io.github.tonykolomeytsev.mpeix.sdk.VerificationMethod as SdkVerificationMethod
import io.github.tonykolomeytsev.mpeix.sdk.VerificationMethodId as SdkVerificationMethodId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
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
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import java.time.Instant
import kotlin.time.Instant as KotlinInstant

internal class AuthSdkMapperTest : StringSpec({

    "Account and Subaccount map cleanly to domain" {
        val signedInAt = KotlinInstant.parse("2026-12-10T08:00:00Z")
        val sdkAccount = Account(
            id = AccountId("acc-1"),
            username = "IvanovII",
            displayName = "Иванов Иван Иванович",
            status = AccountStatus.SignedIn,
            subaccounts = listOf(
                Subaccount(SubaccountId("sub-1"), "Бакалавриат", "А-08-24", "Бакалавриат"),
            ),
            lastSignedInAt = signedInAt,
        )

        sdkAccount.toDomain() shouldBe BarsAccount(
            id = BarsAccountId("acc-1"),
            username = "IvanovII",
            displayName = "Иванов Иван Иванович",
            status = BarsAccountStatus.SignedIn,
            subaccounts = listOf(
                BarsSubaccount(BarsSubaccountId("sub-1"), "Бакалавриат", "А-08-24", "Бакалавриат"),
            ),
            lastSignedInAt = Instant.parse("2026-12-10T08:00:00Z"),
        )
    }

    "Profile maps cleanly to domain" {
        val sdkProfile = Profile(
            id = ProfileId(AccountId("acc-1"), SubaccountId("sub-1")),
            fullName = "Иванов Иван Иванович",
            lastName = "Иванов",
            firstName = "Иван",
            middleName = "Иванович",
            group = "А-08-24",
            educationLevel = "бакалавриат",
        )

        sdkProfile.toDomain() shouldBe BarsProfile(
            id = BarsProfileId(BarsAccountId("acc-1"), BarsSubaccountId("sub-1")),
            fullName = "Иванов Иван Иванович",
            lastName = "Иванов",
            firstName = "Иван",
            middleName = "Иванович",
            group = "А-08-24",
            educationLevel = "бакалавриат",
        )
    }

    "LoginState maps EnterCode step and MandatoryQuestionnaires error" {
        val resendAt = KotlinInstant.parse("2026-12-10T12:01:00Z")
        val enterCodeState = LoginState(
            step = LoginStep.EnterCode(
                method = SdkVerificationMethod(SdkVerificationMethodId("m1"), SdkVerificationKind.Telegram, "Telegram"),
                resend = Resend.AvailableAt(resendAt),
                canChangeMethod = true,
            ),
            isWorking = false,
            error = LoginError.InvalidCode,
        )

        enterCodeState.toDomain() shouldBe BarsLoginState(
            step = BarsLoginStep.EnterCode(
                method = VerificationMethod(VerificationMethodId("m1"), VerificationKind.Telegram, "Telegram"),
                resend = ResendOption.AvailableAt(Instant.parse("2026-12-10T12:01:00Z")),
                canChangeMethod = true,
            ),
            isWorking = false,
            error = BarsLoginError.InvalidCode,
        )

        val aborted = LoginState(
            step = LoginStep.Aborted(
                LoginError.Sdk(
                    SdkError.MandatoryQuestionnaires(
                        diagnosticId = DiagnosticId("Q-1"),
                        url = "https://bars.mpei.ru/q",
                        message = "Заполните анкету",
                    )
                )
            ),
            isWorking = false,
            error = null,
        )

        aborted.toDomain() shouldBe BarsLoginState(
            step = BarsLoginStep.Aborted(
                BarsLoginError.Remote(
                    BarsError.MandatoryQuestionnaires(
                        diagnosticId = "Q-1",
                        url = "https://bars.mpei.ru/q",
                        message = "Заполните анкету",
                    )
                )
            ),
            isWorking = false,
            error = null,
        )
    }
})
