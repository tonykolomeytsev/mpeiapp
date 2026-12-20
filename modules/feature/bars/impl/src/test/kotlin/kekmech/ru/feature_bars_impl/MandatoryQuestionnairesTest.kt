package kekmech.ru.feature_bars_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.cacheReasons
import kekmech.ru.feature_bars_ui.mandatoryQuestionnairesError
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshState
import java.time.Instant

internal class MandatoryQuestionnairesTest : StringSpec({

    "Cached domain data failing with MandatoryQuestionnaires exposes the questionnaires reason with its URL" {
        val error = BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, SiteMessage)
        val data: CachedData<String, BarsError> = CachedData.Loaded(
            value = "cached",
            updatedAt = null,
            refresh = RefreshState.Failed(error, FailedAt),
        )

        data.cacheReasons() shouldContainExactly setOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(QuestionnairesUrl),
        )
    }

    "Failed domain data without cached value produces no cache reasons" {
        val error = BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, SiteMessage)
        val data: CachedData<String, BarsError> = CachedData.Failed(error, FailedAt)

        data.cacheReasons().shouldBeEmpty()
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

    "mandatoryQuestionnairesError extracts MandatoryQuestionnaires from BarsException" {
        val domainError = BarsError.MandatoryQuestionnaires(DiagnosticId, QuestionnairesUrl, SiteMessage)

        BarsException(domainError).mandatoryQuestionnairesError() shouldBe domainError
        BarsException(BarsError.NoConnection(DiagnosticId)).mandatoryQuestionnairesError().shouldBeNull()
        IllegalStateException("other").mandatoryQuestionnairesError().shouldBeNull()
    }
}) {

    private companion object {
        const val DiagnosticId = "TEST-0001"
        val FailedAt: Instant = Instant.parse("2026-12-01T12:00:00Z")
        const val QuestionnairesUrl = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer"
        const val SiteMessage = "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты."
    }
}
