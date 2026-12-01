package kekmech.ru.feature_bars_impl.curriculum

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

internal class CurriculumUploadWindowTest : StringSpec({

    "Daytime and evening: a moment of the coming night's 00:00..04:00" {
        listOf(moscow(8, 0), moscow(14, 0), moscow(23, 59)).forEach { now ->
            runsOf(now).forEach { run ->
                run.toLocalDate() shouldBe Today.plusDays(1)
                run.shouldBeInWindow()
            }
        }
    }

    "A run inside the window, or delayed past it, plans the next night" {
        listOf(moscow(0, 0), moscow(3, 59), moscow(6, 0)).forEach { now ->
            runsOf(now).forEach { run ->
                run.toLocalDate() shouldBe Today.plusDays(1)
                run.shouldBeInWindow()
            }
        }
    }

    "Every night is a different moment" {
        runsOf(moscow(12, 0)).distinct().size shouldNotBe 1
    }

    "The whole window is used" {
        runsOf(moscow(12, 0)).map { it.hour }.toSet() shouldContainOnly (0..3).toSet()
    }

    "Device time zone doesn't matter, the window is in Moscow" {
        // 00:30 in Tbilisi is 23:30 of the day before in Moscow: tonight's Moscow window is still ahead
        val tbilisi = ZonedDateTime.of(LocalDateTime.of(Today, LocalTime.of(0, 30)), ZoneId.of("Asia/Tbilisi"))
        runsOf(tbilisi).forEach { run ->
            run.toLocalDate() shouldBe Today
            run.shouldBeInWindow()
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
                CurriculumUploadWindow.nextRun(now, Random(seed)).atZone(Moscow).toLocalDateTime()
            }

        fun LocalDateTime.shouldBeInWindow() {
            toLocalTime() shouldBeLessThan LocalTime.of(4, 0)
        }
    }
}
