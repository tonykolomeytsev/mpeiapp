package kekmech.ru.feature_bars_study_api

import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId

public interface BarsStudyFeatureLauncher {

    public fun launchDisciplineDetails(
        disciplineId: DisciplineId,
        semesterId: SemesterId,
    )
}
