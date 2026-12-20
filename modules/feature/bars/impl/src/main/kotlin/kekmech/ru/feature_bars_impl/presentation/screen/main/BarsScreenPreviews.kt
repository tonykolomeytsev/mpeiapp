package kekmech.ru.feature_bars_impl.presentation.screen.main

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import io.github.tonykolomeytsev.mpeix.sdk.Attendance
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.feature_bars_impl.presentation.compose.PreviewDisciplines
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.ShowingFromCacheReason
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsProfile
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.BarsState
import kekmech.ru.feature_bars_impl.presentation.screen.main.elm.SemesterAttendance
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterId
import kekmech.ru.feature_bars_semester_api.domain.model.SemesterSeason
import kekmech.ru.lib_elm.Resource
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Instant

// Previews of the BarsComposeScreen states, the screen itself is in BarsScreen.kt

@PreviewLightDark
@Composable
private fun BarsScreenDataPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        disciplines = Resource.Data(PreviewDisciplines),
        loadedSemesterId = PreviewDefaultSemesterId,
        disciplinesUpdatedAt = PreviewUpdatedAt,
        attendance = PreviewAttendance,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenPreviousSemesterPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        selectedSemesterId = SemesterId("26"),
        disciplines = Resource.Data(PreviewDisciplines.take(3)),
        loadedSemesterId = SemesterId("26"),
        disciplinesUpdatedAt = PreviewUpdatedAt,
        attendance = PreviewAttendance,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenSwitchingSemesterPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        selectedSemesterId = SemesterId("26"),
        disciplines = Resource.Loading,
        attendance = Resource.Loading,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenAttendanceErrorPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        disciplines = Resource.Data(PreviewDisciplines),
        loadedSemesterId = PreviewDefaultSemesterId,
        disciplinesUpdatedAt = PreviewUpdatedAt,
        attendance = Resource.Error(SdkErrorException(SdkError.NoConnection(DiagnosticId("preview")))),
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenSessionExpiredPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        showingFromCacheReasons = setOf(
            ShowingFromCacheReason.SessionExpired,
            ShowingFromCacheReason.NetworkError,
            ShowingFromCacheReason.ProcessingFailed,
        ),
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        disciplines = Resource.Data(PreviewDisciplines),
        loadedSemesterId = PreviewDefaultSemesterId,
        disciplinesUpdatedAt = PreviewUpdatedAt,
        attendance = PreviewAttendance,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenMandatoryQuestionnairesPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        showingFromCacheReasons = setOf(
            ShowingFromCacheReason.MandatoryQuestionnaires(
                "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer"
            )
        ),
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        disciplines = Resource.Data(PreviewDisciplines),
        loadedSemesterId = PreviewDefaultSemesterId,
        disciplinesUpdatedAt = PreviewUpdatedAt,
        attendance = PreviewAttendance,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenLoadingPreview() = BarsScreenPreview(BarsState())

@PreviewLightDark
@Composable
private fun BarsScreenEmptyPreview() = BarsScreenPreview(
    BarsState(
        profile = PreviewProfile,
        semesters = PreviewSemesters,
        defaultSemesterId = PreviewDefaultSemesterId,
        disciplines = Resource.Data(emptyList()),
        loadedSemesterId = PreviewDefaultSemesterId,
        attendance = PreviewAttendance,
    )
)

@PreviewLightDark
@Composable
private fun BarsScreenLoginRequiredPreview() = BarsScreenPreview(BarsState(isLoginRequired = true))

@Preview(device = Devices.TABLET)
@Composable
private fun BarsScreenTabletPreview() = BarsScreenDataPreview()

@Composable
private fun BarsScreenPreview(state: BarsState) {
    MpeixTheme {
        BarsComposeScreen(
            onAccept = { /* no-op */ },
            state = state,
            effects = emptyFlow(),
        )
    }
}

private val PreviewProfile = Resource.Data(BarsProfile(name = "Антон Коломейцев", group = "С-12-16"))
private val PreviewDefaultSemesterId = SemesterId("27")
private val PreviewSemesters = Resource.Data(
    listOf(
        SemesterOption(SemesterId("27"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2025, 2026)),
        SemesterOption(SemesterId("26"), SemesterLabel.SeasonYear(SemesterSeason.Autumn, 2025, 2026)),
        SemesterOption(SemesterId("25"), SemesterLabel.SeasonYear(SemesterSeason.Spring, 2024, 2025)),
    )
)
private val PreviewUpdatedAt = Instant.parse("2026-04-14T11:35:00Z")
private val PreviewAttendance = Resource.Data(
    SemesterAttendance(
        total = Attendance(lessons = 192, excused = 16, unexcused = 16),
        updatedAt = PreviewUpdatedAt,
    )
)
