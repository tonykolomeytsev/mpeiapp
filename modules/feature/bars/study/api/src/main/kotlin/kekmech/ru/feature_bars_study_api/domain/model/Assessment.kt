package kekmech.ru.feature_bars_study_api.domain.model

public sealed interface Assessment {
    public val raw: String

    public data class Exam(override val raw: String) : Assessment
    public data class Credit(override val raw: String) : Assessment
    public data class GradedCredit(override val raw: String) : Assessment
    public data class CourseWork(override val raw: String) : Assessment
    public data class Unknown(override val raw: String) : Assessment
}
