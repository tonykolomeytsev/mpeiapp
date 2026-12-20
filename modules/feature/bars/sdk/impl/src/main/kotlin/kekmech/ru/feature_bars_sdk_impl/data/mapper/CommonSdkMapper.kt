package kekmech.ru.feature_bars_sdk_impl.data.mapper

import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.SiteDate
import io.github.tonykolomeytsev.mpeix.sdk.SiteTime
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.DataCompleteness
import kekmech.ru.lib_cached_data.RefreshResult
import kekmech.ru.lib_cached_data.RefreshState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult as SdkRefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState as SdkRefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource as SdkResource
import kotlin.time.Instant as KotlinInstant

internal fun KotlinInstant.toJavaInstant(): Instant =
    Instant.ofEpochSecond(epochSeconds, nanosecondsOfSecond.toLong())

internal fun SiteDate.toLocalDateOrNull(): LocalDate? =
    runCatching { LocalDate.of(year, month, day) }.getOrNull()

internal fun SiteDate.formatRawDate(): String =
    "${day.toString().padStart(2, '0')}.${month.toString().padStart(2, '0')}.$year"

internal fun SiteTime.toLocalTimeOrNull(): LocalTime? =
    runCatching { LocalTime.of(hour, minute) }.getOrNull()

internal fun SdkError.toDomain(): BarsError {
    val diagnostic = diagnosticId.value
    return when (this) {
        is SdkError.NoConnection -> BarsError.NoConnection(diagnostic)
        is SdkError.Timeout -> BarsError.Timeout(diagnostic)
        is SdkError.SiteUnavailable -> BarsError.ServiceUnavailable(diagnostic, httpCode)
        is SdkError.SessionExpired -> BarsError.SessionExpired(diagnostic)
        is SdkError.SignedOut -> BarsError.SignedOut(diagnostic)
        is SdkError.SiteChanged -> BarsError.FormatChanged(diagnostic)
        is SdkError.MandatoryQuestionnaires -> BarsError.MandatoryQuestionnaires(
            diagnosticId = diagnostic,
            url = url,
            message = message,
        )
        is SdkError.Unexpected -> BarsError.Unexpected(diagnostic)
    }
}

internal fun Completeness.toDomain(): DataCompleteness =
    when (this) {
        Completeness.Complete -> DataCompleteness.Complete
        Completeness.Partial -> DataCompleteness.Partial
    }

internal fun SdkRefreshState.toDomain(): RefreshState<BarsError> =
    when (this) {
        is SdkRefreshState.Idle -> RefreshState.Idle
        is SdkRefreshState.InProgress -> RefreshState.InProgress
        is SdkRefreshState.Failed -> RefreshState.Failed(
            error = error.toDomain(),
            at = at.toJavaInstant(),
        )
    }

internal fun <T : Any, R : Any> SdkResource<T>.toCachedData(
    transform: (T) -> R,
): CachedData<R, BarsError> {
    val currentValue = value
    if (currentValue != null) {
        return CachedData.Loaded(
            value = transform(currentValue),
            updatedAt = updatedAt?.toJavaInstant(),
            completeness = completeness.toDomain(),
            refresh = refresh.toDomain(),
        )
    }
    return when (val state = refresh) {
        is SdkRefreshState.Failed -> CachedData.Failed(
            error = state.error.toDomain(),
            at = state.at.toJavaInstant(),
        )
        is SdkRefreshState.Idle,
        is SdkRefreshState.InProgress -> CachedData.Loading
    }
}

internal fun SdkRefreshResult.toDomain(): RefreshResult<BarsError> =
    when (this) {
        is SdkRefreshResult.Updated -> RefreshResult.Updated
        is SdkRefreshResult.Kept -> RefreshResult.Kept
        is SdkRefreshResult.Failed -> RefreshResult.Failed(error.toDomain())
    }
