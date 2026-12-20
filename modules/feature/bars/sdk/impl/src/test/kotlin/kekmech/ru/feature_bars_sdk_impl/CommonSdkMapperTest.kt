package kekmech.ru.feature_bars_sdk_impl

import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.PageType
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult as SdkRefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState as SdkRefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource as SdkResource
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.SiteDate
import io.github.tonykolomeytsev.mpeix.sdk.SiteTime
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_sdk_impl.data.mapper.formatRawDate
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toCachedData
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toJavaInstant
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toLocalDateOrNull
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toLocalTimeOrNull
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.DataCompleteness
import kekmech.ru.lib_cached_data.RefreshResult
import kekmech.ru.lib_cached_data.RefreshState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.time.Instant as KotlinInstant

internal class CommonSdkMapperTest : StringSpec({

    "Instant conversion preserves exact epoch seconds and nanoseconds" {
        val kotlinInstant = KotlinInstant.parse("2026-12-10T14:35:12.123456789Z")
        kotlinInstant.toJavaInstant() shouldBe Instant.parse("2026-12-10T14:35:12.123456789Z")
    }

    "SiteDate maps valid dates and safely returns null for invalid calendar dates" {
        SiteDate(2026, 4, 6).toLocalDateOrNull() shouldBe LocalDate.of(2026, 4, 6)
        SiteDate(2026, 4, 6).formatRawDate() shouldBe "06.04.2026"
        SiteDate(2026, 2, 30).toLocalDateOrNull().shouldBeNull()
        SiteDate(2026, 2, 30).formatRawDate() shouldBe "30.02.2026"
    }

    "SiteTime maps valid times and safely returns null for out-of-range values" {
        SiteTime(9, 20).toLocalTimeOrNull() shouldBe LocalTime.of(9, 20)
        SiteTime(25, 99).toLocalTimeOrNull().shouldBeNull()
    }

    "SdkError maps all variants into domain BarsError without leaking accountId" {
        val diag = DiagnosticId("D-1")
        SdkError.NoConnection(diag).toDomain().apply {
            this shouldBe BarsError.NoConnection("D-1")
            isTransient.shouldBeTrue()
        }
        SdkError.Timeout(diag).toDomain().apply {
            this shouldBe BarsError.Timeout("D-1")
            isTransient.shouldBeTrue()
        }
        SdkError.SiteUnavailable(diag, 503).toDomain().apply {
            this shouldBe BarsError.ServiceUnavailable("D-1", 503)
            isTransient.shouldBeTrue()
        }
        SdkError.SessionExpired(diag, AccountId("acc")).toDomain().apply {
            this shouldBe BarsError.SessionExpired("D-1")
            isTransient.shouldBeFalse()
        }
        SdkError.SignedOut(diag, AccountId("acc")).toDomain().apply {
            this shouldBe BarsError.SignedOut("D-1")
            isTransient.shouldBeFalse()
        }
        SdkError.SiteChanged(diag, PageType.AcademicPerformance).toDomain() shouldBe BarsError.FormatChanged("D-1")
        SdkError.MandatoryQuestionnaires(diag, "https://bars.mpei.ru/q", "Fill it").toDomain().apply {
            this shouldBe BarsError.MandatoryQuestionnaires("D-1", "https://bars.mpei.ru/q", "Fill it")
            isTransient.shouldBeFalse()
        }
        SdkError.Unexpected(diag).toDomain() shouldBe BarsError.Unexpected("D-1")
    }

    "SdkResource maps missing value without error to CachedData.Loading" {
        val idle = SdkResource<String>(null, null, SdkRefreshState.Idle, Completeness.Complete)
        val inProgress = SdkResource<String>(null, null, SdkRefreshState.InProgress, Completeness.Partial)

        idle.toCachedData { it } shouldBe CachedData.Loading
        inProgress.toCachedData { it } shouldBe CachedData.Loading
    }

    "SdkResource maps missing value with failed refresh to CachedData.Failed" {
        val at = KotlinInstant.parse("2026-12-10T10:00:00Z")
        val resource = SdkResource<String>(
            value = null,
            updatedAt = null,
            refresh = SdkRefreshState.Failed(SdkError.NoConnection(DiagnosticId("D-2")), at),
            completeness = Completeness.Complete,
        )

        resource.toCachedData { it } shouldBe CachedData.Failed(
            error = BarsError.NoConnection("D-2"),
            at = Instant.parse("2026-12-10T10:00:00Z"),
        )
    }

    "SdkResource maps cached value with partial completeness and failed refresh to CachedData.Loaded" {
        val updatedAt = KotlinInstant.parse("2026-12-09T09:00:00Z")
        val failedAt = KotlinInstant.parse("2026-12-10T10:00:00Z")
        val resource = SdkResource(
            value = 42,
            updatedAt = updatedAt,
            refresh = SdkRefreshState.Failed(SdkError.Timeout(DiagnosticId("D-3")), failedAt),
            completeness = Completeness.Partial,
        )

        resource.toCachedData { it.toString() } shouldBe CachedData.Loaded(
            value = "42",
            updatedAt = Instant.parse("2026-12-09T09:00:00Z"),
            completeness = DataCompleteness.Partial,
            refresh = RefreshState.Failed(
                error = BarsError.Timeout("D-3"),
                at = Instant.parse("2026-12-10T10:00:00Z"),
            ),
        )
    }

    "SdkRefreshResult maps Updated, Kept, and Failed" {
        val diag = DiagnosticId("D-4")
        SdkRefreshResult.Updated.toDomain() shouldBe RefreshResult.Updated
        SdkRefreshResult.Kept(diag).toDomain() shouldBe RefreshResult.Kept
        SdkRefreshResult.Failed(SdkError.NoConnection(diag)).toDomain() shouldBe
            RefreshResult.Failed(BarsError.NoConnection("D-4"))
    }
})
