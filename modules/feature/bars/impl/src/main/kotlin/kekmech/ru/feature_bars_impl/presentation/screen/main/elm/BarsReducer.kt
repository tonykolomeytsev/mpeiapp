package kekmech.ru.feature_bars_impl.presentation.screen.main.elm

import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Ui
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.lib_elm.Resource
import kekmech.ru.lib_elm.toResource
import money.vivid.elmslie.core.store.ScreenReducer
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsComposeCommand as Command
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEffect as Effect
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent as Event
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsState as State

internal class BarsReducer :
    ScreenReducer<Event, Ui, Internal, State, Effect, Command>(
        uiEventClass = Ui::class,
        internalEventClass = Internal::class,
    ) {

    override fun Result.internal(event: Internal) {
        when (event) {
            is Internal.SubscribeAuthStatusSuccess -> handleAuthStatus(event.authStatus)

            is Internal.CheckAuthStatusFailure -> {
                state { copy(profile = Resource.Error(event.throwable)) }
            }

            is Internal.ObserveProfileSuccess -> {
                if (event.profileId == state.currentProfileId) {
                    state {
                        copy(
                            profile = Resource.Data(event.profile),
                            isLoginRequired = false,
                        )
                    }
                }
            }

            is Internal.ObserveSemestersSuccess -> handleSemestersSuccess(event)

            is Internal.ObserveSemestersFailure -> {
                if (event.profileId == state.currentProfileId) {
                    state {
                        copy(
                            semesters = if (semesters.isData) {
                                semesters
                            } else {
                                event.throwable.toResource()
                            },
                        )
                    }
                }
            }

            is Internal.CacheReasonsChanged -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state { copy(showingFromCacheReasons = event.reasons) }
                }
            }

            is Internal.ObserveSemesterLoading -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state {
                        copy(
                            disciplines = if (disciplines.isData) disciplines else Resource.Loading,
                        )
                    }
                }
            }

            is Internal.ObserveSemesterSuccess -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state {
                        copy(
                            disciplines = event.disciplines.toResource(),
                            loadedSemesterId = event.semesterId,
                            disciplinesUpdatedAt = event.updatedAt,
                            isLoginRequired = false,
                        )
                    }
                }
            }

            is Internal.ObserveSemesterFailure -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state {
                        copy(
                            disciplines = if (disciplines.isData) {
                                disciplines
                            } else {
                                event.throwable.toResource()
                            },
                        )
                    }
                }
            }

            is Internal.ObserveAttendanceLoading -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state {
                        copy(
                            attendance = if (attendance.isData) attendance else Resource.Loading,
                        )
                    }
                }
            }

            is Internal.ObserveAttendanceSuccess -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state { copy(attendance = event.attendance.toResource()) }
                }
            }

            is Internal.ObserveAttendanceFailure -> {
                if (isCurrentTarget(event.profileId, event.requestedSemesterId)) {
                    state {
                        copy(
                            attendance = if (attendance.isData) {
                                attendance
                            } else {
                                event.throwable.toResource()
                            },
                        )
                    }
                }
            }

            is Internal.RefreshSuccess -> {
                state { copy(isLoading = false) }
            }
        }
    }

    override fun Result.ui(event: Ui) =
        when (event) {
            is Ui.Init -> {
                commands { +Command.SubscribeAuthStatus }
                state { copy(profile = Resource.Loading) }
            }

            is Ui.Click.Login,
            is Ui.Click.Profile -> {
                commands { +Command.OpenAccounts }
            }

            is Ui.Click.Settings -> {
                commands { +Command.OpenAppSettings }
            }

            is Ui.Click.Semester -> handleSemesterClick(event.semesterId)

            is Ui.Click.Discipline -> {
                val semesterId = state.loadedSemesterId ?: state.activeSemesterId
                commands { +semesterId?.let { Command.OpenDetails(event.discipline.id, it) } }
            }

            is Ui.Click.Attendance -> {
                val semesterId = state.activeSemesterId ?: state.loadedSemesterId
                commands { +semesterId?.let(Command::OpenAttendance) }
            }

            is Ui.Click.ReloadDisciplines -> {
                if (state.semesters.isError) {
                    state {
                        copy(
                            semesters = Resource.Loading,
                            disciplines = Resource.Loading,
                            attendance = Resource.Loading,
                        )
                    }
                    commands { +Command.Refresh(semesterId = null) }
                } else {
                    state { copy(disciplines = Resource.Loading) }
                    commands { +Command.RefreshSemester(state.selectedSemesterId) }
                }
            }

            is Ui.Action.PullToRefresh -> {
                state { copy(isLoading = true) }
                commands { +Command.Refresh(state.selectedSemesterId) }
            }
        }

    private fun Result.handleAuthStatus(authStatus: AuthStatus) {
        when (authStatus) {
            is AuthStatus.LoggedIn -> {
                if (state.currentProfileId == authStatus.profileId) {
                    state { copy(isLoginRequired = false) }
                } else {
                    val profileId = authStatus.profileId
                    state { State(currentProfileId = profileId) }
                    commands {
                        +Command.ObserveProfile(profileId)
                        +Command.ObserveSemesters(profileId)
                        +Command.ObserveSemester(profileId, semesterId = null)
                        +Command.ObserveAttendance(profileId, semesterId = null)
                        +Command.ObserveCacheReasons(profileId, semesterId = null)
                    }
                }
            }

            AuthStatus.LoginRequired -> {
                state { State(isLoginRequired = true) }
            }
        }
    }

    private fun Result.handleSemestersSuccess(event: Internal.ObserveSemestersSuccess) {
        if (event.profileId != state.currentProfileId) return

        val selected = state.selectedSemesterId
        val selectedDisappeared = selected != null && event.semesters.none { it.id == selected }
        val defaultRolledOver = selected == null &&
            state.defaultSemesterId != null &&
            state.defaultSemesterId != event.defaultSemesterId

        when {
            selectedDisappeared -> {
                state {
                    copy(
                        semesters = event.semesters.toResource(),
                        defaultSemesterId = event.defaultSemesterId,
                        selectedSemesterId = null,
                        disciplines = Resource.Loading,
                        loadedSemesterId = null,
                        disciplinesUpdatedAt = null,
                        attendance = Resource.Loading,
                        showingFromCacheReasons = emptySet(),
                    )
                }
                commands {
                    +Command.ObserveSemester(event.profileId, semesterId = null)
                    +Command.ObserveAttendance(event.profileId, semesterId = null)
                    +Command.ObserveCacheReasons(event.profileId, semesterId = null)
                }
            }

            defaultRolledOver -> {
                state {
                    val keepDisciplines = loadedSemesterId == event.defaultSemesterId
                    copy(
                        semesters = event.semesters.toResource(),
                        defaultSemesterId = event.defaultSemesterId,
                        disciplines = if (keepDisciplines) disciplines else Resource.Loading,
                        loadedSemesterId = if (keepDisciplines) loadedSemesterId else null,
                        disciplinesUpdatedAt = if (keepDisciplines) disciplinesUpdatedAt else null,
                        attendance = Resource.Loading,
                    )
                }
            }

            else -> {
                state {
                    copy(
                        semesters = event.semesters.toResource(),
                        defaultSemesterId = event.defaultSemesterId,
                    )
                }
            }
        }
    }

    private fun Result.handleSemesterClick(semesterId: SemesterId) {
        val profileId = state.currentProfileId ?: return
        if (semesterId == state.activeSemesterId) return

        // Selecting the default semester returns to `null` so term rollovers are still followed automatically
        val targetSemesterId = semesterId.takeUnless { it == state.defaultSemesterId }
        state {
            copy(
                selectedSemesterId = targetSemesterId,
                disciplines = Resource.Loading,
                loadedSemesterId = null,
                disciplinesUpdatedAt = null,
                attendance = Resource.Loading,
                showingFromCacheReasons = emptySet(),
            )
        }
        commands {
            +Command.ObserveSemester(profileId, targetSemesterId)
            +Command.ObserveAttendance(profileId, targetSemesterId)
            +Command.ObserveCacheReasons(profileId, targetSemesterId)
        }
    }

    private fun Result.isCurrentTarget(profileId: BarsProfileId, requestedSemesterId: SemesterId?): Boolean =
        profileId == state.currentProfileId && requestedSemesterId == state.selectedSemesterId
}
