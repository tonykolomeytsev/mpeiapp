package kekmech.ru.feature_bars_impl

import kekmech.ru.feature_bars_attendance_api.domain.model.Attendance
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsProfileId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.feature_bars_study_api.domain.model.Discipline
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_bars_impl.presentation.compose.PreviewDisciplines
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterLabel
import kekmech.ru.feature_bars_impl.presentation.screen.main.SemesterOption
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.AuthStatus
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsComposeCommand as Command
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Internal
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Ui
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsReducer
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsState
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.SemesterAttendance
import kekmech.ru.lib_elm.Resource
import java.time.Instant

internal class BarsReducerTest : StringSpec({
    val reducer = BarsReducer()

    "Init subscribes to auth status; LoggedIn starts all observers with default semester" {
        val (afterInit, _, initCommands) = reducer.reduce(Ui.Init, BarsState())
        initCommands shouldContainExactly listOf(Command.SubscribeAuthStatus)

        val (state, _, commands) = reducer.reduce(
            Internal.SubscribeAuthStatusSuccess(AuthStatus.LoggedIn(ProfileA)),
            afterInit,
        )

        state.currentProfileId shouldBe ProfileA
        state.selectedSemesterId.shouldBeNull()
        state.isLoginRequired.shouldBeFalse()
        commands shouldContainExactly listOf(
            Command.ObserveProfile(ProfileA),
            Command.ObserveSemesters(ProfileA),
            Command.ObserveSemester(ProfileA, semesterId = null),
            Command.ObserveAttendance(ProfileA, semesterId = null),
            Command.ObserveCacheReasons(ProfileA, semesterId = null),
        )
    }

    "Clicking a previous semester switches observers and clears grades, attendance, and cache reasons" {
        val loaded = loadedState()

        val (state, _, commands) = reducer.reduce(Ui.Click.Semester(PrevSemester1), loaded)

        state.selectedSemesterId shouldBe PrevSemester1
        state.activeSemesterId shouldBe PrevSemester1
        state.semesters shouldBe loaded.semesters
        state.disciplines shouldBe Resource.Loading
        state.loadedSemesterId.shouldBeNull()
        state.disciplinesUpdatedAt.shouldBeNull()
        state.attendance shouldBe Resource.Loading
        state.showingFromCacheReasons.shouldBeEmpty()
        commands shouldContainExactly listOf(
            Command.ObserveSemester(ProfileA, PrevSemester1),
            Command.ObserveAttendance(ProfileA, PrevSemester1),
            Command.ObserveCacheReasons(ProfileA, PrevSemester1),
        )
    }

    "Clicking the already active semester is a no-op" {
        val loaded = loadedState()

        val (state, _, commands) = reducer.reduce(Ui.Click.Semester(DefaultSemester), loaded)

        state shouldBe loaded
        commands.shouldBeEmpty()
    }

    "Clicking back to the default semester normalizes selectedSemesterId to null" {
        val onPrevious = loadedState(selectedSemesterId = PrevSemester1, loadedSemesterId = PrevSemester1)

        val (state, _, commands) = reducer.reduce(Ui.Click.Semester(DefaultSemester), onPrevious)

        state.selectedSemesterId.shouldBeNull()
        state.activeSemesterId shouldBe DefaultSemester
        commands shouldContainExactly listOf(
            Command.ObserveSemester(ProfileA, semesterId = null),
            Command.ObserveAttendance(ProfileA, semesterId = null),
            Command.ObserveCacheReasons(ProfileA, semesterId = null),
        )
    }

    "Stale events from a previously selected semester are ignored" {
        val switchingToPrev = loadedState(
            selectedSemesterId = PrevSemester1,
            disciplines = Resource.Loading,
            attendance = Resource.Loading,
        )

        val (afterStaleMarks, _, _) = reducer.reduce(
            Internal.ObserveSemesterSuccess(
                profileId = ProfileA,
                requestedSemesterId = null,
                semesterId = DefaultSemester,
                disciplines = PreviewDisciplines,
                updatedAt = UpdatedAt,
            ),
            switchingToPrev,
        )
        val (afterStaleAttendance, _, _) = reducer.reduce(
            Internal.ObserveAttendanceSuccess(
                profileId = ProfileA,
                requestedSemesterId = null,
                attendance = SemesterAttendance(Attendance(100, 2, 1), UpdatedAt),
            ),
            afterStaleMarks,
        )

        afterStaleAttendance.disciplines shouldBe Resource.Loading
        afterStaleAttendance.attendance shouldBe Resource.Loading
    }

    "Switching to another profile resets semester selection to default and restarts observers" {
        val onPrevious = loadedState(selectedSemesterId = PrevSemester1, loadedSemesterId = PrevSemester1)

        val (state, _, commands) = reducer.reduce(
            Internal.SubscribeAuthStatusSuccess(AuthStatus.LoggedIn(ProfileB)),
            onPrevious,
        )

        state.currentProfileId shouldBe ProfileB
        state.selectedSemesterId.shouldBeNull()
        state.semesters shouldBe Resource.Loading
        state.disciplines shouldBe Resource.Loading
        state.attendance shouldBe Resource.Loading
        commands shouldContainExactly listOf(
            Command.ObserveProfile(ProfileB),
            Command.ObserveSemesters(ProfileB),
            Command.ObserveSemester(ProfileB, semesterId = null),
            Command.ObserveAttendance(ProfileB, semesterId = null),
            Command.ObserveCacheReasons(ProfileB, semesterId = null),
        )
    }

    "Term rollover drops an out-of-range selected semester back to default" {
        val onOldest = loadedState(selectedSemesterId = PrevSemester2, loadedSemesterId = PrevSemester2)
        val rolledOverOptions = listOf(
            SemesterOption(SemesterId("28"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2026, 2027)),
            SemesterOption(DefaultSemester, SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
            SemesterOption(PrevSemester1, SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
        )

        val (state, _, commands) = reducer.reduce(
            Internal.ObserveSemestersSuccess(ProfileA, rolledOverOptions, SemesterId("28")),
            onOldest,
        )

        state.selectedSemesterId.shouldBeNull()
        state.defaultSemesterId shouldBe SemesterId("28")
        state.disciplines shouldBe Resource.Loading
        state.attendance shouldBe Resource.Loading
        commands shouldContainExactly listOf(
            Command.ObserveSemester(ProfileA, semesterId = null),
            Command.ObserveAttendance(ProfileA, semesterId = null),
            Command.ObserveCacheReasons(ProfileA, semesterId = null),
        )
    }

    "Logout clears all state including in-memory semester selection" {
        val onPrevious = loadedState(selectedSemesterId = PrevSemester1, loadedSemesterId = PrevSemester1)

        val (state, _, commands) = reducer.reduce(
            Internal.SubscribeAuthStatusSuccess(AuthStatus.LoginRequired),
            onPrevious,
        )

        state.isLoginRequired.shouldBeTrue()
        state.currentProfileId.shouldBeNull()
        state.selectedSemesterId.shouldBeNull()
        state.semesters shouldBe Resource.Loading
        state.disciplines shouldBe Resource.Loading
        state.attendance shouldBe Resource.Loading
        commands.shouldBeEmpty()
    }

    "Clicking discipline and attendance opens detail screens for the active semester" {
        val onPrevious = loadedState(selectedSemesterId = PrevSemester1, loadedSemesterId = PrevSemester1)
        val discipline = PreviewDisciplines.first()

        val (_, _, detailsCommands) = reducer.reduce(Ui.Click.Discipline(discipline), onPrevious)
        val (_, _, attendanceCommands) = reducer.reduce(Ui.Click.Attendance, onPrevious)

        detailsCommands shouldContainExactly listOf(Command.OpenDetails(discipline.id, PrevSemester1))
        attendanceCommands shouldContainExactly listOf(Command.OpenAttendance(PrevSemester1))
    }

    "Pull-to-refresh and ReloadDisciplines target the currently selected semester" {
        val onPrevious = loadedState(selectedSemesterId = PrevSemester1, loadedSemesterId = PrevSemester1)

        val (refreshing, _, refreshCommands) = reducer.reduce(Ui.Action.PullToRefresh, onPrevious)
        val (reloading, _, reloadCommands) = reducer.reduce(
            Ui.Click.ReloadDisciplines,
            onPrevious.copy(disciplines = Resource.Error(IllegalStateException("offline"))),
        )

        refreshing.isLoading.shouldBeTrue()
        refreshCommands shouldContainExactly listOf(Command.Refresh(PrevSemester1))
        reloading.disciplines shouldBe Resource.Loading
        reloadCommands shouldContainExactly listOf(Command.RefreshSemester(PrevSemester1))
    }
})

private val ProfileA = BarsProfileId(BarsAccountId("a"), BarsSubaccountId("a1"))
private val ProfileB = BarsProfileId(BarsAccountId("b"), BarsSubaccountId("b1"))
private val DefaultSemester = SemesterId("27")
private val PrevSemester1 = SemesterId("26")
private val PrevSemester2 = SemesterId("25")
private val UpdatedAt = Instant.parse("2026-04-14T11:35:00Z")

private val AvailableOptions = listOf(
    SemesterOption(DefaultSemester, SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
    SemesterOption(PrevSemester1, SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
    SemesterOption(PrevSemester2, SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
)

private fun loadedState(
    selectedSemesterId: SemesterId? = null,
    loadedSemesterId: SemesterId? = DefaultSemester,
    disciplines: Resource<List<Discipline>> = Resource.Data(PreviewDisciplines),
    attendance: Resource<SemesterAttendance> = Resource.Data(
        SemesterAttendance(Attendance(lessons = 192, excused = 16, unexcused = 16), UpdatedAt)
    ),
) = BarsState(
    currentProfileId = ProfileA,
    showingFromCacheReasons = setOf(ShowingFromCacheReason.NetworkError),
    semesters = Resource.Data(AvailableOptions),
    defaultSemesterId = DefaultSemester,
    selectedSemesterId = selectedSemesterId,
    disciplines = disciplines,
    loadedSemesterId = loadedSemesterId,
    disciplinesUpdatedAt = UpdatedAt,
    attendance = attendance,
)
