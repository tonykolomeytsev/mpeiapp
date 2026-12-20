package kekmech.ru.feature_bars_attendance_api.domain.usecase

import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.RefreshResult

/**
 * Refreshes attendance summary for the active BARS profile and [semesterId] (default semester when `null`).
 * Returns `null` when no BARS profile is active.
 */
public interface RefreshCurrentSemesterAttendanceUseCase {

    public suspend operator fun invoke(
        semesterId: SemesterId? = null,
    ): RefreshResult<BarsError>?
}
