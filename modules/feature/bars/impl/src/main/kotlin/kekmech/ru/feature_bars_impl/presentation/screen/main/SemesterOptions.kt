package kekmech.ru.feature_bars_impl.presentation.screen.main

import androidx.compose.runtime.Immutable
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterInfo
import io.github.tonykolomeytsev.mpeix.sdk.SemesterSeason
import io.github.tonykolomeytsev.mpeix.sdk.Semesters

private const val MAX_AVAILABLE_SEMESTERS = 3
private const val UPCOMING_MARKER = "предстоящ"
private val AcademicYearRangeRegex = Regex("""(\d{4})\s*/\s*(\d{4})""")
private val SingleYearRegex = Regex("""\b(\d{4})\b""")

/** Display label of a semester option, kept locale-independent in Elm state. */
@Immutable
internal sealed interface SemesterLabel {
    data class SeasonYear(val season: SemesterSeason, val year: Int) : SemesterLabel
    data class Raw(val text: String) : SemesterLabel
}

/** One selectable chip in the semester selector. */
@Immutable
internal data class SemesterOption(
    val id: SemesterId,
    val label: SemesterLabel,
)

private data class SemesterSortKey(
    val academicStartYear: Int,
    val seasonOrder: Int,
) : Comparable<SemesterSortKey> {
    override fun compareTo(other: SemesterSortKey): Int =
        compareValuesBy(this, other, SemesterSortKey::academicStartYear, SemesterSortKey::seasonOrder)
}

/**
 * Picks the default semester and up to 2 previous semesters, ordered newest-first (default at index 0).
 * Upcoming semesters newer than [Semesters.defaultId] are excluded.
 */
internal fun Semesters.toAvailableOptions(): List<SemesterOption> {
    val unique = items.distinctBy { it.id }
    if (unique.isEmpty()) return emptyList()

    val defaultItem = unique.firstOrNull { it.id == defaultId }
        ?: return unique.filterNot { it.isUpcomingTitle() }
            .ifEmpty { unique }
            .take(MAX_AVAILABLE_SEMESTERS)
            .map { it.toOption() }

    val defaultKey = defaultItem.sortKey()
    val previous = unique
        .filter { item -> item.id != defaultId && !item.isUpcomingRelativeTo(defaultKey) }
        .withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<SemesterInfo>> { it.value.sortKey() }
                .thenBy { it.index },
        )
        .map { it.value }

    return (listOf(defaultItem) + previous)
        .take(MAX_AVAILABLE_SEMESTERS)
        .map { it.toOption() }
}

internal fun SemesterInfo.toOption(): SemesterOption =
    SemesterOption(id = id, label = toLabel())

private fun SemesterInfo.toLabel(): SemesterLabel {
    val season = season ?: return SemesterLabel.Raw(title)
    val year = calendarYear(season) ?: return SemesterLabel.Raw(title)
    return SemesterLabel.SeasonYear(season = season, year = year)
}

/**
 * Derives the calendar year of the term from [SemesterInfo.academicYear]:
 * `"2025/2026"` gives 2025 for Autumn and 2026 for Spring.
 */
private fun SemesterInfo.calendarYear(season: SemesterSeason): Int? {
    val raw = academicYear ?: return null
    val rangeMatch = AcademicYearRangeRegex.find(raw)
    if (rangeMatch != null) {
        val groupIndex = when (season) {
            SemesterSeason.Autumn -> 1
            SemesterSeason.Spring -> 2
        }
        return rangeMatch.groupValues[groupIndex].toIntOrNull()
    }
    return SingleYearRegex.find(raw)?.groupValues?.get(1)?.toIntOrNull()
}

private fun SemesterInfo.sortKey(): SemesterSortKey? {
    val season = season ?: return null
    val raw = academicYear ?: return null
    val startYear = AcademicYearRangeRegex.find(raw)?.groupValues?.get(1)?.toIntOrNull()
        ?: SingleYearRegex.find(raw)?.groupValues?.get(1)?.toIntOrNull()
        ?: return null
    val seasonOrder = when (season) {
        SemesterSeason.Autumn -> 0
        SemesterSeason.Spring -> 1
    }
    return SemesterSortKey(academicStartYear = startYear, seasonOrder = seasonOrder)
}

private fun SemesterInfo.isUpcomingRelativeTo(defaultKey: SemesterSortKey?): Boolean {
    if (isUpcomingTitle()) return true
    val itemKey = sortKey()
    return itemKey != null && defaultKey != null && itemKey > defaultKey
}

private fun SemesterInfo.isUpcomingTitle(): Boolean =
    title.contains(UPCOMING_MARKER, ignoreCase = true)
