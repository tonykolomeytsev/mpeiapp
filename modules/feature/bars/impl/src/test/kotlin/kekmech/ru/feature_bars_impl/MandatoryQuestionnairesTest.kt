package kekmech.ru.feature_bars_impl

import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState as SdkRefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.feature_bars_impl.presentation.compose.mandatoryQuestionnairesError
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.cacheReasons
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshState
import java.time.Instant as JavaInstant
import kotlin.time.Instant

internal class MandatoryQuestionnairesTest : StringSpec({

    "Cached domain data failing with MandatoryQuestionnaires exposes the questionnaires reason with its URL" {
        val error = BarsError.MandatoryQuestionnaires(Diagnostic.value, QuestionnairesUrl, SiteMessage)
        val data: CachedData<String, BarsError> = CachedData.Loaded(
            value = "cached",
            updatedAt = null,
            refresh = RefreshState.Failed(error, JavaInstant.parse("2026-12-01T12:00:00Z")),
        )

        data.cacheReasons() shouldContainExactly setOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
        )
    }

    "Failed domain data without cached value produces no cache reasons" {
        val error = BarsError.MandatoryQuestionnaires(Diagnostic.value, QuestionnairesUrl, SiteMessage)
        val data: CachedData<String, BarsError> =
            CachedData.Failed(error, JavaInstant.parse("2026-12-01T12:00:00Z"))

        data.cacheReasons().shouldBeEmpty()
    }

    "Cached SDK resource failing with MandatoryQuestionnaires exposes the questionnaires reason with its URL" {
        val error = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)
        val resource = Resource(
            value = "cached",
            updatedAt = null,
            refresh = SdkRefreshState.Failed(error, FailedAt),
            completeness = Completeness.Complete,
        )

        resource.cacheReasons() shouldContainExactly setOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
        )
    }

    "SDK resource without cached value produces no cache reasons" {
        val error = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)
        val resource = Resource<String>(
            value = null,
            updatedAt = null,
            refresh = SdkRefreshState.Failed(error, FailedAt),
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

    "mandatoryQuestionnairesError extracts MandatoryQuestionnaires from BarsException and SdkErrorException" {
        val domainError = BarsError.MandatoryQuestionnaires(Diagnostic.value, QuestionnairesUrl, SiteMessage)
        val sdkError = SdkError.MandatoryQuestionnaires(Diagnostic, QuestionnairesUrl, SiteMessage)

        BarsException(domainError).mandatoryQuestionnairesError() shouldBe domainError
        SdkErrorException(sdkError).mandatoryQuestionnairesError() shouldBe domainError
        BarsException(BarsError.NoConnection(Diagnostic.value)).mandatoryQuestionnairesError().shouldBeNull()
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
