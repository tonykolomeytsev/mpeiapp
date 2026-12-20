package kekmech.ru.feature_bars_attendance_impl.presentation.screen.attendance

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_attendance_api.domain.model.Absence
import kekmech.ru.feature_bars_attendance_api.domain.model.DisciplineAttendance
import kekmech.ru.feature_bars_attendance_impl.navigation.BarsAttendanceScreenKey
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_ui.olderOf
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.updatedAtOrNull
import kekmech.ru.lib_elm.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

@Immutable
internal data class BarsAttendanceState(
    /** Site order. */
    val disciplines: Resource<List<DisciplineAttendance>> = Resource.Loading,
    /** Newest first. */
    val absences: Resource<List<Absence>> = Resource.Loading,
    /** Only a pull-to-refresh, the automatic first load shows the placeholders instead. */
    val isRefreshing: Boolean = false,
    /** The older of the two pages, null until one of them is loaded. */
    val updatedAt: Instant? = null,
)

/**
 * Attendance of the semester from the key: the summary and the absences are two pages with their own caches,
 * so each section loads and fails on its own.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class BarsAttendanceViewModel(
    key: BarsAttendanceScreenKey,
    private val authRepository: BarsAuthRepository,
    private val attendanceRepository: BarsAttendanceRepository,
) : ViewModel() {

    private val semesterId = SemesterId(key.semesterId)
    private val isRefreshing = MutableStateFlow(false)

    val state: StateFlow<BarsAttendanceState> = authRepository.observeCurrentProfileId()
        .filterNotNull()
        .flatMapLatest { id ->
            combine(
                attendanceRepository.observeSummary(id, semesterId),
                attendanceRepository.observeAbsences(id, semesterId),
                isRefreshing,
            ) { summary, absences, isRefreshing ->
                BarsAttendanceState(
                    disciplines = summary.toUiResource { it.disciplines },
                    absences = absences.toUiResource { it },
                    isRefreshing = isRefreshing,
                    updatedAt = olderOf(summary.updatedAtOrNull, absences.updatedAtOrNull),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BarsAttendanceState())

    /** Concurrent refreshes of the same page share one request in the data source. */
    fun refresh() {
        val id = authRepository.getCurrentProfileId() ?: return
        viewModelScope.launch {
            isRefreshing.value = true
            coroutineScope {
                launch { attendanceRepository.refreshSummary(id, semesterId) }
                launch { attendanceRepository.refreshAbsences(id, semesterId) }
            }
            isRefreshing.value = false
        }
    }

    fun reloadDisciplines() {
        val id = authRepository.getCurrentProfileId() ?: return
        viewModelScope.launch { attendanceRepository.refreshSummary(id, semesterId) }
    }

    fun reloadAbsences() {
        val id = authRepository.getCurrentProfileId() ?: return
        viewModelScope.launch { attendanceRepository.refreshAbsences(id, semesterId) }
    }

    private fun <T : Any, R : Any> CachedData<T, BarsError>.toUiResource(
        transform: (T) -> R,
    ): Resource<R> =
        when (this) {
            is CachedData.Loading -> Resource.Loading
            is CachedData.Loaded -> Resource.Data(transform(value))
            is CachedData.Failed -> Resource.Error(BarsException(error))
        }
}
