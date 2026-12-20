package kekmech.ru.feature_bars_sdk_impl.data.repository

import io.github.tonykolomeytsev.mpeix.sdk.Absence as SdkAbsence
import io.github.tonykolomeytsev.mpeix.sdk.AttendanceSummary as SdkAttendanceSummary
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toCachedData
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toDomain
import kekmech.ru.feature_bars_sdk_impl.data.mapper.toSdk
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class SdkBarsAttendanceRepository(
    private val sdk: Lazy<MpeixSdk>,
) : BarsAttendanceRepository {

    override fun observeSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<AttendanceSummary, BarsError>> = flow {
        emitAll(
            sdk.value.bars.attendance.summary(profileId.toSdk(), semesterId?.toSdk())
                .map { resource -> resource.toCachedData(SdkAttendanceSummary::toDomain) }
        )
    }

    override suspend fun refreshSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> =
        sdk.value.bars.attendance.refreshSummary(profileId.toSdk(), semesterId?.toSdk()).toDomain()

    override fun observeAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): Flow<CachedData<List<Absence>, BarsError>> = flow {
        emitAll(
            sdk.value.bars.attendance.absences(profileId.toSdk(), semesterId?.toSdk())
                .map { resource -> resource.toCachedData { list -> list.map(SdkAbsence::toDomain) } }
        )
    }

    override suspend fun refreshAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId?,
    ): RefreshResult<BarsError> =
        sdk.value.bars.attendance.refreshAbsences(profileId.toSdk(), semesterId?.toSdk()).toDomain()
}
