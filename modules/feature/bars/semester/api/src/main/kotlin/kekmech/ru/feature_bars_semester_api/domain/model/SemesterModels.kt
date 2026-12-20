package kekmech.ru.feature_bars_semester_api.domain.model

/**
 * Site's semester identifier (e.g. "27"). Global across BARS contexts (Study and Attendance).
 */
@JvmInline
public value class SemesterId(public val value: String)

public data class SemesterInfo(
    val id: SemesterId,
    val title: String,
    val academicYear: String?,
    val season: SemesterSeason?,
)

public enum class SemesterSeason {
    Autumn,
    Spring,
}

/**
 * Available semesters of a student's subaccount and the default semester identifier.
 */
public data class Semesters(
    val items: List<SemesterInfo>,
    val defaultId: SemesterId,
)
