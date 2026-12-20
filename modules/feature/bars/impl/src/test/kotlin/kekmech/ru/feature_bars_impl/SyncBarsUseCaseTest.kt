@file:OptIn(MpeixSdkImplementation::class)

package kekmech.ru.feature_bars_impl

import io.github.tonykolomeytsev.mpeix.sdk.Absence
import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.AttendanceSummary
import io.github.tonykolomeytsev.mpeix.sdk.BarsAttendanceService
import io.github.tonykolomeytsev.mpeix.sdk.BarsAuthService
import io.github.tonykolomeytsev.mpeix.sdk.BarsProfileService
import io.github.tonykolomeytsev.mpeix.sdk.BarsService
import io.github.tonykolomeytsev.mpeix.sdk.BarsStudyService
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticsService
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdkImplementation
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult as SdkRefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.Resource
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId as SdkSemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_impl.sync.SyncBarsUseCase
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterInfo
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant

internal class SyncBarsUseCaseTest : StringSpec({

    "Every signed in account is refreshed with its last subaccount, expired and signed out ones are skipped" {
        val env = Env(
            account("a", BarsAccountStatus.SignedIn, "a1", "a2"),
            account("b", BarsAccountStatus.SessionExpired, "b1"),
            account("c", BarsAccountStatus.SignedOut, "c1"),
            account("d", BarsAccountStatus.Unfinished),
        )

        env.sync().shouldBeTrue()

        env.study.refreshed shouldContainExactly listOf(domainProfile("a", "a2"))
        env.sdk.attendance.refreshed shouldContainExactly listOf(sdkProfile("a", "a2") to SdkSemesterId("27"))
    }

    "The current profile is refreshed with its own subaccount" {
        val env = Env(
            account("a", BarsAccountStatus.SignedIn, "a1", "a2"),
            current = domainProfile("a", "a1"),
        )

        env.sync().shouldBeTrue()

        env.study.refreshed shouldContainExactly listOf(domainProfile("a", "a1"))
    }

    "Refreshed by the user lately: no requests" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"), updatedAt = Now.minus(Duration.ofHours(3)))

        env.sync().shouldBeTrue()

        env.study.refreshed.shouldBeEmpty()
        env.sdk.attendance.refreshed.shouldBeEmpty()
    }

    "Refreshed 4 hours ago: refreshed again" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"), updatedAt = Now.minus(Duration.ofHours(4)))

        env.sync().shouldBeTrue()

        env.study.refreshed shouldContainExactly listOf(domainProfile("a", "a1"))
    }

    "No connection: try again later, the other accounts are still refreshed" {
        val env = Env(
            account("a", BarsAccountStatus.SignedIn, "a1"),
            account("b", BarsAccountStatus.SignedIn, "b1"),
        )
        env.study.results[domainProfile("a", "a1")] = RefreshResult.Failed(BarsError.NoConnection("TEST-0001"))

        env.sync().shouldBeFalse()

        env.study.refreshed shouldContainExactly listOf(domainProfile("a", "a1"), domainProfile("b", "b1"))
        env.sdk.attendance.refreshed shouldContainExactly listOf(sdkProfile("b", "b1") to SdkSemesterId("27"))
    }

    "Attendance timed out: try again later" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"))
        env.sdk.attendance.result = SdkRefreshResult.Failed(SdkError.Timeout(Diagnostic))

        env.sync().shouldBeFalse()
    }

    "The session expired during the refresh: no attendance request, and no retry" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"))
        env.study.results[domainProfile("a", "a1")] =
            RefreshResult.Failed(BarsError.SessionExpired("TEST-0001"))

        env.sync().shouldBeTrue()

        env.sdk.attendance.refreshed.shouldBeEmpty()
    }

    "Mandatory questionnaires block study refresh: no attendance request, and no retry" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"))
        env.study.results[domainProfile("a", "a1")] = RefreshResult.Failed(
            BarsError.MandatoryQuestionnaires(
                diagnosticId = "TEST-0001",
                url = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer",
                message = "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты.",
            )
        )

        env.sync().shouldBeTrue()

        env.sdk.attendance.refreshed.shouldBeEmpty()
    }

    "Mandatory questionnaires block attendance refresh: no retry" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"))
        env.sdk.attendance.result = SdkRefreshResult.Failed(
            SdkError.MandatoryQuestionnaires(
                diagnosticId = Diagnostic,
                url = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer",
                message = null,
            )
        )

        env.sync().shouldBeTrue()
    }

    "The refreshed grades brought a new semester: its attendance is refreshed" {
        val env = Env(account("a", BarsAccountStatus.SignedIn, "a1"))
        env.study.semesterAfterRefresh = SemesterId("28")

        env.sync().shouldBeTrue()

        env.sdk.attendance.refreshed shouldContainExactly listOf(sdkProfile("a", "a1") to SdkSemesterId("28"))
    }
}) {

    private companion object {

        val Now: Instant = Instant.parse("2026-11-20T12:00:00Z")
        val Diagnostic = DiagnosticId("TEST-0001")

        fun domainProfile(account: String, subaccount: String) =
            BarsProfileId(BarsAccountId(account), BarsSubaccountId(subaccount))

        fun sdkProfile(account: String, subaccount: String) =
            ProfileId(AccountId(account), SubaccountId(subaccount))

        fun account(id: String, status: BarsAccountStatus, vararg subaccounts: String) = BarsAccount(
            id = BarsAccountId(id),
            username = id,
            displayName = null,
            status = status,
            subaccounts = subaccounts.map {
                BarsSubaccount(BarsSubaccountId(it), title = it, group = null, educationLevel = null)
            },
            lastSignedInAt = null,
        )
    }

    private class Env(
        vararg accounts: BarsAccount,
        current: BarsProfileId? = null,
        updatedAt: Instant? = null,
    ) {
        val study = FakeBarsStudyRepository(updatedAt)
        val sdk = FakeSdk()
        private val authRepository = FakeBarsAuthRepository(accounts.toList(), current)

        suspend fun sync(): Boolean = SyncBarsUseCase(
            sdk = sdk,
            authRepository = authRepository,
            studyRepository = study,
            resolveProfileToOpen = FakeResolveProfileToOpenUseCase(authRepository),
            now = { Now },
        )()
    }
}

