package kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.ui_kit_lists.ListItem
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

@Composable
internal fun AccountItem(
    account: BarsAccount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onClickDelete: () -> Unit = { /* no-op */ },
) {
    val name = account.shortName
    val bottomText = remember(account.subaccounts) {
        account.subaccounts
            .mapNotNull { it.group }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
    }
    ListItem(
        headlineText = name,
        supportingText = bottomText,
        modifier = modifier
            .then(if (editMode) Modifier else Modifier.clickable(onClick = onClick)),
        trailingContent = {
            if (editMode) {
                IconButton(
                    onClick = onClickDelete,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                    )
                }
            } else when (account.status) {
                BarsAccountStatus.Unfinished -> Text(stringResource(Strings.bars_accounts_status_unfinished))
                BarsAccountStatus.SignedIn -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }

                BarsAccountStatus.SessionExpired,
                BarsAccountStatus.SignedOut -> Text(stringResource(Strings.bars_accounts_status_login_required))
            }
        }
    )
}

private val PreviewItems = listOf(
    BarsAccount(
        id = BarsAccountId("1"),
        username = "PupkinVI",
        displayName = "Пупкин Василий Иванович",
        status = BarsAccountStatus.SignedIn,
        subaccounts = listOf(
            BarsSubaccount(
                id = BarsSubaccountId("123"),
                title = "Пупкин Василий Иванович",
                group = "C-12-16",
                educationLevel = null,
            ),
        ),
        lastSignedInAt = null,
    ),
    BarsAccount(
        id = BarsAccountId("2"),
        username = "FedorovVI",
        displayName = "Федоров Евгений Васильевич",
        status = BarsAccountStatus.SessionExpired,
        subaccounts = listOf(
            BarsSubaccount(
                id = BarsSubaccountId("124"),
                title = "Федоров Евгений Васильевич",
                group = "А-08-16",
                educationLevel = null,
            ),
        ),
        lastSignedInAt = null,
    ),
    BarsAccount(
        id = BarsAccountId("3"),
        username = "PetrovPP",
        displayName = null,
        status = BarsAccountStatus.Unfinished,
        subaccounts = emptyList(),
        lastSignedInAt = null,
    ),
)

@PreviewLightDark
@Composable
private fun AccountItemPreview() {
    MpeixTheme {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewItems.fastForEach { account ->
                AccountItem(
                    account = account,
                    onClick = { /* no-op */ }
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun EditAccountItemPreview() {
    MpeixTheme {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewItems.fastForEach { account ->
                AccountItem(
                    account = account,
                    onClick = { /* no-op */ },
                    editMode = true,
                )
            }
        }
    }
}
