package kekmech.ru.feature_bars_attendance_api.domain.model

import java.time.LocalDate
import java.time.LocalTime

/**
 * Semester attendance totals: per-discipline breakdown and the overall total row.
 */
public data class AttendanceSummary(
    /** Disciplines with a lesson journal, in site order. */
    val disciplines: List<DisciplineAttendance>,
    /** Overall total row across the semester. */
    val total: Attendance,
)

/**
 * Attendance counts for one discipline in the Attendance bounded context.
 */
public data class DisciplineAttendance(
    val id: DisciplineId,
    val title: String,
    val name: String,
    /** Raw assessment label shown on the attendance page (e.g. "экзамен", "зачёт с оценкой"). */
    val assessmentTitle: String,
    val attendance: Attendance,
)

/**
 * Lesson counts of a journal.
 */
public data class Attendance(
    val lessons: Int,
    val excused: Int,
    val unexcused: Int,
) {
    /** Total missed lessons across both excused and unexcused reasons. */
    public val totalMissed: Int
        get() = excused + unexcused

    /** Remaining non-missed lessons (including upcoming lessons in the journal). */
    public val attended: Int
        get() = lessons - totalMissed
}

/**
 * Stable identifier of a single missed lesson record.
 */
@JvmInline
public value class AbsenceId(public val value: String)

/**
 * One missed lesson in a semester.
 */
public data class Absence(
    val id: AbsenceId,
    val title: String,
    /** Parsed calendar date, or `null` if the source reported an invalid calendar date. */
    val date: LocalDate?,
    /** Original date formatted as `dd.MM.yyyy`, used as a display fallback when [date] is `null`. */
    val rawDate: String,
    /** Class slot number of the day (e.g. `1` for "1 пара"). */
    val classesNumber: Int?,
    val start: LocalTime?,
    val end: LocalTime?,
    val kind: LessonKind,
    val teacher: String?,
    val disciplineId: DisciplineId,
    val disciplineName: String,
    val isExcused: Boolean,
)

/**
 * Type of missed lesson (e.g. lecture, lab, practice).
 */
public sealed interface LessonKind {
    public val raw: String

    public data class Lecture(override val raw: String) : LessonKind
    public data class Practice(override val raw: String) : LessonKind
    public data class Lab(override val raw: String) : LessonKind
    public data class Consultation(override val raw: String) : LessonKind
    public data class Unknown(override val raw: String) : LessonKind
}
