package kekmech.ru.feature_bars_impl.curriculum

import kekmech.ru.feature_bars_impl.data.model.CurriculumAssessmentDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumAssessmentTypeDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumControlPointDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumControlWeekDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumDisciplineDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumReportDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumSeasonDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumSemesterDto
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.feature_bars_study_api.domain.model.Assessment
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import java.time.LocalDate
import java.util.Locale

/**
 * The skeleton of a [semester]: what is the same for the whole [group]. Every grade, the debt flag and the
 * supervisors of practices and course projects are left out, and so is the header line, which holds them too.
 *
 * Null when the semester can't be matched with the reports of other students and other years (no academic
 * year or season), or has no disciplines.
 */
internal fun curriculumReportOf(group: String, semester: SemesterCurriculum): CurriculumReportDto? {
    val info = semester.info
    val groupName = group.trim().ifEmpty { null } ?: return null
    val academicYear = info.academicYear?.trim()?.ifEmpty { null } ?: return null
    val season = when (info.season) {
        SemesterSeason.Autumn -> CurriculumSeasonDto.Autumn
        SemesterSeason.Spring -> CurriculumSeasonDto.Spring
        null -> return null
    }
    if (semester.disciplines.isEmpty()) return null
    return CurriculumReportDto(
        group = groupName,
        semester = CurriculumSemesterDto(siteId = info.id.value, academicYear = academicYear, season = season),
        disciplines = semester.disciplines.map { it.toSkeleton() },
    )
}

private fun Discipline.toSkeleton() = CurriculumDisciplineDto(
    name = name.withoutSupervisor(),
    teacher = teacher?.withoutSupervisor()?.ifEmpty { null },
    assessment = CurriculumAssessmentDto(type = assessment.type, raw = assessment.raw),
    credits = credits,
    deadline = deadline?.iso(),
    controlPoints = controlPoints.map { point ->
        CurriculumControlPointDto(
            number = point.number,
            name = point.name,
            weightPercent = point.weightPercent,
            week = point.week,
            dueFrom = point.dueFrom?.iso(),
            dueTo = point.dueTo?.iso(),
        )
    },
    controlWeeks = controlWeeks.map { week -> CurriculumControlWeekDto(number = week.number, week = week.week) },
)

private val Assessment.type: CurriculumAssessmentTypeDto
    get() = when (this) {
        is Assessment.Exam -> CurriculumAssessmentTypeDto.Exam
        is Assessment.Credit -> CurriculumAssessmentTypeDto.Credit
        is Assessment.GradedCredit -> CurriculumAssessmentTypeDto.GradedCredit
        is Assessment.CourseWork -> CurriculumAssessmentTypeDto.CourseWork
        is Assessment.Unknown -> CurriculumAssessmentTypeDto.Unknown
    }

/**
 * Keeps "(руководитель - …)" out of the name when the header didn't split and holds the supervisor.
 */
private fun String.withoutSupervisor(): String = replace(Supervisor, "").trim()

private val Supervisor = Regex("""\s*\(\s*руководител[^)]*\)""", RegexOption.IGNORE_CASE)

/** ROOT: some locales format digits with other characters */
private fun LocalDate.iso(): String = String.format(Locale.ROOT, "%04d-%02d-%02d", year, monthValue, dayOfMonth)
