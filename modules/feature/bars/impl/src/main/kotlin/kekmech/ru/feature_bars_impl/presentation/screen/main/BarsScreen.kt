package kekmech.ru.feature_bars_impl.presentation.screen.main

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tonykolomeytsev.mpeix.sdk.Discipline
import kekmech.ru.feature_bars_impl.presentation.compose.BarsErrorState
import kekmech.ru.feature_bars_impl.presentation.compose.UpdatedAtCaption
import kekmech.ru.feature_bars_impl.presentation.openUrlSafely
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.AttendanceBlock
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.AttendanceBlockShimmer
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.AttendanceErrorBanner
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.BarsContentShimmer
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.DisciplineCardsShimmer
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.DisciplineItem
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.LoginPrompt
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ProfileTopBar
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.SemesterSelector
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheBanner
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.UpdatedAtShimmer
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.toBrief
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEffect
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsEvent.Ui
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsState
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.SemesterAttendance
import kekmech.ru.lib_elm.Resource
import kekmech.ru.ui_kit_lists.SectionHeader
import kekmech.ru.ui_kit_states.EmptyState
import kekmech.ru.ui_theme.layout.LocalBottomNavBarPadding
import kekmech.ru.ui_theme.layout.adaptiveContentWidth
import kekmech.ru.ui_theme.layout.safeSystemBars
import kotlinx.coroutines.flow.Flow
import kekmech.ru.res_strings.R.string as Strings

@Composable
internal fun BarsComposeScreen(
    onAccept: (BarsEvent) -> Unit,
    state: BarsState,
    @Suppress("Unused")
    effects: Flow<BarsEffect>,
) {
    val layoutDirection = LocalLayoutDirection.current
    val bottomNavBarPadding = LocalBottomNavBarPadding.current
    val uriHandler = LocalUriHandler.current
    val onOpenUrl: (String) -> Unit = { uriHandler.openUrlSafely(it) }
    val pullToRefreshState = rememberPullToRefreshState()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeSystemBars,
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = {
                onAccept(Ui.Action.PullToRefresh)
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isLoading,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = innerPadding.calculateTopPadding()),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .adaptiveContentWidth(),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = innerPadding.calculateBottomPadding() + bottomNavBarPadding.coerceAtLeast(8.dp),
                ),
            ) {
                item(key = "profile_top_bar") {
                    ProfileTopBar(
                        name = state.profile.value?.name,
                        group = state.profile.value?.group,
                        isLoading = state.profile.isLoading && !state.isLoginRequired,
                        onProfileClick = { onAccept(Ui.Click.Profile) },
                        onSettingsClick = { onAccept(Ui.Click.Settings) },
                    )
                }
                if (state.showingFromCacheReasons.isNotEmpty() && !state.isLoginRequired) {
                    item(key = "cache_banner") {
                        ShowingFromCacheBanner(
                            reasons = state.showingFromCacheReasons,
                            // Opens the accounts list, like the profile click
                            onLoginClick = { onAccept(Ui.Click.Login) },
                            onOpenQuestionnairesClick = onOpenUrl,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
                when {
                    // The login prompt is the whole content, there is nothing to load
                    state.isLoginRequired -> item(key = "login_prompt") {
                        LoginPrompt(onLoginClick = { onAccept(Ui.Click.Login) })
                    }

                    state.semesters is Resource.Loading && state.disciplines is Resource.Loading ->
                        item(key = "content_shimmer") {
                            BarsContentShimmer()
                        }

                    state.semesters is Resource.Error && state.disciplines is Resource.Error ->
                        item(key = "initial_error") {
                            BarsErrorState(
                                throwable = state.disciplines.error,
                                onReloadClick = { onAccept(Ui.Click.ReloadDisciplines) },
                                onOpenUrl = onOpenUrl,
                                modifier = Modifier.padding(vertical = 32.dp),
                            )
                        }

                    else -> loggedInContent(
                        state = state,
                        onAccept = onAccept,
                        onOpenUrl = onOpenUrl,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.loggedInContent(
    state: BarsState,
    onAccept: (BarsEvent) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val updatedAt = state.updatedAt
    val updatedAtModifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
    if (updatedAt != null) {
        item(key = "updated_at") {
            UpdatedAtCaption(
                updatedAt = updatedAt,
                modifier = updatedAtModifier,
            )
        }
    } else if (state.disciplines is Resource.Loading || state.attendance is Resource.Loading) {
        // Reserve the caption height while switching to an uncached semester so the selector doesn't jump
        item(key = "updated_at_shimmer") {
            UpdatedAtShimmer(modifier = updatedAtModifier)
        }
    }
    val semesters = state.semesters.value.orEmpty()
    if (semesters.isNotEmpty()) {
        item(key = "semester_selector") {
            SemesterSelector(
                semesters = semesters,
                selectedId = state.activeSemesterId,
                onSelect = { onAccept(Ui.Click.Semester(it)) },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
    attendanceSection(
        attendance = state.attendance,
        onAttendanceClick = { onAccept(Ui.Click.Attendance) },
        onLoginClick = { onAccept(Ui.Click.Login) },
        onOpenUrl = onOpenUrl,
    )
    disciplinesSection(
        disciplines = state.disciplines,
        onDisciplineClick = { onAccept(Ui.Click.Discipline(it)) },
        onReloadClick = { onAccept(Ui.Click.ReloadDisciplines) },
        onOpenUrl = onOpenUrl,
    )
}

private fun LazyListScope.attendanceSection(
    attendance: Resource<SemesterAttendance>,
    onAttendanceClick: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    item(key = "attendance_header") {
        SectionHeader(
            title = stringResource(Strings.bars_attendance_title),
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
    when (attendance) {
        is Resource.Loading -> item(key = "attendance_shimmer") {
            AttendanceBlockShimmer(modifier = Modifier.padding(horizontal = 16.dp))
        }

        is Resource.Data -> item(key = "attendance_block") {
            AttendanceBlock(
                model = remember(attendance.value.total) { attendance.value.total.toBrief() },
                onClick = onAttendanceClick,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        is Resource.Error -> item(key = "attendance_error") {
            AttendanceErrorBanner(
                throwable = attendance.error,
                onLoginClick = onLoginClick,
                onOpenQuestionnairesClick = onOpenUrl,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

private fun LazyListScope.disciplinesSection(
    disciplines: Resource<List<Discipline>>,
    onDisciplineClick: (Discipline) -> Unit,
    onReloadClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    item(key = "disciplines_header") {
        SectionHeader(
            title = stringResource(Strings.bars_disciplines_header),
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }
    when (disciplines) {
        is Resource.Loading -> item(key = "disciplines_shimmer") {
            DisciplineCardsShimmer(modifier = Modifier.padding(horizontal = 16.dp))
        }

        is Resource.Data -> {
            if (disciplines.value.isEmpty()) {
                item(key = "disciplines_empty") {
                    EmptyState(
                        title = stringResource(Strings.bars_disciplines_empty_title),
                        subtitle = stringResource(Strings.bars_disciplines_empty_subtitle),
                    )
                }
            }
            items(disciplines.value) { discipline ->
                DisciplineItem(
                    discipline = discipline,
                    onClick = onDisciplineClick,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                )
            }
        }

        is Resource.Error -> item(key = "disciplines_error") {
            BarsErrorState(
                throwable = disciplines.error,
                onReloadClick = onReloadClick,
                onOpenUrl = onOpenUrl,
                modifier = Modifier.padding(vertical = 32.dp),
            )
        }
    }
}
