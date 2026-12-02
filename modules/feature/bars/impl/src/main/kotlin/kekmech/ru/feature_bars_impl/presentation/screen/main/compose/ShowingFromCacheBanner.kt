package kekmech.ru.feature_bars_impl.presentation.screen.main.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_impl.presentation.screen.main.compose.icon.CloudOff
import kekmech.ru.ui_theme.layout.adaptiveContentWidth
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

private val BannerShape = RoundedCornerShape(12.dp)
private const val ORDER_MANDATORY_QUESTIONNAIRES = 0
private const val ORDER_PROCESSING_FAILED = 1
private const val ORDER_SESSION_EXPIRED = 2
private const val ORDER_NETWORK_ERROR = 3

/** Why the data on the screen is the cached one, not fresh from the site. The banner shows them in this order. */
@Immutable
internal sealed interface ShowingFromCacheReason : Comparable<ShowingFromCacheReason> {
    override fun compareTo(other: ShowingFromCacheReason): Int = order.compareTo(other.order)

    /** BARS blocks access until mandatory questionnaires are completed on the site at [url]. */
    data class MandatoryQuestionnaires(val url: String) : ShowingFromCacheReason

    /** Any error except the network, session and questionnaires ones, e.g. the page could not be parsed. */
    data object ProcessingFailed : ShowingFromCacheReason

    data object SessionExpired : ShowingFromCacheReason

    data object NetworkError : ShowingFromCacheReason
}

private val ShowingFromCacheReason.order: Int
    get() = when (this) {
        is ShowingFromCacheReason.MandatoryQuestionnaires -> ORDER_MANDATORY_QUESTIONNAIRES
        ShowingFromCacheReason.ProcessingFailed -> ORDER_PROCESSING_FAILED
        ShowingFromCacheReason.SessionExpired -> ORDER_SESSION_EXPIRED
        ShowingFromCacheReason.NetworkError -> ORDER_NETWORK_ERROR
    }

/**
 * Small gray banner above the marks when they are shown from the cache.
 * The title is always the same, below it there is one line for each of the [reasons].
 *
 * @param onLoginClick called on a click anywhere on the banner when [ShowingFromCacheReason.SessionExpired]
 * is present: then the banner ends with "Войти" and is clickable
 * @param onOpenQuestionnairesClick called on a click anywhere on the banner when
 * [ShowingFromCacheReason.MandatoryQuestionnaires] is present (and the session is still valid):
 * then the banner ends with "Открыть" and opens the questionnaires page in the browser
 */
@Composable
internal fun ShowingFromCacheBanner(
    reasons: Set<ShowingFromCacheReason>,
    onLoginClick: () -> Unit,
    onOpenQuestionnairesClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSessionExpired = ShowingFromCacheReason.SessionExpired in reasons
    val questionnaires = reasons.filterIsInstance<ShowingFromCacheReason.MandatoryQuestionnaires>().firstOrNull()
    val actionLabelRes = when {
        isSessionExpired -> Strings.bars_showing_from_cache_login
        questionnaires != null -> Strings.bars_showing_from_cache_open
        else -> null
    }
    val onBannerClick: (() -> Unit)? = when {
        isSessionExpired -> onLoginClick
        questionnaires != null -> ({ onOpenQuestionnairesClick(questionnaires.url) })
        else -> null
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .adaptiveContentWidth()
            .padding(horizontal = 16.dp)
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
                text = stringResource(Strings.bars_showing_from_cache),
                style = MpeixTheme.typography.bodyMedium,
                color = MpeixTheme.palette.onSurface,
            )
            reasons.sorted().forEach { reason ->
                Text(
                    text = stringResource(reason.text),
                    style = MpeixTheme.typography.bodyMedium,
                    color = MpeixTheme.palette.onSurfaceVariant,
                )
            }
        }
        if (actionLabelRes != null) {
            Text(
                text = stringResource(actionLabelRes),
                style = MpeixTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MpeixTheme.palette.primary,
            )
        }
    }
}

private val ShowingFromCacheReason.text: Int
    get() = when (this) {
        is ShowingFromCacheReason.MandatoryQuestionnaires ->
            Strings.bars_showing_from_cache_mandatory_questionnaires
        ShowingFromCacheReason.ProcessingFailed -> Strings.bars_showing_from_cache_processing_failed
        ShowingFromCacheReason.SessionExpired -> Strings.bars_showing_from_cache_logged_out
        ShowingFromCacheReason.NetworkError -> Strings.bars_showing_from_cache_network
    }

private const val PreviewQuestionnairesUrl =
    "https://bars.mpei.ru/bars_web/US_Q/QuestionnaireAnswer/ListQuestionnaireAnswer"

@PreviewLightDark
@Composable
private fun ShowingFromCacheBannerAllReasonsPreview() {
    MpeixTheme {
        ShowingFromCacheBanner(
            reasons = setOf(
                ShowingFromCacheReason.MandatoryQuestionnaires(PreviewQuestionnairesUrl),
                ShowingFromCacheReason.ProcessingFailed,
                ShowingFromCacheReason.SessionExpired,
                ShowingFromCacheReason.NetworkError,
            ),
            onLoginClick = {},
            onOpenQuestionnairesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ShowingFromCacheBannerMandatoryQuestionnairesPreview() {
    MpeixTheme {
        ShowingFromCacheBanner(
            reasons = setOf(ShowingFromCacheReason.MandatoryQuestionnaires(PreviewQuestionnairesUrl)),
            onLoginClick = {},
            onOpenQuestionnairesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ShowingFromCacheBannerSessionExpiredPreview() {
    MpeixTheme {
        ShowingFromCacheBanner(
            reasons = setOf(ShowingFromCacheReason.SessionExpired),
            onLoginClick = {},
            onOpenQuestionnairesClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ShowingFromCacheBannerNetworkPreview() {
    MpeixTheme {
        ShowingFromCacheBanner(
            reasons = setOf(ShowingFromCacheReason.NetworkError),
            onLoginClick = {},
            onOpenQuestionnairesClick = {},
        )
    }
}

