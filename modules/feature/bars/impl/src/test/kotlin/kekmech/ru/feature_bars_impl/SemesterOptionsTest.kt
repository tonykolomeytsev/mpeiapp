package kekmech.ru.feature_bars_impl

import io.github.tonykolomeytsev.mpeix.sdk.SemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterInfo
import io.github.tonykolomeytsev.mpeix.sdk.SemesterSeason
import io.github.tonykolomeytsev.mpeix.sdk.Semesters
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterLabel
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterOption
import kekmech.ru.feature_bars_impl.presentation.screen.main.toAvailableOptions

internal class SemesterOptionsTest : StringSpec({

    "Default + up to 2 previous semesters, excluding upcoming and older ones" {
        val semesters = Semesters(
            items = listOf(
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("28", "2026/2027, Осенний семестр (предстоящий)", "2026/2027", SemesterSeason.Autumn),
                info("26", "2025/2026, Осенний семестр", "2025/2026", SemesterSeason.Autumn),
                info("25", "2024/2025, Весенний семестр", "2024/2025", SemesterSeason.Spring),
                info("24", "2024/2025, Осенний семестр", "2024/2025", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("27"),
        )

        semesters.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
            SemesterOption(SemesterId("25"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
        )
    }

    "Unordered input is still sorted newest-first starting with default" {
        val semesters = Semesters(
            items = listOf(
                info("24", "2024/2025, Осенний семестр", "2024/2025", SemesterSeason.Autumn),
                info("25", "2024/2025, Весенний семестр", "2024/2025", SemesterSeason.Spring),
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("26", "2025/2026, Осенний семестр", "2025/2026", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("27"),
        )

        semesters.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
            SemesterOption(SemesterId("25"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
        )
    }

    "Accounts with fewer than 3 semesters keep all available ones" {
        val two = Semesters(
            items = listOf(
                info("25", "2024/2025, Весенний семестр", "2024/2025", SemesterSeason.Spring),
                info("24", "2024/2025, Осенний семестр", "2024/2025", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("25"),
        )
        val one = Semesters(
            items = listOf(
                info("28", "2026/2027, Осенний семестр", "2026/2027", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("28"),
        )

        two.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("25"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
            SemesterOption(SemesterId("24"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2024, 2025)),
        )
        one.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("28"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2026, 2027)),
        )
    }

    "Single calendar year expands to (year-1)/year for Spring and year/(year+1) for Autumn" {
        val semesters = Semesters(
            items = listOf(
                info("27", "Весна 2026", "2026", SemesterSeason.Spring),
                info("26", "Осень 2025", "2025", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("27"),
        )

        semesters.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
        )
    }

    "Missing season or academicYear falls back to raw title" {
        val semesters = Semesters(
            items = listOf(
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("26", "Нестандартный семестр", null, null),
                info("25", "2024/2025, без сезона", "2024/2025", null),
            ),
            defaultId = SemesterId("27"),
        )

        semesters.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.Raw("Нестандартный семестр")),
            SemesterOption(SemesterId("25"), SemesterLabel.Raw("2024/2025, без сезона")),
        )
    }

    "Upcoming item with unparsed metadata is still excluded by title marker" {
        val semesters = Semesters(
            items = listOf(
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("28", "2026/2027, Осенний (предстоящий)", null, null),
                info("26", "2025/2026, Осенний семестр", "2025/2026", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("27"),
        )

        semesters.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
        )
    }

    "Duplicate semester ids are deduplicated and empty list stays empty" {
        val duplicate = Semesters(
            items = listOf(
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("27", "2025/2026, Весенний семестр", "2025/2026", SemesterSeason.Spring),
                info("26", "2025/2026, Осенний семестр", "2025/2026", SemesterSeason.Autumn),
            ),
            defaultId = SemesterId("27"),
        )
        val empty = Semesters(items = emptyList(), defaultId = SemesterId("27"))

        duplicate.toAvailableOptions() shouldContainExactly listOf(
            SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
        )
        empty.toAvailableOptions().shouldBeEmpty()
    }
})

private fun info(
    id: String,
    title: String,
    academicYear: String?,
    season: SemesterSeason?,
) = SemesterInfo(
    id = SemesterId(id),
    title = title,
    academicYear = academicYear,
    season = season,
)
