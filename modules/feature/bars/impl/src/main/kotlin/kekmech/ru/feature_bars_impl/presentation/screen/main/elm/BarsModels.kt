package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import androidx.compose.runtime.Immutable
import io.github.tonykolomeytsev.mpeix.sdk.Attendance
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_impl.presentation.compose.olderOf
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterOption
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import kekmech.ru.feature_bars_study_api.domain.model.DisciplineId
import kekmech.ru.lib_elm.Resource
import kotlin.time.Instant

// region: STATE

@Immutable
internal data class BarsState(
    val currentProfileId: BarsProfileId? = null,
    val profile: Resource<BarsProfile> = Resource.Loading,
    val isLoginRequired: Boolean = false,
    val showingFromCacheReasons: Set<ShowingFromCacheReason> = emptySet(),
    val semesters: Resource<List<SemesterOption>> = Resource.Loading,
    val defaultSemesterId: SemesterId? = null,
    /** User's in-memory choice; null follows the site's default semester across rollovers. */
    val selectedSemesterId: SemesterId? = null,
    val disciplines: Resource<List<Discipline>> = Resource.Loading,
    /** Semester id of the currently loaded [disciplines], used to open discipline details. */
    val loadedSemesterId: SemesterId? = null,
    /** When the grades were downloaded, null until they are loaded. */
    val disciplinesUpdatedAt: Instant? = null,
    val attendance: Resource<SemesterAttendance> = Resource.Loading,
    val isLoading: Boolean = false,
) {
    /** Semester id currently highlighted in the selector (explicit choice, or default once known). */
    val activeSemesterId: SemesterId?
        get() = selectedSemesterId ?: defaultSemesterId

    /** The older of the grades and the attendance brief: everything on screen is at least this fresh. */
    val updatedAt: Instant?
        get() = olderOf(disciplinesUpdatedAt, attendance.value?.updatedAt)
}

/** The "Всего" row of the semester currently displayed on screen. */
@Immutable
internal data class SemesterAttendance(
    val total: Attendance,
    /** When the attendance page was downloaded. */
    val updatedAt: Instant? = null,
)

internal sealed interface AuthStatus {
    data class LoggedIn(val profileId: BarsProfileId) : AuthStatus
    data object LoginRequired : AuthStatus
}

// endregion: STATE

@Immutable
internal data class BarsProfile(
    val name: String,
    val group: String,
)

internal sealed interface BarsEvent {
    sealed interface Ui : BarsEvent {
        data object Init : Ui

        sealed interface Click : Ui {
            data object Settings : Click
            data object Login : Click
            data object Profile : Click
            data class Semester(val semesterId: SemesterId) : Click
            data class Discipline(val discipline: kekmech.ru.feature_bars_study_api.domain.model.Discipline) : Click
            data object Attendance : Click
            data object ReloadDisciplines : Click
        }

        sealed interface Action : Ui {
            data object PullToRefresh : Action
        }
    }

    sealed interface Internal : BarsEvent {
        data class SubscribeAuthStatusSuccess(val authStatus: AuthStatus) : Internal
        data class CheckAuthStatusFailure(val throwable: Throwable) : Internal
        data class ObserveProfileSuccess(val profileId: BarsProfileId, val profile: BarsProfile) : Internal
        data class ObserveSemestersSuccess(
            val profileId: BarsProfileId,
            val semesters: List<SemesterOption>,
            val defaultSemesterId: SemesterId,
        ) : Internal
        data class ObserveSemestersFailure(val profileId: BarsProfileId, val throwable: Throwable) : Internal
        data class CacheReasonsChanged(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
            val reasons: Set<ShowingFromCacheReason>,
        ) : Internal
        data class ObserveSemesterLoading(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
        ) : Internal
        data class ObserveSemesterSuccess(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
            val semesterId: SemesterId,
            val disciplines: List<Discipline>,
            val updatedAt: Instant?,
        ) : Internal
        data class ObserveSemesterFailure(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
            val throwable: Throwable,
        ) : Internal
        data class ObserveAttendanceLoading(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
        ) : Internal
        data class ObserveAttendanceSuccess(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
            val attendance: SemesterAttendance,
        ) : Internal
        data class ObserveAttendanceFailure(
            val profileId: BarsProfileId,
            val requestedSemesterId: SemesterId?,
            val throwable: Throwable,
        ) : Internal
        data object RefreshSuccess : Internal
    }
}

internal sealed interface BarsComposeCommand {
    data object SubscribeAuthStatus : BarsComposeCommand
    data object OpenAppSettings : BarsComposeCommand
    data object OpenAccounts : BarsComposeCommand
    data class ObserveProfile(val profileId: BarsProfileId) : BarsComposeCommand
    data class ObserveSemesters(val profileId: BarsProfileId) : BarsComposeCommand
    data class ObserveSemester(val profileId: BarsProfileId, val semesterId: SemesterId?) : BarsComposeCommand
    data class ObserveAttendance(val profileId: BarsProfileId, val semesterId: SemesterId?) : BarsComposeCommand
    data class ObserveCacheReasons(val profileId: BarsProfileId, val semesterId: SemesterId?) : BarsComposeCommand
    data class Refresh(val semesterId: SemesterId?) : BarsComposeCommand
    data class RefreshSemester(val semesterId: SemesterId?) : BarsComposeCommand
    data class OpenDetails(val disciplineId: DisciplineId, val semesterId: SemesterId) : BarsComposeCommand
    data class OpenAttendance(val semesterId: SemesterId) : BarsComposeCommand
}

internal sealed interface BarsEffect
