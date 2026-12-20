package kekmech.ru.feature_bars_study_impl.presentation.screen.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.feature_bars_study_api.domain.usecase.ObserveDisciplineUseCase
import kekmech.ru.feature_bars_study_impl.navigation.BarsDetailsScreenKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Reads the discipline from the study cache, so the key stays small and the sheet follows refreshes. */
internal class BarsDetailsViewModel(
    key: BarsDetailsScreenKey,
    observeDiscipline: ObserveDisciplineUseCase,
) : ViewModel() {

    /** Null until the first emission from the study cache. */
    val discipline: StateFlow<Discipline?> = observeDiscipline(
        disciplineId = DisciplineId(key.disciplineId),
        semesterId = SemesterId(key.semesterId),
    ).stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
