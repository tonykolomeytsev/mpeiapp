package kekmech.ru.feature_bars_sdk_impl.data.repository

import io.github.tonykolomeytsev.mpeix.sdk.AcademicPerformance as SdkAcademicPerformance
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.Semester as SdkSemester
import io.github.tonykolomeytsev.mpeix.sdk.Semesters as SdkSemesters
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toCachedData
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.Semesters
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.feature_bars_study_api.domain.model.SemesterCurriculum
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class SdkBarsStudyRepository(
    private val sdk: Lazy<MpeixSdk>,
) : BarsStudyRepository {

    override fun observeSemesters(
        profileId: BarsProfileId,
    ): Flow<CachedData<Semesters, BarsError>> = flow {
        emitAll(
            sdk.value.bars.study.semesters(profileId.toSdk())
                .map { resource -> resource.toCachedData(SdkSemesters::toDomain) }
        )
    }

    override fun observeAcademicPerformance(
        profileId: BarsProfileId,
    ): Flow<CachedData<AcademicPerformance, BarsError>> = flow {
        emitAll(
            sdk.value.bars.study.academicPerformance(profileId.toSdk())
                .map { resource -> resource.toCachedData(SdkAcademicPerformance::toDomain) }
        )
    }

    override fun observeSemester(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<SemesterCurriculum, BarsError>> = flow {
        emitAll(
            sdk.value.bars.study.semester(profileId.toSdk(), semesterId?.toSdk())
                .map { resource -> resource.toCachedData(SdkSemester::toDomain) }
        )
    }

    override suspend fun refresh(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> =
        sdk.value.bars.study.refresh(profileId.toSdk(), semesterId?.toSdk()).toDomain()
}
