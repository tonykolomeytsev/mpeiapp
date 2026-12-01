package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.recordException
import io.github.tonykolomeytsev.mpeix.sdk.Completeness
import io.github.tonykolomeytsev.mpeix.sdk.MpeixSdk
import io.github.tonykolomeytsev.mpeix.sdk.Profile
import io.github.tonykolomeytsev.mpeix.sdk.RefreshState
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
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
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveAttendanceSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveMarksFailure
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveMarksSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.ObserveProfileSuccess
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal.SubscribeAuthStatusSuccess
import kekmech.ru.lib_elm.actorFlow
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import money.vivid.elmslie.core.store.Actor
import io.github.tonykolomeytsev.mpeix.sdk.Resource as SdkResource
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsComposeCommand as Command
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent as Event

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
                .map { if (it != null) AuthStatus.LoggedIn else AuthStatus.LoginRequired }
                .mapEvents(
                    eventMapper = ::SubscribeAuthStatusSuccess,
                    errorMapper = { CheckAuthStatusFailure(it.recorded("auth.init")) },
                )

            is Command.ObserveProfile -> barsProfileIdRepository.currentProfileId
                .filterNotNull()
                .flatMapLatest { sdk.bars.profile.profile(it) }
                .mapNotNull { resource ->
                    resource.value?.let { ObserveProfileSuccess(it.toBarsProfile()) }
                        ?: resource.firstLoadFailure()?.let(::CheckAuthStatusFailure)
                }
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { CheckAuthStatusFailure(it.recorded("observeProfile")) },
                )

            is Command.ObserveMarks -> barsProfileIdRepository.currentProfileId
                .filterNotNull()
                .flatMapLatest { sdk.bars.study.academicPerformance(it) }
                .mapNotNull { resource ->
                    val performance = resource.value
                        ?: return@mapNotNull resource.firstLoadFailure()?.let(::ObserveMarksFailure)
                    ObserveMarksSuccess(
                        disciplines = performance.current.disciplines,
                        semesterName = performance.current.info.title,
                        updatedAt = resource.updatedAt,
                    )
                }
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { ObserveMarksFailure(it.recorded("observeMarks")) },
                )

            // Attendance of the semester whose grades are on screen: a new semester in the grades switches it too
            is Command.ObserveAttendance -> barsProfileIdRepository.currentProfileId
                .filterNotNull()
                .flatMapLatest { id ->
                    sdk.bars.study.academicPerformance(id)
                        .mapNotNull { it.value?.current?.info?.id }
                        .distinctUntilChanged()
                        .flatMapLatest { semesterId ->
                            sdk.bars.attendance.summary(id, semesterId).map { semesterId to it }
                        }
                }
                .mapNotNull { (semesterId, resource) ->
                    resource.value
                        ?.let { ObserveAttendanceSuccess(SemesterAttendance(semesterId, it.total, resource.updatedAt)) }
                        ?: resource.firstLoadFailure()?.let { ObserveAttendanceFailure(it, semesterId) }
                }
                .mapEvents(
                    eventMapper = { it },
                    errorMapper = { ObserveAttendanceFailure(it.recorded("observeAttendance")) },
                )

            // A starting refresh clears the previous failure in the SDK, so emissions during a refresh
            // are skipped: the banner keeps the reasons of the last finished refresh instead of blinking
            is Command.ObserveCacheReasons -> barsProfileIdRepository.currentProfileId
                .filterNotNull()
                .flatMapLatest { id ->
                    combine(
                        sdk.bars.profile.profile(id),
                        sdk.bars.study.academicPerformance(id),
                    ) { profile, marks ->
                        listOf(profile, marks)
                    }
                }
                .filter { resources -> resources.none { it.refresh is RefreshState.InProgress } }
                .map { resources -> resources.flatMapTo(mutableSetOf()) { it.cacheReasons() } }
                .distinctUntilChanged()
                .mapEvents(
                    eventMapper = ::CacheReasonsChanged,
                    errorMapper = { CheckAuthStatusFailure(it.recorded("observeCacheReasons")) },
                )

            // Concurrent refreshes of the same profile share one request in the SDK
            is Command.Refresh -> actorFlow {
                val id = barsProfileIdRepository.currentProfileId.value ?: return@actorFlow
                coroutineScope {
                    launch { sdk.bars.profile.refresh(id) }
                    launch { sdk.bars.study.refresh(id) }
                    // The first emission is the cache, so this doesn't wait for the grades refresh.
                    // If the refresh brings a new semester, its attendance loads by itself as it has no cache
                    launch {
                        val semesterId =
                            sdk.bars.study.academicPerformance(id).first().value?.current?.info?.id
                        if (semesterId != null) sdk.bars.attendance.refreshSummary(id, semesterId)
                    }
                }
            }.mapEvents(
                eventMapper = { Internal.RefreshSuccess },
            )

            is Command.OpenAppSettings -> actorFlow {
                withContext(Dispatchers.Main) {
                    appSettingsFeatureLauncher.launch()
                }
            }.mapEvents()

            is Command.OpenAccounts -> actorFlow {
                withContext(Dispatchers.Main) {
                    router.executeCommand(AddScreenForward(BarsAccountsScreenKey))
                }
            }.mapEvents()

            is Command.OpenDetails -> actorFlow {
                withContext(Dispatchers.Main) {
                    router.executeCommand(AddScreenForward(BarsDetailsScreenKey(command.disciplineId.value)))
                }
            }.mapEvents()

            is Command.OpenAttendance -> actorFlow {
                withContext(Dispatchers.Main) {
                    router.executeCommand(AddScreenForward(BarsAttendanceScreenKey(command.semesterId.value)))
                }
            }.mapEvents()
        }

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