package kekmech.ru.feature_bars_study_api.domain.usecase

import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kotlinx.coroutines.flow.Flow

/**
 * Observes one discipline of [semesterId] (or the default semester when [semesterId] is null)
 * for the active BARS profile, following cache refreshes. Emits `null` when unavailable.
 */
public interface ObserveDisciplineUseCase {

    public operator fun invoke(
        disciplineId: DisciplineId,
        semesterId: SemesterId? = null,
    ): Flow<Discipline?>
}
