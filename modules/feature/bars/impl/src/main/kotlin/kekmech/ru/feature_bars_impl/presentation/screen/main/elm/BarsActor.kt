package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.recordException
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState as SdkRefreshState
import io.github.tonykolomeytsev.mpeix.sdk.Resource as SdkResource
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId
import kekmech.ru.feature_app_settings_api.AppSettingsFeatureLauncher
import kekmech.ru.feature_bars_auth_api.BarsAuthFeatureLauncher
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.data.repository.BarsProfileRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.feature_bars_impl.data.sdk.toSdkProfileId
import kekmech.ru.feature_bars_impl.navigation.BarsAttendanceScreenKey
import kekmech.ru.feature_bars_impl.navigation.BarsDetailsScreenKey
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
import kekmech.ru.lib_cached_data.CachedData
import kekmech.ru.lib_cached_data.RefreshState
import kekmech.ru.lib_cached_data.valueOrNull
import kekmech.ru.lib_elm.actorFlow
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router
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
internal class BarsActor(
    private val sdk: MpeixSdk,
    private val authRepository: BarsAuthRepository,
    private val profileRepository: BarsProfileRepository,
    private val authFeatureLauncher: BarsAuthFeatureLauncher,
    private val appSettingsFeatureLauncher: AppSettingsFeatureLauncher,
    private val router: Router,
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
                    sdk.bars.study.semesters(id.toSdkProfileId()),
                    profileRepository.observeProfile(id),
                ) { semesters, profile -> semesters to profile.valueOrNull?.group }
            }
                .mapNotNull { (resource, group) ->
                    val semesters = resource.value
                    when {
                        semesters != null -> ObserveSemestersSuccess(
                            profileId = command.profileId,
                            semesters = semesters.toAvailableOptions(admissionYear = admissionYearOf(group)),
                            defaultSemesterId = semesters.defaultId,
                        )
                        else -> resource.firstLoadFailure()?.let { ObserveSemestersFailure(command.profileId, it) }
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
                sdk.bars.study.refresh(id.toSdkProfileId(), command.semesterId)
            }.mapEvents()

            is Command.OpenAppSettings -> navigate { appSettingsFeatureLauncher.launch() }

            is Command.OpenAccounts -> navigate { authFeatureLauncher.launchAccounts() }

            is Command.OpenDetails -> navigate {
                router.executeCommand(
                    AddScreenForward(BarsDetailsScreenKey(command.disciplineId.value, command.semesterId.value))
                )
            }

            is Command.OpenAttendance -> navigate {
                router.executeCommand(AddScreenForward(BarsAttendanceScreenKey(command.semesterId.value)))
            }
        }

    /** Stops collecting flows as soon as the user logs out or switches to another profile. */
    private fun <T> withProfile(profileId: BarsProfileId, block: (BarsProfileId) -> Flow<T>): Flow<T> =
        authRepository.observeCurrentProfileId()
            .flatMapLatest { id -> if (id == profileId) block(id) else emptyFlow() }

    private fun observeSemester(profileId: BarsProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { sdk.bars.study.semester(it.toSdkProfileId(), semesterId) }
            .mapNotNull { resource ->
                val semester = resource.value
                when {
                    semester != null -> ObserveSemesterSuccess(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        semesterId = semester.info.id,
                        disciplines = semester.disciplines,
                        updatedAt = resource.updatedAt,
                    )
                    resource.refresh is SdkRefreshState.InProgress -> ObserveSemesterLoading(profileId, semesterId)
                    else -> resource.firstLoadFailure()?.let { ObserveSemesterFailure(profileId, semesterId, it) }
                }
            }
            .mapEvents(
                eventMapper = { it },
                errorMapper = { ObserveSemesterFailure(profileId, semesterId, it.recorded("observeSemester")) },
            )
            .switch(ObserveSemesterKey)

    private fun observeAttendance(profileId: BarsProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { sdk.bars.attendance.summary(it.toSdkProfileId(), semesterId) }
            .mapNotNull { resource ->
                val summary = resource.value
                when {
                    summary != null -> ObserveAttendanceSuccess(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        attendance = SemesterAttendance(summary.total, resource.updatedAt),
                    )
                    resource.refresh is SdkRefreshState.InProgress -> ObserveAttendanceLoading(profileId, semesterId)
                    else -> resource.firstLoadFailure()?.let { ObserveAttendanceFailure(profileId, semesterId, it) }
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
            val sdkId = id.toSdkProfileId()
            combine(
                profileRepository.observeProfile(id),
                sdk.bars.study.semester(sdkId, semesterId),
                sdk.bars.attendance.summary(sdkId, semesterId),
            ) { profile, semester, attendance ->
                Triple(profile, semester, attendance)
            }
        }
            .filter { (profile, semester, attendance) ->
                !(profile is CachedData.Loaded && profile.isRefreshing) &&
                    semester.refresh !is SdkRefreshState.InProgress &&
                    attendance.refresh !is SdkRefreshState.InProgress
            }
            .map { (profile, semester, attendance) ->
                buildSet {
                    addAll(profile.cacheReasons())
                    addAll(semester.cacheReasons())
                    addAll(attendance.cacheReasons())
                }
            }
            .distinctUntilChanged()
            .mapEvents(
                eventMapper = { CacheReasonsChanged(profileId, semesterId, it) },
                errorMapper = { CheckAuthStatusFailure(it.recorded("observeCacheReasons")) },
            )
            .switch(ObserveCacheReasonsKey)

    // Concurrent refreshes of the same page share one request in the SDK
    private fun refresh(semesterId: SemesterId?): Flow<Event> = actorFlow {
        val id = authRepository.getCurrentProfileId() ?: return@actorFlow
        val sdkId = id.toSdkProfileId()
        coroutineScope {
            launch { profileRepository.refreshProfile(id) }
            launch { sdk.bars.study.refresh(sdkId, semesterId) }
            launch { sdk.bars.attendance.refreshSummary(sdkId, semesterId) }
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

    /**
     * Nothing cached and the automatic first load failed: without this the screen would wait for a value forever.
     * With a cached value a failed refresh is only a banner, see [cacheReasons].
     */
    private fun SdkResource<*>.firstLoadFailure(): Throwable? {
        if (value != null) return null
        val error = (refresh as? SdkRefreshState.Failed)?.error ?: return null
        return SdkErrorException(error)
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

/** Temporary bridge until Steps 3-4 migrate Study and Attendance onto [CachedData]. */
internal fun SdkResource<*>.cacheReasons(): Set<ShowingFromCacheReason> = buildSet {
    if (value == null) return@buildSet
    if (completeness == Completeness.Partial) add(ShowingFromCacheReason.ProcessingFailed)
    val error = (refresh as? SdkRefreshState.Failed)?.error ?: return@buildSet
    add(
        when (error) {
            is SdkError.NoConnection,
            is SdkError.Timeout,
            is SdkError.SiteUnavailable -> ShowingFromCacheReason.NetworkError

            is SdkError.SessionExpired,
            is SdkError.SignedOut -> ShowingFromCacheReason.SessionExpired

            is SdkError.MandatoryQuestionnaires -> ShowingFromCacheReason.MandatoryQuestionnaires(
                error.url
            )

            else -> ShowingFromCacheReason.ProcessingFailed
        }
    )
}
