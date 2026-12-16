package kekmech.ru.feature_bars_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_impl.presentation.compose.UpdatedAtLabel
import kekmech.ru.feature_bars_impl.presentation.compose.olderOf
import kekmech.ru.feature_bars_impl.presentation.compose.resolveUpdatedAtLabel
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class UpdatedAtFormatTest : StringSpec({

    "Less than a minute ago: just now" {
        resolve(UpdatedAt, now = UpdatedAt) shouldBe UpdatedAtLabel.JustNow
        resolve(UpdatedAt, now = UpdatedAt + 30.seconds) shouldBe UpdatedAtLabel.JustNow
        resolve(UpdatedAt, now = UpdatedAt + 59.seconds + 999.milliseconds) shouldBe UpdatedAtLabel.JustNow
    }

    "From 1 minute to 1 hour: whole minutes ago" {
        resolve(UpdatedAt, now = UpdatedAt + 1.minutes) shouldBe UpdatedAtLabel.MinutesAgo(1)
        resolve(UpdatedAt, now = UpdatedAt + 1.minutes + 59.seconds) shouldBe UpdatedAtLabel.MinutesAgo(1)
        resolve(UpdatedAt, now = UpdatedAt + 5.minutes) shouldBe UpdatedAtLabel.MinutesAgo(5)
        resolve(UpdatedAt, now = UpdatedAt + 21.minutes) shouldBe UpdatedAtLabel.MinutesAgo(21)
        resolve(UpdatedAt, now = UpdatedAt + 59.minutes + 59.seconds) shouldBe UpdatedAtLabel.MinutesAgo(59)
    }

    "From 1 hour to 6 hours: whole hours ago without minutes" {
        resolve(UpdatedAt, now = UpdatedAt + 1.hours) shouldBe UpdatedAtLabel.HoursAgo(1)
        resolve(UpdatedAt, now = UpdatedAt + 1.hours + 59.minutes) shouldBe UpdatedAtLabel.HoursAgo(1)
        resolve(UpdatedAt, now = UpdatedAt + 5.hours + 59.minutes + 59.seconds) shouldBe UpdatedAtLabel.HoursAgo(5)
    }

    "Under 6 hours across midnight: relative hours take precedence over yesterday" {
        val lateEvening = moscow(2026, 11, 25, 23, 30)
        resolve(lateEvening, now = moscow(2026, 11, 26, 1, 30)) shouldBe UpdatedAtLabel.HoursAgo(2)
        resolve(lateEvening, now = moscow(2026, 11, 26, 5, 29)) shouldBe UpdatedAtLabel.HoursAgo(5)
    }

    "6 hours or more on the same day: today at HH:mm" {
        resolve(moscow(2026, 11, 26, 8, 30), now = moscow(2026, 11, 26, 14, 30)) shouldBe
            UpdatedAtLabel.Today("08:30")
        resolve(moscow(2026, 11, 26, 0, 5), now = moscow(2026, 11, 26, 23, 55)) shouldBe
            UpdatedAtLabel.Today("00:05")
    }

    "6 hours or more from yesterday: yesterday at HH:mm" {
        resolve(moscow(2026, 11, 25, 23, 30), now = moscow(2026, 11, 26, 5, 30)) shouldBe
            UpdatedAtLabel.Yesterday("23:30")
        resolve(moscow(2026, 11, 25, 0, 15), now = moscow(2026, 11, 26, 23, 45)) shouldBe
            UpdatedAtLabel.Yesterday("00:15")
    }

    "Two calendar days ago: day before yesterday at HH:mm, including across year boundary" {
        resolve(moscow(2026, 11, 24, 14, 35), now = moscow(2026, 11, 26, 9, 0)) shouldBe
            UpdatedAtLabel.DayBeforeYesterday("14:35")
        resolve(moscow(2025, 12, 30, 22, 0), now = moscow(2026, 1, 1, 9, 0)) shouldBe
            UpdatedAtLabel.DayBeforeYesterday("22:00")
    }

    "Three or more calendar days ago in current year: day, month and time in the local zone" {
        val threeDaysAgo = moscow(2026, 11, 23, 14, 35)
        val now = moscow(2026, 11, 26, 9, 0)
        resolve(threeDaysAgo, now = now, locale = Russian) shouldBe UpdatedAtLabel.Date("23 ноября, 14:35")
        resolve(threeDaysAgo, now = now, locale = Locale.ENGLISH) shouldBe UpdatedAtLabel.Date("23 November, 14:35")
    }

    "Another year: the year too" {
        resolve(UpdatedAt, now = moscow(2027, 1, 10, 12, 0), locale = Russian) shouldBe
            UpdatedAtLabel.Date("26 ноября 2026, 14:35")
        resolve(moscow(2025, 12, 30, 22, 0), now = moscow(2026, 1, 2, 9, 0), locale = Russian) shouldBe
            UpdatedAtLabel.Date("30 декабря 2025, 22:00")
    }

    "Future timestamp falls back to absolute date" {
        resolve(UpdatedAt, now = UpdatedAt - 5.minutes, locale = Russian) shouldBe
            UpdatedAtLabel.Date("26 ноября, 14:35")
    }

    "Calendar day and time follow the provided time zone" {
        // 2026-11-25 23:30 in Moscow (+03:00), 2026-11-26 00:30 in Tbilisi (+04:00)
        val updatedAt = Instant.parse("2026-11-25T20:30:00Z")
        val now = Instant.parse("2026-11-26T04:30:00Z")

        resolveUpdatedAtLabel(updatedAt, now, Russian, Moscow) shouldBe UpdatedAtLabel.Yesterday("23:30")
        resolveUpdatedAtLabel(updatedAt, now, Russian, Tbilisi) shouldBe UpdatedAtLabel.Today("00:30")
    }

    "The older of the times, without the missing ones" {
        val older = Instant.parse("2026-11-20T08:00:00Z")
        olderOf(UpdatedAt, older, null) shouldBe older
        olderOf(null, UpdatedAt) shouldBe UpdatedAt
        olderOf(null, null).shouldBeNull()
    }
})

private val Moscow = ZoneId.of("Europe/Moscow")
private val Tbilisi = ZoneId.of("Asia/Tbilisi")
private val Russian = Locale.forLanguageTag("ru")
private val UpdatedAt = Instant.parse("2026-11-26T11:35:00Z")

private fun resolve(
    updatedAt: Instant,
    now: Instant,
    locale: Locale = Russian,
) = resolveUpdatedAtLabel(updatedAt, now, locale, Moscow)

private fun moscow(year: Int, month: Int, day: Int, hour: Int, minute: Int): Instant =
    Instant.fromEpochMilliseconds(
        LocalDateTime.of(year, month, day, hour, minute).atZone(Moscow).toInstant().toEpochMilli()
    )
