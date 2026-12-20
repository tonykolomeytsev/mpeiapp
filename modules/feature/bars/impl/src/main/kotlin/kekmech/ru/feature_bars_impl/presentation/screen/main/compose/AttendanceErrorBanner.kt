package kekmech.ru.feature_bars_impl.presentation.screen.main.compose

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.icon.CloudOff
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

private val BannerShape = RoundedCornerShape(12.dp)

private data class AttendanceErrorContent(
    @StringRes val reasonRes: Int,
    @StringRes val actionRes: Int? = null,
    val questionnairesUrl: String? = null,
    val isSessionExpired: Boolean = false,
)

/**
 * Compact error banner shown under the Attendance section header when attendance fails to load
 * without cached data. Styled after [ShowingFromCacheBanner]; retries are handled by pull-to-refresh,
 * while session-expired and mandatory-questionnaires errors provide direct recovery actions.
 */
@Composable
internal fun AttendanceErrorBanner(
    throwable: Throwable,
    onLoginClick: () -> Unit,
    onOpenQuestionnairesClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val content = throwable.toAttendanceErrorContent()
    val onBannerClick: (() -> Unit)? = when {
        content.isSessionExpired -> onLoginClick
        content.questionnairesUrl != null -> ({ onOpenQuestionnairesClick(content.questionnairesUrl) })
        else -> null
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onBannerClick != null) {
                    Modifier
                        .clip(BannerShape)
                        .clickable(role = Role.Button, onClick = onBannerClick)
                } else {
                    Modifier
                }
            )
            .background(MpeixTheme.palette.surfaceContainer, BannerShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = CloudOff,
            contentDescription = null,
            tint = MpeixTheme.palette.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(Strings.bars_attendance_error_title),
                style = MpeixTheme.typography.bodyMedium,
                color = MpeixTheme.palette.onSurface,
            )
            Text(
                text = stringResource(content.reasonRes),
                style = MpeixTheme.typography.bodyMedium,
                color = MpeixTheme.palette.onSurfaceVariant,
            )
        }
        if (content.actionRes != null) {
            Text(
                text = stringResource(content.actionRes),
                style = MpeixTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MpeixTheme.palette.primary,
            )
        }
    }
}

private fun Throwable.toAttendanceErrorContent(): AttendanceErrorContent =
    when (val error = (this as? BarsException)?.error) {
        is BarsError.NoConnection,
        is BarsError.Timeout,
        is BarsError.ServiceUnavailable -> AttendanceErrorContent(
            reasonRes = Strings.bars_showing_from_cache_network,
        )

        is BarsError.SessionExpired,
        is BarsError.SignedOut -> AttendanceErrorContent(
            reasonRes = Strings.bars_showing_from_cache_logged_out,
            actionRes = Strings.bars_showing_from_cache_login,
            isSessionExpired = true,
        )

        is BarsError.MandatoryQuestionnaires -> AttendanceErrorContent(
            reasonRes = Strings.bars_showing_from_cache_mandatory_questionnaires,
            actionRes = Strings.bars_showing_from_cache_open,
            questionnairesUrl = error.url,
        )

        is BarsError.FormatChanged,
        is BarsError.Unexpected,
        null -> AttendanceErrorContent(
            reasonRes = Strings.bars_showing_from_cache_processing_failed,
        )
    }

private const val PreviewDiagnosticId = "preview"

@PreviewLightDark
@Composable
private fun AttendanceErrorBannerPreview() {
    MpeixTheme {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AttendanceErrorBanner(
                throwable = BarsException(BarsError.NoConnection(PreviewDiagnosticId)),
                onLoginClick = {},
                onOpenQuestionnairesClick = {},
            )
            AttendanceErrorBanner(
                throwable = BarsException(BarsError.SessionExpired(PreviewDiagnosticId)),
                onLoginClick = {},
                onOpenQuestionnairesClick = {},
            )
            AttendanceErrorBanner(
                throwable = BarsException(
                    BarsError.MandatoryQuestionnaires(
                        diagnosticId = PreviewDiagnosticId,
                        url = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer",
                        message = null,
                    )
                ),
                onLoginClick = {},
                onOpenQuestionnairesClick = {},
            )
            AttendanceErrorBanner(
                throwable = IllegalStateException("parse error"),
                onLoginClick = {},
                onOpenQuestionnairesClick = {},
            )
        }
    }
}
