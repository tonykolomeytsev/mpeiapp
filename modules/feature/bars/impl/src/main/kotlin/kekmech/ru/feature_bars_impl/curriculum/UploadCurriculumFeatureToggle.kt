package kekmech.ru.feature_bars_impl.curriculum

import kekmech.ru.lib_feature_toggles.BooleanRemoteVariable
import kekmech.ru.lib_feature_toggles.RemoteVariableValueHolder

/** Off until the backend accepts the uploads; a kill switch after that. Checked by every nightly run. */
internal class UploadCurriculumFeatureToggle(valueHolder: RemoteVariableValueHolder) :
    BooleanRemoteVariable(
        name = "ft_bars_curriculum_upload",
        defaultValue = false,
        valueHolder = valueHolder,
    )
