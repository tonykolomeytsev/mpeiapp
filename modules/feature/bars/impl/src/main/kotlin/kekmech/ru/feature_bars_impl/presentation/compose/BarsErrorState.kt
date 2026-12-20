package kekmech.ru.feature_bars_impl.presentation.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import io.github.tonykolomeytsev.mpeix.sdk.DiagnosticId
import io.github.tonykolomeytsev.mpeix.sdk.SdkError
import kekmech.ru.feature_bars_error_api.domain.model.BarsError
import kekmech.ru.feature_bars_error_api.domain.model.BarsException
import kekmech.ru.feature_bars_impl.data.sdk.SdkErrorException
import kekmech.ru.ui_kit_buttons.button.Button
import kekmech.ru.ui_kit_buttons.button.ButtonPalette
import kekmech.ru.ui_kit_states.ErrorState
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

internal fun Throwable.mandatoryQuestionnairesError(): BarsError.MandatoryQuestionnaires? =
    when (this) {
        is BarsException -> error as? BarsError.MandatoryQuestionnaires
        is SdkErrorException -> (error as? SdkError.MandatoryQuestionnaires)?.let {
            BarsError.MandatoryQuestionnaires(
                diagnosticId = it.diagnosticId.value,
                url = it.url,
                message = it.message,
            )
        }
        else -> null
    }

/**
 * Error state for BARS screens: shows an actionable prompt with a browser link for
 * [SdkError.MandatoryQuestionnaires] and falls back to [ErrorState] for everything else.
 */
@Composable
internal fun BarsErrorState(
    throwable: Throwable,
    onReloadClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val questionnaires = throwable.mandatoryQuestionnairesError()
    if (questionnaires != null) {
        MandatoryQuestionnairesErrorState(
            error = questionnaires,
            onOpenUrl = onOpenUrl,
            onReloadClick = onReloadClick,
            modifier = modifier,
        )
    } else {
        ErrorState(
            throwable = throwable,
            onReloadClick = onReloadClick,
            modifier = modifier,
        )
    }
}

@Composable
private fun MandatoryQuestionnairesErrorState(
    error: BarsError.MandatoryQuestionnaires,
    onOpenUrl: (String) -> Unit,
    onReloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Warning,
            contentDescription = null,
            tint = MpeixTheme.palette.error,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(Strings.bars_mandatory_questionnaires_title),
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MpeixTheme.typography.titleLarge,
            color = MpeixTheme.palette.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = error.message?.takeIf { it.isNotBlank() }
                ?: stringResource(Strings.bars_mandatory_questionnaires_description),
            modifier = Modifier.padding(horizontal = 32.dp),
            style = MpeixTheme.typography.labelMedium,
            color = MpeixTheme.palette.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            text = stringResource(Strings.bars_mandatory_questionnaires_open),
            onClick = { onOpenUrl(error.url) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(8.dp))
        Button(
            text = stringResource(Strings.common_error_reload),
            onClick = onReloadClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            palette = ButtonPalette.Secondary,
        )
    }
}

@PreviewLightDark
@Composable
private fun MandatoryQuestionnairesErrorStatePreview() {
    MpeixTheme {
        BarsErrorState(
            throwable = SdkErrorException(
                SdkError.MandatoryQuestionnaires(
                    diagnosticId = DiagnosticId("preview"),
                    url = "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer",
                    message = "Для продолжения работы в БАРС необходимо заполнить обязательные анкеты.",
                )
            ),
            onReloadClick = {},
            onOpenUrl = {},
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(vertical = 24.dp),
        )
    }
}
