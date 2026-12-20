package kekmech.ru.feature_bars_study_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterInfo
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.model.Assessment
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import kekmech.ru.feature_bars_study_impl.domain.usecase.ObserveCurrentCurriculumUseCaseImpl
import kekmech.ru.feature_bars_study_impl.domain.usecase.ObserveDisciplineUseCaseImpl
import kekmech.ru.feature_bars_study_impl.domain.usecase.RefreshCurrentCurriculumUseCaseImpl
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

internal class StudyUseCasesTest : StringSpec({

    "ObserveCurrentCurriculumUseCase emits null when logged out and curriculum when active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val curriculum = samplePerformance(SemesterId("27"), listOf(sampleDiscipline("d1", "Физика")))
        val expected = CachedData.Loaded<AcademicPerformance, BarsError>(value = curriculum)
        val useCase = ObserveCurrentCurriculumUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            studyRepository = FakeStudyRepository(performances = mapOf(profileId to expected)),
        )

        useCase().first().shouldBeNull()

        currentProfile.value = profileId
        useCase().first() shouldBe expected
    }

    "ObserveDisciplineUseCase finds the matching discipline in the requested semester and returns null when logged out" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val semesterId = SemesterId("26")
        val physics = sampleDiscipline("d1", "Физика")
        val math = sampleDiscipline("d2", "Математика")
        val semesterData = CachedData.Loaded<SemesterCurriculum, BarsError>(
            value = SemesterCurriculum(sampleSemesterInfo(semesterId), listOf(physics, math)),
        )
        val useCase = ObserveDisciplineUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            studyRepository = FakeStudyRepository(
                semesters = mapOf((profileId to semesterId) to semesterData),
            ),
        )

        useCase(DisciplineId("d2"), semesterId).first().shouldBeNull()

        currentProfile.value = profileId
        useCase(DisciplineId("d2"), semesterId).first() shouldBe math
        useCase(DisciplineId("missing"), semesterId).first().shouldBeNull()
    }

    "RefreshCurrentCurriculumUseCase returns null when logged out and delegates to study repository when active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val studyRepository = FakeStudyRepository()
        val useCase = RefreshCurrentCurriculumUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            studyRepository = studyRepository,
        )

        useCase().shouldBeNull()

        currentProfile.value = profileId
        useCase() shouldBe RefreshResult.Updated
        useCase(SemesterId("26")) shouldBe RefreshResult.Updated
        studyRepository.refreshed shouldContainExactly listOf(
            profileId to null,
            profileId to SemesterId("26"),
        )
    }
})

private fun sampleSemesterInfo(id: SemesterId) = SemesterInfo(
    id = id,
    title = "2025/2026, Весенний семестр",
    academicYear = "2025/2026",
    season = SemesterSeason.Spring,
)

private fun samplePerformance(semesterId: SemesterId, disciplines: List<Discipline>): AcademicPerformance {
    val info = sampleSemesterInfo(semesterId)
    return AcademicPerformance(
        semesters = listOf(info),
        current = SemesterCurriculum(info, disciplines),
    )
}

private fun sampleDiscipline(id: String, name: String) = Discipline(
    id = DisciplineId(id),
    title = name,
    name = name,
    teacher = "Иванов И.И.",
    supervisor = null,
    assessment = Assessment.Exam("экзамен"),
    credits = 3,
    deadline = null,
    controlPoints = emptyList(),
    currentControlScore = null,
    controlWeeks = emptyList(),
    attestation = null,
    finalGrade = null,
    isDebt = false,
)

private class FakeAuthRepository(
    private val currentProfile: MutableStateFlow<BarsProfileId?>,
) : BarsAuthRepository {
    override fun observeAccounts(): Flow<List<BarsAccount>> = emptyFlow()
    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> = emptyFlow()
    override fun observeCurrentProfileId(): Flow<BarsProfileId?> = currentProfile
    override fun getCurrentProfileId(): BarsProfileId? = currentProfile.value
    override fun selectProfile(profileId: BarsProfileId) { currentProfile.value = profileId }
    override fun clearCurrentProfile() { currentProfile.value = null }
    override fun startLogin(): BarsLoginSession = error("not used")
    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession = error("not used")
    override suspend fun removeAccount(accountId: BarsAccountId) = Unit
}

private class FakeStudyRepository(
    private val performances: Map<BarsProfileId, CachedData<AcademicPerformance, BarsError>> = emptyMap(),
    private val semesters: Map<Pair<BarsProfileId, SemesterId?>, CachedData<SemesterCurriculum, BarsError>> = emptyMap(),
) : BarsStudyRepository {

    val refreshed = mutableListOf<Pair<BarsProfileId, SemesterId?>>()

    override fun observeSemesters(profileId: BarsProfileId): Flow<CachedData<Semesters, BarsError>> =
        flowOf(CachedData.Loading)

    override fun observeAcademicPerformance(
        profileId: BarsProfileId,
    ): Flow<CachedData<AcademicPerformance, BarsError>> =
        flowOf(performances[profileId] ?: CachedData.Loading)

    override fun observeSemester(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<SemesterCurriculum, BarsError>> =
        flowOf(semesters[profileId to semesterId] ?: CachedData.Loading)

    override suspend fun refresh(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> {
        refreshed += profileId to semesterId
        return RefreshResult.Updated
    }
}
