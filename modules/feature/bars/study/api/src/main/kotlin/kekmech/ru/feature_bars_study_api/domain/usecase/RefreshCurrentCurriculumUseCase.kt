package kekmech.ru.feature_bars_study_api.domain.usecase

import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_cached_data.RefreshResult

/**
 * Refreshes study data for the active BARS profile (default semester when [semesterId] is null,
 * or the specified [semesterId]). Returns `null` when no BARS profile is active.
 */
public interface RefreshCurrentCurriculumUseCase {

    public suspend operator fun invoke(semesterId: SemesterId? = null): RefreshResult<BarsError>?
}
