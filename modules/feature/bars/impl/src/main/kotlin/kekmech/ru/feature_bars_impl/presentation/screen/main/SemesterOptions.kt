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
    data class SeasonYear(
        val season: SemesterSeason,
        val startYear: Int,
        val endYear: Int,
    ) : SemesterLabel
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
    val (startYear, endYear) = academicYearRange(season) ?: return SemesterLabel.Raw(title)
    return SemesterLabel.SeasonYear(season = season, startYear = startYear, endYear = endYear)
}

/**
 * Resolves the academic year span `(startYear, endYear)` from [SemesterInfo.academicYear]:
 * - `"2025/2026"` -> `(2025, 2026)` for both Autumn and Spring.
 * - Single year (e.g. `"2026"`) -> `(2026, 2027)` for Autumn, `(2025, 2026)` for Spring.
 */
private fun SemesterInfo.academicYearRange(season: SemesterSeason): Pair<Int, Int>? {
    val raw = academicYear ?: return null
    val rangeMatch = AcademicYearRangeRegex.find(raw)
    if (rangeMatch != null) {
        val startYear = rangeMatch.groupValues[1].toIntOrNull()
        val endYear = rangeMatch.groupValues[2].toIntOrNull()
        if (startYear != null && endYear != null) return startYear to endYear
    }
    val singleYear = SingleYearRegex.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: return null
    return when (season) {
        SemesterSeason.Autumn -> singleYear to (singleYear + 1)
        SemesterSeason.Spring -> (singleYear - 1) to singleYear
    }
}

private fun SemesterInfo.sortKey(): SemesterSortKey? {
    val season = season ?: return null
    val (startYear, _) = academicYearRange(season) ?: return null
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
