package kekmech.ru.feature_bars_attendance_api.domain.usecase

import kekmech.ru.feature_bars_attendance_api.domain.model.AttendanceSummary
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.flow.Flow

/**
 * Observes the active BARS profile's attendance summary for [semesterId] (default semester when `null`).
 * Emits `null` when no BARS profile is active and switches automatically when the user changes profiles.
 */
public interface ObserveCurrentSemesterAttendanceUseCase {

    public operator fun invoke(
        semesterId: SemesterId? = null,
    ): Flow<CachedData<AttendanceSummary, BarsError>?>
}