private fun grades(semesterId: SemesterId, updatedAt: Instant?): CachedData<AcademicPerformance, BarsError> =
    CachedData.Loaded(
        value = AcademicPerformance(
            semesters = emptyList(),
            current = SemesterCurriculum(
                SemesterInfo(semesterId, "2026/2027, Осенний семестр", null, null),
                emptyList(),
            ),
        ),
        updatedAt = updatedAt,
    )

private class FakeResolveProfileToOpenUseCase(
    private val authRepository: BarsAuthRepository,
) : ResolveProfileToOpenUseCase {
    override fun invoke(account: BarsAccount): BarsProfileId? =
        invoke(account, authRepository.getCurrentProfileId())

    override fun invoke(account: BarsAccount, currentProfileId: BarsProfileId?): BarsProfileId? {
        if (account.status != BarsAccountStatus.SignedIn) return null
        val subaccount = account.subaccounts.firstOrNull {
            currentProfileId?.accountId == account.id && it.id == currentProfileId.subaccountId
        } ?: account.subaccounts.lastOrNull() ?: return null
        return BarsProfileId(account.id, subaccount.id)
    }
}

private class FakeBarsAuthRepository(
    private val accounts: List<BarsAccount>,
    private val current: BarsProfileId?,
) : BarsAuthRepository {
    override fun observeAccounts(): Flow<List<BarsAccount>> = flowOf(accounts)
    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> =
        observeAccounts().map { list -> list.firstOrNull { it.id == id } }
    override fun observeCurrentProfileId(): Flow<BarsProfileId?> = flowOf(current)
    override fun getCurrentProfileId(): BarsProfileId? = current
    override fun selectProfile(profileId: BarsProfileId) = error("not used")
    override fun clearCurrentProfile() = error("not used")
    override fun startLogin(): BarsLoginSession = error("not used")
    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession = error("not used")
    override suspend fun removeAccount(accountId: BarsAccountId) = error("not used")
}

private class FakeBarsStudyRepository(private val updatedAt: Instant?) : BarsStudyRepository {
    val refreshed = mutableListOf<BarsProfileId>()
    val results = mutableMapOf<BarsProfileId, RefreshResult<BarsError>>()
    var semesterAfterRefresh = SemesterId("27")
    private val grades = mutableMapOf<BarsProfileId, MutableStateFlow<CachedData<AcademicPerformance, BarsError>>>()

    override fun observeSemesters(profileId: BarsProfileId): Flow<CachedData<Semesters, BarsError>> =
        error("not used")

    override fun observeAcademicPerformance(
        profileId: BarsProfileId,
    ): Flow<CachedData<AcademicPerformance, BarsError>> = gradesOf(profileId)

    override fun observeSemester(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<SemesterCurriculum, BarsError>> = error("not used")

    override suspend fun refresh(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> {
        if (semesterId != null) error("not used")
        refreshed += profileId
        val result = results[profileId] ?: RefreshResult.Updated
        if (result == RefreshResult.Updated) {
            gradesOf(profileId).value = grades(semesterAfterRefresh, Instant.MAX)
        }
        return result
    }

    private fun gradesOf(id: BarsProfileId) =
        grades.getOrPut(id) { MutableStateFlow(grades(SemesterId("27"), updatedAt)) }
}

private class FakeSdk : MpeixSdk {
    val attendance = FakeAttendance()

    override val bars: BarsService = object : BarsService {
        override val auth: BarsAuthService get() = error("not used")
        override val profile: BarsProfileService get() = error("not used")
        override val study: BarsStudyService get() = error("not used")
        override val attendance: BarsAttendanceService = this@FakeSdk.attendance
    }
    override val diagnostics: DiagnosticsService get() = error("not used")
}

private class FakeAttendance : BarsAttendanceService {
    val refreshed = mutableListOf<Pair<ProfileId, SdkSemesterId?>>()
    var result: SdkRefreshResult = SdkRefreshResult.Updated

    override suspend fun refreshSummary(id: ProfileId, semesterId: SdkSemesterId?): SdkRefreshResult {
        refreshed += id to semesterId
        return result
    }

    override fun summary(id: ProfileId, semesterId: SdkSemesterId?): Flow<Resource<AttendanceSummary>> =
        error("not used")
    override fun absences(id: ProfileId, semesterId: SdkSemesterId?): Flow<Resource<List<Absence>>> =
        error("not used")
    override suspend fun refreshAbsences(id: ProfileId, semesterId: SdkSemesterId?): SdkRefreshResult =
        error("not used")
}
