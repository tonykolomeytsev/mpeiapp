package kekmech.ru.feature_bars_study_api.domain.model

import kekmech.ru.feature_bars_semester_api.domain.model.SemesterInfo
import java.time.LocalDate

public data class AcademicPerformance(
    val semesters: List<SemesterInfo>,
    val current: SemesterCurriculum,
)

public data class SemesterCurriculum(
    val info: SemesterInfo,
    val disciplines: List<Discipline>,
)

public data class Discipline(
    val id: DisciplineId,
    val title: String,
    val name: String,
    val teacher: String?,
    val supervisor: String?,
    val assessment: Assessment,
    val credits: Int?,
    val deadline: LocalDate?,
    val controlPoints: List<ControlPoint>,
    val currentControlScore: Mark?,
    val controlWeeks: List<ControlWeek>,
    val attestation: Mark?,
    val finalGrade: Mark?,
    val isDebt: Boolean,
)

public data class ControlPoint(
    val number: Int?,
    val name: String,
    val weightPercent: Double?,
    val week: Int?,
    val dueFrom: LocalDate?,
    val dueTo: LocalDate?,
    val mark: Mark?,
)

public data class ControlWeek(
    val number: Int,
    val week: Int?,
    val mark: Mark?,
)

public data class Mark(
    val raw: String,
    val grade: Grade,
    val date: LocalDate?,
    val isLow: Boolean,
    val previousAttempts: List<PreviousAttempt>,
) {
    /** Numeric value for UI mark chips, null for non-numeric marks like "зачтено". */
    public val numericValue: Float?
        get() = (grade as? Grade.Numeric)?.value?.toFloat()
}

public data class PreviousAttempt(
    val raw: String,
    val grade: Grade,
    val date: LocalDate?,
)

public sealed interface Grade {
    public data class Numeric(val value: Double) : Grade
    public data object Passed : Grade
    public data object Failed : Grade
    public data object Unknown : Grade
}
