package kekmech.ru.feature_bars_study_impl.launcher

import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.BarsStudyFeatureLauncher
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_study_impl.navigation.BarsDetailsScreenKey
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router

internal class BarsStudyFeatureLauncherImpl(
    private val router: Router,
) : BarsStudyFeatureLauncher {

    override fun launchDisciplineDetails(
        disciplineId: DisciplineId,
        semesterId: SemesterId,
    ) {
        router.executeCommand(
            AddScreenForward(BarsDetailsScreenKey(disciplineId.value, semesterId.value))
        )
    }
}
