@file:OptIn(MpeixSdkImplementation::class)

package kekmech.ru.feature_bars_impl.curriculum

import android.content.SharedPreferences
import io.github.tonykolomeytsev.mpeix.sdk.AcademicPerformance
import io.github.tonykolomeytsev.mpeix.sdk.AccountId
import io.github.tonykolomeytsev.mpeix.sdk.Assessment
import io.github.tonykolomeytsev.mpeix.sdk.BarsAttendanceService
import io.github.tonykolomeytsev.mpeix.sdk.BarsAuthService
import io.github.tonykolomeytsev.mpeix.sdk.BarsProfileService
import io.github.tonykolomeytsev.mpeix.sdk.BarsService
import io.github.tonykolomeytsev.mpeix.sdk.BarsStudyService
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.ControlPoint
import io.github.tonykolomeytsev.mpeix.sdk.ControlWeek
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticsService
import io.github.tonykolomeytsev.mpeix.sdk.Discipline
import io.github.tonykolomeytsev.mpeix.sdk.DisciplineId
import io.github.tonykolomeytsev.mpeix.sdk.Grade
import io.github.tonykolomeytsev.mpeix.sdk.Mark
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdkImplementation
import io.github.tonykolomeytsev.mpeix.sdk.PreviousAttempt
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.RefreshResult as SdkRefreshResult
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState as SdkRefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource
import io.github.tonykolomeytsev.mpeix.sdk.Semester
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId
import io.github.tonykolomeytsev.mpeix.sdk.SemesterInfo
import io.github.tonykolomeytsev.mpeix.sdk.SemesterSeason
import io.github.tonykolomeytsev.mpeix.sdk.Semesters
import io.github.tonykolomeytsev.mpeix.sdk.SiteDate
import io.github.tonykolomeytsev.mpeix.sdk.SubaccountId
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_impl.data.model.CurriculumAssessmentTypeDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumReportDto
import kekmech.ru.feature_bars_impl.data.model.CurriculumSeasonDto
import kekmech.ru.feature_bars_impl.data.network.StudyService
import kekmech.ru.feature_bars_impl.data.repository.CurriculumUploadHistory
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

