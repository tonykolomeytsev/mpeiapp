package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.recordException
import kekmech.ru.feature_app_settings_api.AppSettingsFeatureLauncher
import kekmech.ru.feature_bars_attendance_api.BarsAttendanceFeatureLauncher
import kekmech.ru.feature_bars_attendance_api.data.repository.BarsAttendanceRepository
import kekmech.ru.feature_bars_auth_api.BarsAuthFeatureLauncher
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.presentation.screen.main.admissionYearOf
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.CacheReasonsChanged
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.CheckAuthStatusFailure
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveAttendanceFailure
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveAttendanceLoading
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveAttendanceSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveProfileSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveSemesterFailure
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveSemesterLoading
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveSemesterSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveSemestersFailure
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveSemestersSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.SubscribeAuthStatusSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.toAvailableOptions
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_study_api.BarsStudyFeatureLauncher
import kekmech.ru.feature_bars_study_api.data.repository.BarsStudyRepository
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshState
import kekmech.ru.lib_cached_data.valueOrNull
import kekmech.ru.lib_elm.actorFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import money.vivid.elmslie.core.store.Actor
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfile as DomainBarsProfile
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsComposeCommand as Command
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent as Event

private const val ObserveProfileKey = "ObserveProfile"
private const val ObserveSemestersKey = "ObserveSemesters"
private const val ObserveSemesterKey = "ObserveSemester"
private const val ObserveAttendanceKey = "ObserveAttendance"
private const val ObserveCacheReasonsKey = "ObserveCacheReasons"

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList")
internal class BarsActor(
    private val authRepository: BarsAuthRepository,
    private val profileRepository: BarsProfileRepository,
    private val studyRepository: BarsStudyRepository,
    private val attendanceRepository: BarsAttendanceRepository,
    private val authFeatureLauncher: BarsAuthFeatureLauncher,
    private val studyFeatureLauncher: BarsStudyFeatureLauncher,
    private val attendanceFeatureLauncher: BarsAttendanceFeatureLauncher,
    private val appSettingsFeatureLauncher: AppSettingsFeatureLauncher,
) : Actor<Command, Event>() {

    private val crashlytics get() = FirebaseCrashlytics.getInstance()

    override fun execute(command: Command): Flow<Event> =
        when (command) {
            is Command.SubscribeAuthStatus -> authRepository.observeCurrentProfileId()
                .map { if (it != null) AuthStatus.LoggedIn(it) else AuthStatus.LoginRequired }
                .distinctUntilChanged()
                .mapEvents(
                    eventMapper = ::SubscribeAuthStatusSuccess,
                    errorMapper = { CheckAuthStatusFailure(it.recorded("auth.init")) },
                )

            is Command.ObserveProfile -> withProfile(command.profileId) { profileRepository.observeProfile(it) }
                .mapNotNull { data ->
                    when (data) {
                        is CachedData.Loading -> null
                        is CachedData.Loaded -> ObserveProfileSuccess(command.profileId, data.value.toUiProfile())
                        is CachedData.Failed -> CheckAuthStatusFailure(BarsException(data.error))
                    }
                }
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { CheckAuthStatusFailure(it.recorded("observeProfile")) },
                )
                .switch(ObserveProfileKey)

            is Command.ObserveSemesters -> withProfile(command.profileId) { id ->
                combine(
                    studyRepository.observeSemesters(id),
                    profileRepository.observeProfile(id),
                ) { semesters, profile -> semesters to profile.valueOrNull?.group }
            }
                .mapNotNull { (data, group) ->
                    when (data) {
                        is CachedData.Loading -> null
                        is CachedData.Loaded -> ObserveSemestersSuccess(
                            profileId = command.profileId,
                            semesters = data.value.toAvailableOptions(admissionYear = admissionYearOf(group)),
                            defaultSemesterId = data.value.defaultId,
                        )
                        is CachedData.Failed -> ObserveSemestersFailure(command.profileId, BarsException(data.error))
                    }
                }
                .distinctUntilChanged()
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { ObserveSemestersFailure(command.profileId, it.recorded("observeSemesters")) },
                )
                .switch(ObserveSemestersKey)

            is Command.ObserveSemester -> observeSemester(command.profileId, command.semesterId)

            is Command.ObserveAttendance -> observeAttendance(command.profileId, command.semesterId)

            is Command.ObserveCacheReasons -> observeCacheReasons(command.profileId, command.semesterId)

            is Command.Refresh -> refresh(command.semesterId)

            is Command.RefreshSemester -> actorFlow {
                val id = authRepository.getCurrentProfileId() ?: return@actorFlow
                studyRepository.refresh(id, command.semesterId)
            }.mapEvents()

            is Command.OpenAppSettings -> navigate { appSettingsFeatureLauncher.launch() }

            is Command.OpenAccounts -> navigate { authFeatureLauncher.launchAccounts() }

            is Command.OpenDetails -> navigate {
                studyFeatureLauncher.launchDisciplineDetails(command.disciplineId, command.semesterId)
            }

            is Command.OpenAttendance -> navigate {
                attendanceFeatureLauncher.launchAttendance(command.semesterId)
            }
        }

    /** Stops collecting flows as soon as the user logs out or switches to another profile. */
    private fun <T> withProfile(profileId: BarsProfileId, block: (BarsProfileId) -> Flow<T>): Flow<T> =
        authRepository.observeCurrentProfileId()
            .flatMapLatest { id -> if (id == profileId) block(id) else emptyFlow() }

    private fun observeSemester(profileId: BarsProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { studyRepository.observeSemester(it, semesterId) }
            .map { data ->
                when (data) {
                    is CachedData.Loading -> ObserveSemesterLoading(profileId, semesterId)
                    is CachedData.Loaded -> ObserveSemesterSuccess(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        semesterId = data.value.info.id,
                        disciplines = data.value.disciplines,
                        updatedAt = data.updatedAt,
                    )
                    is CachedData.Failed -> ObserveSemesterFailure(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        throwable = BarsException(data.error),
                    )
                }
            }
            .mapEvents(
                eventMapper = { it },
                errorMapper = { ObserveSemesterFailure(profileId, semesterId, it.recorded("observeSemester")) },
            )
            .switch(ObserveSemesterKey)

    private fun observeAttendance(profileId: BarsProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { attendanceRepository.observeSummary(it, semesterId) }
            .map { data ->
                when (data) {
                    is CachedData.Loading -> ObserveAttendanceLoading(profileId, semesterId)
                    is CachedData.Loaded -> ObserveAttendanceSuccess(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        attendance = SemesterAttendance(data.value.total, data.updatedAt),
                    )
                    is CachedData.Failed -> ObserveAttendanceFailure(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        throwable = BarsException(data.error),
                    )
                }
            }
            .mapEvents(
                eventMapper = { it },
                errorMapper = { ObserveAttendanceFailure(profileId, semesterId, it.recorded("observeAttendance")) },
            )
            .switch(ObserveAttendanceKey)

    // A starting refresh clears the previous failure, so emissions during a refresh
    // are skipped: the banner keeps the reasons of the last finished refresh instead of blinking
    private fun observeCacheReasons(profileId: BarsProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { id ->
            combine(
                profileRepository.observeProfile(id),
                studyRepository.observeSemester(id, semesterId),
                attendanceRepository.observeSummary(id, semesterId),
            ) { profile, semester, attendance ->
                listOf(profile, semester, attendance)
            }
        }
            .filter { resources -> resources.none { it is CachedData.Loaded && it.isRefreshing } }
            .map { resources -> resources.flatMapTo(mutableSetOf()) { it.cacheReasons() } }
            .distinctUntilChanged()
            .mapEvents(
                eventMapper = { CacheReasonsChanged(profileId, semesterId, it) },
                errorMapper = { CheckAuthStatusFailure(it.recorded("observeCacheReasons")) },
            )
            .switch(ObserveCacheReasonsKey)

    // Concurrent refreshes of the same page share one request in the data source
    private fun refresh(semesterId: SemesterId?): Flow<Event> = actorFlow {
        val id = authRepository.getCurrentProfileId() ?: return@actorFlow
        coroutineScope {
            launch { profileRepository.refreshProfile(id) }
            launch { studyRepository.refresh(id, semesterId) }
            launch { attendanceRepository.refreshSummary(id, semesterId) }
        }
    }.mapEvents(
        eventMapper = { Internal.RefreshSuccess },
    )

    private fun navigate(action: () -> Unit): Flow<Event> = actorFlow {
        withContext(Dispatchers.Main) { action() }
    }.mapEvents()

    private fun Throwable.recorded(stage: String): Throwable {
        crashlytics.recordException(this) {
            key("screen", "main")
            key("stage", stage)
        }
        return this
    }

    private fun DomainBarsProfile.toUiProfile(): BarsProfile =
        BarsProfile(
            name = shortName,
            group = group.orEmpty(),
        )
}

/** Why this cached snapshot shows stale data. Empty when no cached value exists yet. */
internal fun CachedData<*, BarsError>.cacheReasons(): Set<ShowingFromCacheReason> {
    if (this !is CachedData.Loaded) return emptySet()
    return buildSet {
        if (isPartial) add(ShowingFromCacheReason.ProcessingFailed)
        val error = (refresh as? RefreshState.Failed)?.error ?: return@buildSet
        add(
            when (error) {
                is BarsError.NoConnection,
                is BarsError.Timeout,
                is BarsError.ServiceUnavailable -> ShowingFromCacheReason.NetworkError

                is BarsError.SessionExpired,
                is BarsError.SignedOut -> ShowingFromCacheReason.SessionExpired

                is BarsError.MandatoryQuestionnaires -> ShowingFromCacheReason.MandatoryQuestionnaires(
                    error.url
                )

                is BarsError.FormatChanged,
                is BarsError.Unexpected -> ShowingFromCacheReason.ProcessingFailed
            }
        )
    }
}
