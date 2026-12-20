package kekmech.ru.feature_bars_attendance_impl

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.AbsenceId
import kekmech.ru.feature_bars_attendance_api.domain.model.Attendance
import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_attendance_api.domain.model.LessonKind
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.ObserveCurrentSemesterAbsencesUseCaseImpl
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.ObserveCurrentSemesterAttendanceUseCaseImpl
import kekmech.ru.feature_bars_attendance_impl.domain.usecase.RefreshCurrentSemesterAttendanceUseCaseImpl
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.LocalTime

internal class AttendanceUseCasesTest : StringSpec({

    "ObserveCurrentSemesterAttendanceUseCase emits null when logged out and summary when active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val defaultSummary = CachedData.Loaded<AttendanceSummary, BarsError>(
            value = AttendanceSummary(disciplines = emptyList(), total = Attendance(100, 2, 4)),
        )
        val explicitSummary = CachedData.Loaded<AttendanceSummary, BarsError>(
            value = AttendanceSummary(disciplines = emptyList(), total = Attendance(80, 1, 0)),
        )
        val useCase = ObserveCurrentSemesterAttendanceUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            attendanceRepository = FakeAttendanceRepository(
                summaries = mapOf(
                    (profileId to null) to defaultSummary,
                    (profileId to SemesterId("26")) to explicitSummary,
                ),
            ),
        )

        useCase().first().shouldBeNull()

        currentProfile.value = profileId
        useCase().first() shouldBe defaultSummary
        useCase(SemesterId("26")).first() shouldBe explicitSummary
    }

    "ObserveCurrentSemesterAbsencesUseCase emits null when logged out and absences when active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val absence = Absence(
            id = AbsenceId("abs-1"),
            title = "Физика",
            date = LocalDate.of(2026, 4, 10),
            rawDate = "10.04.2026",
            classesNumber = 1,
            start = LocalTime.of(9, 20),
            end = LocalTime.of(10, 55),
            kind = LessonKind.Lecture("лекция"),
            teacher = "Иванов И.И.",
            disciplineId = DisciplineId("d1"),
            disciplineName = "Физика",
            isExcused = false,
        )
        val expected = CachedData.Loaded<List<Absence>, BarsError>(value = listOf(absence))
        val useCase = ObserveCurrentSemesterAbsencesUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            attendanceRepository = FakeAttendanceRepository(
                absences = mapOf((profileId to null) to expected),
            ),
        )

        useCase().first().shouldBeNull()

        currentProfile.value = profileId
        useCase().first() shouldBe expected
    }

    "RefreshCurrentSemesterAttendanceUseCase returns null when logged out and delegates to repository when active" {
        val currentProfile = MutableStateFlow<BarsProfileId?>(null)
        val profileId = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
        val attendanceRepository = FakeAttendanceRepository()
        val useCase = RefreshCurrentSemesterAttendanceUseCaseImpl(
            authRepository = FakeAuthRepository(currentProfile),
            attendanceRepository = attendanceRepository,
        )

        useCase().shouldBeNull()

        currentProfile.value = profileId
        useCase() shouldBe RefreshResult.Updated
        useCase(SemesterId("26")) shouldBe RefreshResult.Updated
        attendanceRepository.refreshedSummaries shouldContainExactly listOf(
            profileId to null,
            profileId to SemesterId("26"),
        )
    }
})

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

private class FakeAttendanceRepository(
    private val summaries: Map<Pair<BarsProfileId, SemesterId?>, CachedData<AttendanceSummary, BarsError>> = emptyMap(),
    private val absences: Map<Pair<BarsProfileId, SemesterId?>, CachedData<List<Absence>, BarsError>> = emptyMap(),
) : BarsAttendanceRepository {

    val refreshedSummaries = mutableListOf<Pair<BarsProfileId, SemesterId?>>()

    override fun observeSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<AttendanceSummary, BarsError>> =
        flowOf(summaries[profileId to semesterId] ?: CachedData.Loading)

    override suspend fun refreshSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> {
        refreshedSummaries += profileId to semesterId
        return RefreshResult.Updated
    }

    override fun observeAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<List<Absence>, BarsError>> =
        flowOf(absences[profileId to semesterId] ?: CachedData.Loading)

    override suspend fun refreshAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> = RefreshResult.Updated
}