internal class UploadCurriculumUseCaseTest : StringSpec({

    "The skeleton has no grades, no debts and no supervisors" {
        val env = Env(signedIn("a", "a1"))

        env.upload().shouldBeTrue()

        val report = env.service.uploaded.single()
        val json = Json.encodeToString(CurriculumReportDto.serializer(), report)
        listOf("5 (Д", "4,00", "3 (06.03.26)", "Пересдана", "Сидоров", "руководитель", "isDebt", "Студентов").forEach {
            json shouldNotContain it
        }
        report.group shouldBe "С-12м-25"
        report.semester.siteId shouldBe "27"
        report.semester.academicYear shouldBe "2025/2026"
        report.semester.season shouldBe CurriculumSeasonDto.Spring
        with(report.disciplines.first()) {
            name shouldBe "Иностранный язык"
            teacher shouldBe "Чеботарева О.А."
            assessment.type shouldBe CurriculumAssessmentTypeDto.GradedCredit
            assessment.raw shouldBe "зачёт с оценкой"
            credits shouldBe 2
            deadline shouldBe "2026-06-07"
            controlPoints.single().name shouldBe "КМ-1. Тест"
            controlPoints.single().weightPercent shouldBe 25.0
            controlPoints.single().dueFrom shouldBe "2026-03-06"
            controlWeeks.single().week shouldBe 8
        }
        report.disciplines[1].name shouldBe "Производственная практика"
    }

    "A header that didn't split loses its supervisor too" {
        val header = "Учебная практика, Иванов И.И. (руководитель - Сидоров С.С.), зачёт, 3ЗЕ"
        val env = Env(signedIn("a", "a1"), disciplines = listOf(discipline(name = header, teacher = null)))

        env.upload().shouldBeTrue()

        env.service.uploaded.single().disciplines.single().name shouldBe "Учебная практика, Иванов И.И., зачёт, 3ЗЕ"
    }

    "Only signed in accounts are uploaded, as the profile they open with" {
        val env = Env(
            signedIn("a", "a1", "a2"),
            account("b", BarsAccountStatus.SessionExpired, "b1"),
            account("c", BarsAccountStatus.SignedOut, "c1"),
            account("d", BarsAccountStatus.Unfinished),
        )

        env.upload().shouldBeTrue()

        env.study.read shouldContainExactly listOf(profile("a", "a2"))
        env.service.uploaded shouldHaveSize 1
    }

    "A partially parsed semester isn't uploaded: the backend would take it for the whole one" {
        val env = Env(signedIn("a", "a1"), completeness = Completeness.Partial)

        env.upload().shouldBeTrue()

        env.service.uploaded.shouldBeEmpty()
    }

    "A semester without a season, or without disciplines, isn't uploaded" {
        Env(signedIn("a", "a1"), season = null).run { upload(); service.uploaded.shouldBeEmpty() }
        Env(signedIn("a", "a1"), disciplines = emptyList()).run { upload(); service.uploaded.shouldBeEmpty() }
    }

    "No group in the profile: the subaccount's one is used, and without any the semester isn't uploaded" {
        Env(signedIn("a", "a1"), profileGroup = null, subaccountGroup = "А-08-24").run {
            upload()
            service.uploaded.single().group shouldBe "А-08-24"
        }
        Env(signedIn("a", "a1"), profileGroup = null).run { upload(); service.uploaded.shouldBeEmpty() }
    }

    "An unchanged skeleton isn't uploaded again, a changed one is" {
        val env = Env(signedIn("a", "a1"))

        env.upload()
        env.upload()
        env.service.uploaded shouldHaveSize 1

        env.disciplines = env.disciplines + discipline(name = "Физика", teacher = "Петров П.П.")
        env.upload()
        env.service.uploaded shouldHaveSize 2
    }

    "New grades don't change the skeleton: nothing is uploaded" {
        val env = Env(signedIn("a", "a1"))

        env.upload()
        env.disciplines = env.disciplines.map { it.copy(finalGrade = mark("5")) }
        env.upload()

        env.service.uploaded shouldHaveSize 1
    }

    "No connection or a server error: try again later, and upload it then" {
        listOf(IOException("offline"), httpError(503), httpError(429)).forEach { error ->
            val env = Env(signedIn("a", "a1"))
            env.service.error = error

            env.upload().shouldBeFalse()

            env.service.error = null
            env.upload().shouldBeTrue()
            env.service.uploaded shouldHaveSize 1
        }
    }

    "The backend rejected the report: retrying won't help" {
        val env = Env(signedIn("a", "a1"))
        env.service.error = httpError(400)

        shouldThrow<HttpException> { env.upload() }
    }
}) {

    private companion object {

        fun profile(account: String, subaccount: String) = ProfileId(AccountId(account), SubaccountId(subaccount))

        fun signedIn(id: String, vararg subaccounts: String) = account(id, BarsAccountStatus.SignedIn, *subaccounts)

        fun account(id: String, status: BarsAccountStatus, vararg subaccounts: String) = BarsAccount(
            id = BarsAccountId(id),
            username = id,
            displayName = "Студентов Студент Студентович",
            status = status,
            subaccounts = subaccounts.map {
                BarsSubaccount(BarsSubaccountId(it), title = it, group = null, educationLevel = null)
            },
            lastSignedInAt = null,
        )

        fun httpError(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
    }
}

private class Env(
    vararg accounts: BarsAccount,
    var disciplines: List<Discipline> = listOf(language(), practice()),
    season: SemesterSeason? = SemesterSeason.Spring,
    completeness: Completeness = Completeness.Complete,
    profileGroup: String? = "С-12м-25",
    subaccountGroup: String? = null,
) {
    private val accounts = accounts.map { account ->
        account.copy(subaccounts = account.subaccounts.map { it.copy(group = subaccountGroup) })
    }
    private val info = SemesterInfo(SemesterId("27"), "2025/2026, Весенний семестр", "2025/2026", season)
    val study = FakeStudy {
        Resource(AcademicPerformance(listOf(info), Semester(info, disciplines)), null, SdkRefreshState.Idle, completeness)
    }
    val service = FakeStudyService()
    private val preferences = MemoryPreferences()
    private val sdk = FakeSdk(study)
    private val authRepository = FakeAuthRepository(this.accounts)
    private val profileRepository = FakeProfileRepository(profileGroup)

    suspend fun upload(): Boolean = UploadCurriculumUseCase(
        sdk = sdk,
        authRepository = authRepository,
        resolveProfileToOpen = FakeResolveProfileToOpenUseCase(authRepository),
        profileRepository = profileRepository,
        studyService = service,
        uploadHistory = CurriculumUploadHistory(preferences),
    )()
}

private fun language() = discipline(
    name = "Иностранный язык",
    teacher = "Чеботарева О.А.",
    assessment = Assessment.GradedCredit("зачёт с оценкой"),
    credits = 2,
    deadline = SiteDate(2026, 6, 7),
    controlPoints = listOf(
        ControlPoint(1, "КМ-1. Тест", 25.0, 3, SiteDate(2026, 3, 6), SiteDate(2026, 3, 6), mark("3 (06.03.26)")),
    ),
    controlWeeks = listOf(ControlWeek(1, 8, mark("4,00"))),
    attestation = mark("5 (Д, 19.01.26)").copy(
        previousAttempts = listOf(PreviousAttempt("Пересдана: 2 (12.01.26)", Grade.Numeric(2.0), SiteDate(2026, 1, 12))),
    ),
    finalGrade = mark("5"),
    isDebt = true,
)

private fun practice() = discipline(
    name = "Производственная практика",
    teacher = "Иванов И.И.",
    supervisor = "Сидоров С.С.",
    title = "Производственная практика, Иванов И.И. (руководитель - Сидоров С.С.), зачёт, 3ЗЕ",
)

@Suppress("LongParameterList")
private fun discipline(
    name: String,
    teacher: String?,
    supervisor: String? = null,
    title: String = name,
    assessment: Assessment = Assessment.Credit("зачёт"),
    credits: Int? = 3,
    deadline: SiteDate? = null,
    controlPoints: List<ControlPoint> = emptyList(),
    controlWeeks: List<ControlWeek> = emptyList(),
    attestation: Mark? = null,
    finalGrade: Mark? = null,
    isDebt: Boolean = false,
) = Discipline(
    id = DisciplineId(name),
    title = title,
    name = name,
    teacher = teacher,
    supervisor = supervisor,
    assessment = assessment,
    credits = credits,
    deadline = deadline,
    controlPoints = controlPoints,
    currentControlScore = mark("4,00"),
    controlWeeks = controlWeeks,
    attestation = attestation,
    finalGrade = finalGrade,
    isDebt = isDebt,
)

private fun mark(raw: String) = Mark(raw, Grade.Unknown, date = null, isLow = false, previousAttempts = emptyList())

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

private class FakeAuthRepository(private val accounts: List<BarsAccount>) : BarsAuthRepository {
    override fun observeAccounts(): Flow<List<BarsAccount>> = flowOf(accounts)
    override fun observeAccount(id: BarsAccountId): Flow<BarsAccount?> =
        observeAccounts().map { list -> list.firstOrNull { it.id == id } }
    override fun observeCurrentProfileId(): Flow<BarsProfileId?> = flowOf(null)
    override fun getCurrentProfileId(): BarsProfileId? = null
    override fun selectProfile(profileId: BarsProfileId) = error("not used")
    override fun clearCurrentProfile() = error("not used")
    override fun startLogin(): BarsLoginSession = error("not used")
    override fun resumeLogin(accountId: BarsAccountId): BarsLoginSession = error("not used")
    override suspend fun removeAccount(accountId: BarsAccountId) = error("not used")
}

private class FakeProfileRepository(private val group: String?) : BarsProfileRepository {
    override fun observeProfile(profileId: BarsProfileId): Flow<CachedData<BarsProfile, BarsError>> = flowOf(
        CachedData.Loaded(
            value = BarsProfile(profileId, "Студентов Студент Студентович", null, null, null, group, null),
        )
    )

    override suspend fun refreshProfile(profileId: BarsProfileId): RefreshResult<BarsError> =
        error("BARS must not be requested")
}

private class FakeSdk(study: FakeStudy) : MpeixSdk {
    override val bars: BarsService = object : BarsService {
        override val auth: BarsAuthService get() = error("not used")
        override val profile: BarsProfileService get() = error("not used")
        override val study: BarsStudyService = study
        override val attendance: BarsAttendanceService get() = error("not used")
    }
    override val diagnostics: DiagnosticsService get() = error("not used")
}

/** Reads only: any refresh would be a request to BARS */
private class FakeStudy(private val grades: () -> Resource<AcademicPerformance>) : BarsStudyService {
    val read = mutableListOf<ProfileId>()

    override fun semesters(id: ProfileId): Flow<Resource<Semesters>> = error("not used")

    override fun academicPerformance(id: ProfileId): Flow<Resource<AcademicPerformance>> {
        read += id
        return flowOf(grades())
    }

    override fun semester(id: ProfileId, semesterId: SemesterId?): Flow<Resource<Semester>> = error("not cached")
    override suspend fun refresh(id: ProfileId, semesterId: SemesterId?): SdkRefreshResult =
        error("BARS must not be requested")
}

private class FakeStudyService : StudyService {
    val uploaded = mutableListOf<CurriculumReportDto>()
    var error: Exception? = null

    override suspend fun uploadCurriculum(report: CurriculumReportDto) {
        error?.let { throw it }
        uploaded += report
    }
}

private class MemoryPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any?>()

    override fun getString(key: String?, defValue: String?): String? = values[key] as String? ?: defValue
    override fun getAll(): Map<String, *> = values
    override fun getStringSet(key: String?, defValues: Set<String>?): Set<String>? = error("not used")
    override fun getInt(key: String?, defValue: Int): Int = error("not used")
    override fun getLong(key: String?, defValue: Long): Long = error("not used")
    override fun getFloat(key: String?, defValue: Float): Float = error("not used")
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = error("not used")
    override fun contains(key: String?): Boolean = key in values
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = mutableMapOf<String, Any?>()

        override fun putString(key: String, value: String?): SharedPreferences.Editor {
            changes[key] = value
            return this
        }

        override fun remove(key: String): SharedPreferences.Editor {
            changes[key] = null
            return this
        }

        override fun apply() {
            values.putAll(changes)
        }

        override fun commit(): Boolean {
            values.putAll(changes)
            return true
        }

        override fun putStringSet(key: String?, values: Set<String>?) = error("not used")
        override fun putInt(key: String?, value: Int) = error("not used")
        override fun putLong(key: String?, value: Long) = error("not used")
        override fun putFloat(key: String?, value: Float) = error("not used")
        override fun putBoolean(key: String?, value: Boolean) = error("not used")
        override fun clear() = error("not used")
    }
}
