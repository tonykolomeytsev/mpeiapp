package kekmech.ru.feature_bars_impl

import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.LoginError
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.feature_bars_impl.presentation.compose.mandatoryQuestionnairesError
import kekmech.ru.feature_bars_impl.presentation.screen.login.layout.text
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.cacheReasons
import kotlin.time.Instant

internal class MandatoryQuestionnairesTest : StringSpec({

    "Cached resource failing with MandatoryQuestionnaires exposes the questionnaires reason with its URL" {
        val error = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)
        val resource = Resource(
            value = "cached",
            updatedAt = null,
            refresh = RefreshState.Failed(error, FailedAt),
            completeness = Completeness.Complete,
        )

        resource.cacheReasons() shouldContainExactly setOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
        )
    }

    "Resource without cached value produces no cache reasons" {
        val error = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)
        val resource = Resource<String>(
            value = null,
            updatedAt = null,
            refresh = RefreshState.Failed(error, FailedAt),
            completeness = Completeness.Complete,
        )

        resource.cacheReasons().shouldBeEmpty()
    }

    "Cache reasons sort with MandatoryQuestionnaires first" {
        val reasons = setOf(
            ShowingFromCacheReason.NetworkError,
            ShowingFromCacheReason.SessionExpired,
            ShowingFromCacheReason.ProcessingFailed,
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
        )

        reasons.sorted() shouldContainExactly listOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
            ShowingFromCacheReason.ProcessingFailed,
            ShowingFromCacheReason.SessionExpired,
            ShowingFromCacheReason.NetworkError,
        )
    }

    "LoginError text uses site message for MandatoryQuestionnaires without diagnostic code" {
        val error = LoginError.Sdk(SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage))

        error.text() shouldBe SiteMessage
        error.text() shouldNotContain Diagnostic.value
    }

    "LoginError text falls back when MandatoryQuestionnaires or Rejected has no message" {
        val blankQuestionnaires = LoginError.Sdk(SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, "  "))
        val nullQuestionnaires = LoginError.Sdk(SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, null))

        blankQuestionnaires.text() shouldBe
            "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты на сайте"
        nullQuestionnaires.text() shouldBe
            "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты на сайте"
        LoginError.Rejected("   ").text() shouldBe "Сайт БАРС отклонил вход"
        LoginError.Rejected("Подтвердите email").text() shouldBe "Подтвердите email"
    }

    "mandatoryQuestionnairesError extracts only SdkError.MandatoryQuestionnaires from SdkErrorException" {
        val questionnaires = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)

        SdkErrorException(questionnaires).mandatoryQuestionnairesError() shouldBe questionnaires
        SdkErrorException(SdkError.NoConnection(Diagnostic)).mandatoryQuestionnairesError().shouldBeNull()
        IllegalStateException("other").mandatoryQuestionnairesError().shouldBeNull()
    }
}) {

    private companion object {
        val Diagnostic = DiagnosticId("TEST-0001")
        val FailedAt: Instant = Instant.parse("2026-12-01T12:00:00Z")
        const val QuestionnairesUrl = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer"
        const val SiteMessage = "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты."
    }
}
