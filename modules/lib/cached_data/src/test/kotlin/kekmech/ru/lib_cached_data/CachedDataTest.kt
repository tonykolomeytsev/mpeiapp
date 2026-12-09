package kekmech.ru.lib_cached_data

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.time.Instant

internal class CachedDataTest : StringSpec({

    val t1 = Instant.parse("2026-11-26T10:00:00Z")
    val t2 = Instant.parse("2026-11-26T11:00:00Z")

    "Loading exposes null value and updatedAt" {
        val state: CachedData<String, String> = CachedData.Loading

        state.valueOrNull.shouldBeNull()
        state.updatedAtOrNull.shouldBeNull()
    }

    "Failed exposes null value and updatedAt" {
        val state: CachedData<String, String> = CachedData.Failed(error = "offline", at = t1)

        state.valueOrNull.shouldBeNull()
        state.updatedAtOrNull.shouldBeNull()
    }

    "Loaded exposes value, updatedAt, completeness, and refresh flags" {
        val loaded = CachedData.Loaded(
            value = "data",
            updatedAt = t1,
            completeness = DataCompleteness.Partial,
            refresh = RefreshState.InProgress,
        )

        loaded.valueOrNull shouldBe "data"
        loaded.updatedAtOrNull shouldBe t1
        loaded.isPartial.shouldBeTrue()
        loaded.isRefreshing.shouldBeTrue()

        val idle = CachedData.Loaded<String, String>(value = "data")
        idle.updatedAtOrNull.shouldBeNull()
        idle.isPartial.shouldBeFalse()
        idle.isRefreshing.shouldBeFalse()
    }

    "CachedData.map transforms Loaded value and preserves metadata" {
        val failedRefresh = RefreshState.Failed(error = "timeout", at = t2)
        val loaded: CachedData<Int, String> = CachedData.Loaded(
            value = 21,
            updatedAt = t1,
            completeness = DataCompleteness.Partial,
            refresh = failedRefresh,
        )

        loaded.map { it * 2 } shouldBe CachedData.Loaded(
            value = 42,
            updatedAt = t1,
            completeness = DataCompleteness.Partial,
            refresh = failedRefresh,
        )
    }

    "CachedData.map passes Loading and Failed through without invoking transform" {
        var called = false
        val loading: CachedData<Int, String> = CachedData.Loading
        val failed: CachedData<Int, String> = CachedData.Failed(error = "err", at = t1)

        loading.map {
            called = true
            it.toString()
        } shouldBe CachedData.Loading

        failed.map {
            called = true
            it.toString()
        } shouldBe failed

        called.shouldBeFalse()
    }

    "CachedData.mapError transforms initial Failed error and Loaded refresh error" {
        val initialFailed: CachedData<String, Int> = CachedData.Failed(error = 503, at = t1)
        initialFailed.mapError { "HTTP $it" } shouldBe CachedData.Failed(error = "HTTP 503", at = t1)

        val loadedWithRefreshError: CachedData<String, Int> = CachedData.Loaded(
            value = "cached",
            updatedAt = t1,
            completeness = DataCompleteness.Partial,
            refresh = RefreshState.Failed(error = 500, at = t2),
        )
        loadedWithRefreshError.mapError { "HTTP $it" } shouldBe CachedData.Loaded(
            value = "cached",
            updatedAt = t1,
            completeness = DataCompleteness.Partial,
            refresh = RefreshState.Failed(error = "HTTP 500", at = t2),
        )

        val loadedIdle: CachedData<String, Int> = CachedData.Loaded(value = "cached", updatedAt = t1)
        loadedIdle.mapError { "HTTP $it" } shouldBe CachedData.Loaded(value = "cached", updatedAt = t1)

        val loading: CachedData<String, Int> = CachedData.Loading
        loading.mapError { "HTTP $it" } shouldBe CachedData.Loading
    }

    "RefreshState helpers expose error and mapError cleanly" {
        val idle: RefreshState<Int> = RefreshState.Idle
        val inProgress: RefreshState<Int> = RefreshState.InProgress
        val failed: RefreshState<Int> = RefreshState.Failed(error = 408, at = t1)

        idle.errorOrNull.shouldBeNull()
        inProgress.errorOrNull.shouldBeNull()
        failed.errorOrNull shouldBe 408

        idle.mapError { it.toString() } shouldBe RefreshState.Idle
        inProgress.mapError { it.toString() } shouldBe RefreshState.InProgress
        failed.mapError { it.toString() } shouldBe RefreshState.Failed(error = "408", at = t1)
    }

    "RefreshResult helpers expose success, error, and mapError cleanly" {
        val updated: RefreshResult<Int> = RefreshResult.Updated
        val kept: RefreshResult<Int> = RefreshResult.Kept
        val failed: RefreshResult<Int> = RefreshResult.Failed(error = 502)

        updated.isSuccess.shouldBeTrue()
        kept.isSuccess.shouldBeTrue()
        failed.isSuccess.shouldBeFalse()

        updated.errorOrNull.shouldBeNull()
        kept.errorOrNull.shouldBeNull()
        failed.errorOrNull shouldBe 502

        updated.mapError { it.toString() } shouldBe RefreshResult.Updated
        kept.mapError { it.toString() } shouldBe RefreshResult.Kept
        failed.mapError { it.toString() } shouldBe RefreshResult.Failed(error = "502")
    }

    "CachedData and RefreshResult are covariant in T and E" {
        val specific: CachedData<String, IllegalStateException> = CachedData.Loaded(
            value = "ok",
            updatedAt = t1,
            refresh = RefreshState.Failed(IllegalStateException("boom"), t2),
        )
        val widened: CachedData<CharSequence, Exception> = specific
        widened.valueOrNull shouldBe "ok"

        val specificResult: RefreshResult<IllegalArgumentException> =
            RefreshResult.Failed(IllegalArgumentException("bad"))
        val widenedResult: RefreshResult<Exception> = specificResult
        widenedResult.errorOrNull?.message shouldBe "bad"
    }
})
