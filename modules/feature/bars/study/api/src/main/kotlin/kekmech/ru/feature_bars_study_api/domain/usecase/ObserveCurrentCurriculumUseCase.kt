package kekmech.ru.feature_bars_study_api.domain.usecase

import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_study_api.domain.model.AcademicPerformance
import kekmech.ru.lib_cached_data.CachedData
import kotlinx.coroutines.flow.Flow

/**
 * Cache-first subscription to the active student's BARS academic performance (semesters and default curriculum).
 * Emits `null` when no BARS profile is active and switches automatically when the user switches accounts.
 */
public interface ObserveCurrentCurriculumUseCase {

    public operator fun invoke(): Flow<CachedData<AcademicPerformance, BarsError>?>
}
