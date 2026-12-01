package kekmech.ru.feature_bars_impl.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Body of `POST v1/curricula`: the skeleton of one group's semester as one student sees it in BARS.
 * Nothing personal: no student, no grades, no supervisors, no account ids.
 * Absent optional fields are omitted from the JSON, not sent as null.
 */
@Serializable
internal data class CurriculumReportDto(
    /** As BARS shows it: "С-12м-25" */
    @SerialName("group")
    val group: String,

    @SerialName("semester")
    val semester: CurriculumSemesterDto,

    /** In BARS order, never empty */
    @SerialName("disciplines")
    val disciplines: List<CurriculumDisciplineDto>,
)

@Serializable
internal data class CurriculumSemesterDto(
    /** The site's own semester id, the same for every student: "27" */
    @SerialName("siteId")
    val siteId: String,

    /** "2025/2026" */
    @SerialName("academicYear")
    val academicYear: String,

    @SerialName("season")
    val season: CurriculumSeasonDto,
)

@Serializable
internal enum class CurriculumSeasonDto {
    @SerialName("autumn")
    Autumn,

    @SerialName("spring")
    Spring,
}

@Serializable
internal data class CurriculumDisciplineDto(
    /** "Иностранный язык" */
    @SerialName("name")
    val name: String,

    /** "Чеботарева О.А.", several are joined with ", " */
    @SerialName("teacher")
    val teacher: String?,

    @SerialName("assessment")
    val assessment: CurriculumAssessmentDto,

    /** Credit units: "2ЗЕ" -> 2 */
    @SerialName("credits")
    val credits: Int?,

    /** From the "сдать до 07.06.2026" badge, "2026-06-07" */
    @SerialName("deadline")
    val deadline: String?,

    @SerialName("controlPoints")
    val controlPoints: List<CurriculumControlPointDto>,

    @SerialName("controlWeeks")
    val controlWeeks: List<CurriculumControlWeekDto>,
)

@Serializable
internal data class CurriculumAssessmentDto(
    @SerialName("type")
    val type: CurriculumAssessmentTypeDto,

    /** As BARS shows it: "зачёт (без оценки) (по совокупности)" */
    @SerialName("raw")
    val raw: String,
)

@Serializable
internal enum class CurriculumAssessmentTypeDto {
    @SerialName("exam")
    Exam,

    @SerialName("credit")
    Credit,

    @SerialName("graded_credit")
    GradedCredit,

    @SerialName("course_work")
    CourseWork,

    @SerialName("unknown")
    Unknown,
}

/** "КМ" row without its mark */
@Serializable
internal data class CurriculumControlPointDto(
    @SerialName("number")
    val number: Int?,

    /** "КМ-1. Лексико-грамматический тест 1" */
    @SerialName("name")
    val name: String,

    @SerialName("weightPercent")
    val weightPercent: Double?,

    /** Week of the semester */
    @SerialName("week")
    val week: Int?,

    /** "2026-03-06" */
    @SerialName("dueFrom")
    val dueFrom: String?,

    /** "2026-03-06" */
    @SerialName("dueTo")
    val dueTo: String?,
)

/** "Контрольная неделя" without its mark */
@Serializable
internal data class CurriculumControlWeekDto(
    @SerialName("number")
    val number: Int,

    /** Week of the semester */
    @SerialName("week")
    val week: Int?,
)
