package kekmech.ru.feature_bars_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kekmech.ru.feature_bars_impl.sync.BarsSyncWindow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

internal class BarsSyncWindowTest : StringSpec({

    "Before 08:00, a run delayed past midnight included: a moment of today's morning window" {
        listOf(moscow(0, 0), moscow(0, 30), moscow(7, 59)).forEach { now ->
            runsOf(now).forEach { run ->
                run.toLocalDate() shouldBe Today
                run.shouldBeInMorningWindow()
            }
        }
    }

    "Morning and afternoon (08:00..18:00): a moment of today's evening window" {
        listOf(moscow(8, 0), moscow(10, 30), moscow(12, 59), moscow(13, 0), moscow(15, 0), moscow(17, 59))
            .forEach { now ->
                runsOf(now).forEach { run ->
                    run.toLocalDate() shouldBe Today
                    run.shouldBeInEveningWindow()
                }
            }
    }

    "Evening and late night (from 18:00): a moment of tomorrow's morning window" {
        listOf(moscow(18, 0), moscow(20, 30), moscow(22, 59), moscow(23, 30)).forEach { now ->
            runsOf(now).forEach { run ->
                run.toLocalDate() shouldBe Today.plusDays(1)
                run.shouldBeInMorningWindow()
            }
        }
    }

    "Every run picks a different moment" {
        runsOf(moscow(0, 30)).distinct().size shouldNotBe 1
        runsOf(moscow(10, 0)).distinct().size shouldNotBe 1
    }

    "Both windows are fully used, moments aren't stuck near one end" {
        runsOf(moscow(0, 30)).map { it.hour }.toSet() shouldContainOnly (8..12).toSet()
        runsOf(moscow(10, 0)).map { it.hour }.toSet() shouldContainOnly (18..22).toSet()
    }

    "Device time zone doesn't matter, the windows are in Moscow" {
        // 07:30 in Tbilisi is 06:30 in Moscow: today's morning window hasn't started there yet
        val tbilisiMorning = ZonedDateTime.of(LocalDateTime.of(Today, LocalTime.of(7, 30)), ZoneId.of("Asia/Tbilisi"))
        runsOf(tbilisiMorning).forEach { run ->
            run.toLocalDate() shouldBe Today
            run.shouldBeInMorningWindow()
        }

        // 18:30 in Tbilisi is 17:30 in Moscow: today's evening window hasn't started there yet
        val tbilisiEvening = ZonedDateTime.of(LocalDateTime.of(Today, LocalTime.of(18, 30)), ZoneId.of("Asia/Tbilisi"))
        runsOf(tbilisiEvening).forEach { run ->
            run.toLocalDate() shouldBe Today
            run.shouldBeInEveningWindow()
        }
    }
}) {

    private companion object {

        val Moscow: ZoneId = ZoneId.of("Europe/Moscow")
        val Today: LocalDate = LocalDate.of(2026, 11, 20)

        fun moscow(hour: Int, minute: Int): ZonedDateTime =
            ZonedDateTime.of(LocalDateTime.of(Today, LocalTime.of(hour, minute)), Moscow)

        /** Planned runs as Moscow local time, for many seeds */
        fun runsOf(now: ZonedDateTime): List<LocalDateTime> =
            (0 until 1000).map { seed ->
                BarsSyncWindow.nextRun(now, Random(seed)).atZone(Moscow).toLocalDateTime()
            }

        fun LocalDateTime.shouldBeInMorningWindow() {
            toLocalTime() shouldBeGreaterThanOrEqualTo LocalTime.of(8, 0)
            toLocalTime() shouldBeLessThan LocalTime.of(13, 0)
        }

        fun LocalDateTime.shouldBeInEveningWindow() {
            toLocalTime() shouldBeGreaterThanOrEqualTo LocalTime.of(18, 0)
            toLocalTime() shouldBeLessThan LocalTime.of(23, 0)
        }
    }
}
