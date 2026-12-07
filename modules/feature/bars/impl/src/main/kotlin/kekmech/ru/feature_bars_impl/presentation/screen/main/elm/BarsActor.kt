package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.recordException
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.Profile
import io.github.tonykolomeytsev.mpeix.sdk.ProfileId
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import io.github.tonykolomeytsev.mpeix.sdk.SemesterId
import kekmech.ru.feature_app_settings_api.AppSettingsFeatureLauncher
import kekmech.ru.feature_bars_impl.data.repository.BarsProfileIdRepository
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.feature_bars_impl.navigation.BarsAccountsScreenKey
import kekmech.ru.feature_bars_impl.navigation.BarsAttendanceScreenKey
import kekmech.ru.feature_bars_impl.navigation.BarsDetailsScreenKey
import kekmech.ru.feature_bars_impl.presentation.firstLastName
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
import kekmech.ru.feature_bars_impl.presentation.screen.main.admissionYearOf
import kekmech.ru.feature_bars_impl.presentation.screen.main.toAvailableOptions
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
import io.github.tonykolomeytsev.mpeix.sdk.Resource as SdkResource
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
    private val appSettingsFeatureLauncher: AppSettingsFeatureLauncher,
    private val router: Router,
    private val barsProfileIdRepository: BarsProfileIdRepository,
) : Actor<Command, Event>() {

    private val crashlytics get() = FirebaseCrashlytics.getInstance()

    override fun execute(command: Command): Flow<Event> =
        when (command) {
            is Command.SubscribeAuthStatus -> barsProfileIdRepository.currentProfileId
                .map { if (it != null) AuthStatus.LoggedIn(it) else AuthStatus.LoginRequired }
                .distinctUntilChanged()
                .mapEvents(
                    eventMapper = ::SubscribeAuthStatusSuccess,
                    errorMapper = { CheckAuthStatusFailure(it.recorded("auth.init")) },
                )

            is Command.ObserveProfile -> withProfile(command.profileId) { sdk.bars.profile.profile(it) }
                .mapNotNull { resource ->
                    resource.value?.let { ObserveProfileSuccess(command.profileId, it.toBarsProfile()) }
                        ?: resource.firstLoadFailure()?.let(::CheckAuthStatusFailure)
                }
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { CheckAuthStatusFailure(it.recorded("observeProfile")) },
                )
                .switch(ObserveProfileKey)

            is Command.ObserveSemesters -> withProfile(command.profileId) { id ->
                combine(
                    sdk.bars.study.semesters(id),
                    sdk.bars.profile.profile(id),
                ) { semesters, profile -> semesters to profile.value?.group }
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
                val id = barsProfileIdRepository.currentProfileId.value ?: return@actorFlow
                sdk.bars.study.refresh(id, command.semesterId)
            }.mapEvents()

            is Command.OpenAppSettings -> navigate { appSettingsFeatureLauncher.launch() }

            is Command.OpenAccounts -> navigate { router.executeCommand(AddScreenForward(BarsAccountsScreenKey)) }

            is Command.OpenDetails -> navigate {
                router.executeCommand(
                    AddScreenForward(BarsDetailsScreenKey(command.disciplineId.value, command.semesterId.value))
                )
            }

            is Command.OpenAttendance -> navigate {
                router.executeCommand(AddScreenForward(BarsAttendanceScreenKey(command.semesterId.value)))
            }
        }

    /** Stops collecting the SDK flow as soon as the user logs out or switches to another profile. */
    private fun <T> withProfile(profileId: ProfileId, block: (ProfileId) -> Flow<T>): Flow<T> =
        barsProfileIdRepository.currentProfileId
            .flatMapLatest { id -> if (id == profileId) block(id) else emptyFlow() }

    private fun observeSemester(profileId: ProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { sdk.bars.study.semester(it, semesterId) }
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
                    resource.refresh is RefreshState.InProgress -> ObserveSemesterLoading(profileId, semesterId)
                    else -> resource.firstLoadFailure()?.let { ObserveSemesterFailure(profileId, semesterId, it) }
                }
            }
            .mapEvents(
                eventMapper = { it },
                errorMapper = { ObserveSemesterFailure(profileId, semesterId, it.recorded("observeSemester")) },
            )
            .switch(ObserveSemesterKey)

    private fun observeAttendance(profileId: ProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { sdk.bars.attendance.summary(it, semesterId) }
            .mapNotNull { resource ->
                val summary = resource.value
                when {
                    summary != null -> ObserveAttendanceSuccess(
                        profileId = profileId,
                        requestedSemesterId = semesterId,
                        attendance = SemesterAttendance(summary.total, resource.updatedAt),
                    )
                    resource.refresh is RefreshState.InProgress -> ObserveAttendanceLoading(profileId, semesterId)
                    else -> resource.firstLoadFailure()?.let { ObserveAttendanceFailure(profileId, semesterId, it) }
                }
            }
            .mapEvents(
                eventMapper = { it },
                errorMapper = { ObserveAttendanceFailure(profileId, semesterId, it.recorded("observeAttendance")) },
            )
            .switch(ObserveAttendanceKey)

    // A starting refresh clears the previous failure in the SDK, so emissions during a refresh
    // are skipped: the banner keeps the reasons of the last finished refresh instead of blinking
    private fun observeCacheReasons(profileId: ProfileId, semesterId: SemesterId?): Flow<Event> =
        withProfile(profileId) { id ->
            combine(
                sdk.bars.profile.profile(id),
                sdk.bars.study.semester(id, semesterId),
                sdk.bars.attendance.summary(id, semesterId),
            ) { profile, semester, attendance ->
                listOf(profile, semester, attendance)
            }
        }
            .filter { resources -> resources.none { it.refresh is RefreshState.InProgress } }
            .map { resources -> resources.flatMapTo(mutableSetOf()) { it.cacheReasons() } }
            .distinctUntilChanged()
            .mapEvents(
                eventMapper = { CacheReasonsChanged(profileId, semesterId, it) },
                errorMapper = { CheckAuthStatusFailure(it.recorded("observeCacheReasons")) },
            )
            .switch(ObserveCacheReasonsKey)

    // Concurrent refreshes of the same page share one request in the SDK
    private fun refresh(semesterId: SemesterId?): Flow<Event> = actorFlow {
        val id = barsProfileIdRepository.currentProfileId.value ?: return@actorFlow
        coroutineScope {
            launch { sdk.bars.profile.refresh(id) }
            launch { sdk.bars.study.refresh(id, semesterId) }
            launch { sdk.bars.attendance.refreshSummary(id, semesterId) }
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
        val error = (refresh as? RefreshState.Failed)?.error ?: return null
        return SdkErrorException(error)
    }

    private fun Profile.toBarsProfile(): BarsProfile =
        BarsProfile(
            // "Иван Иванов" for the top bar, the full name has the patronymic too
            name = listOfNotNull(firstName, lastName).joinToString(" ")
                .ifEmpty { firstLastName(fullName) },
            group = group.orEmpty(),
        )
}

/** Why this resource shows the cached value. Nothing to tell when there is no cached value yet. */
internal fun SdkResource<*>.cacheReasons(): Set<ShowingFromCacheReason> = buildSet {
    if (value == null) return@buildSet
    if (completeness == Completeness.Partial) add(ShowingFromCacheReason.ProcessingFailed)
    val error = (refresh as? RefreshState.Failed)?.error ?: return@buildSet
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
