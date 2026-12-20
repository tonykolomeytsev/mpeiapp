package kekmech.ru.feature_bars_attendance_api.data.repository

import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshResult
import kotlinx.coroutines.flow.Flow

public interface BarsAttendanceRepository {

    /**
     * Cache-first subscription to per-discipline and total attendance for [profileId].
     * Pass `null` for [semesterId] to follow the site's default semester, or an explicit [SemesterId].
     */
    public fun observeSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): Flow<CachedData<AttendanceSummary, BarsError>>

    /**
     * Explicitly refreshes the attendance summary page for [profileId] and [semesterId]
     * (default semester when `null`).
     */
    public suspend fun refreshSummary(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): RefreshResult<BarsError>

    /**
     * Cache-first subscription to missed lessons for [profileId] and [semesterId] (newest first).
     */
    public fun observeAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): Flow<CachedData<List<Absence>, BarsError>>

    /**
     * Explicitly refreshes the missed lessons page for [profileId] and [semesterId]
     * (default semester when `null`).
     */
    public suspend fun refreshAbsences(
        profileId: BarsProfileId,
        semesterId: SemesterId? = null,
    ): RefreshResult<BarsError>
}
