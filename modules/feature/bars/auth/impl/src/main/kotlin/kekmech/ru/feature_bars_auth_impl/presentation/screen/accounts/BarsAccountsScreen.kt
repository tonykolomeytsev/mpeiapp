package kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountStatus
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccount
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts.compose.AccountItem
import kekmech.ru.ui_kit_dialogs.AlertDialog
import kekmech.ru.ui_kit_dialogs.rememberAlertDialogState
import kekmech.ru.ui_kit_lists.ListItem
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.res_strings.R.string as Strings

/** Known accounts and "Add account". */
@Composable
internal fun BarsAccountsScreen(
    state: BarsAccountsState,
    actions: BarsAccountsActions,
) {
    DeleteAccountDialog(
        account = state.accountToDelete,
        onConfirm = actions::onConfirmDeleteAccount,
        onDismiss = actions::onDismissDeleteAccount,
    )
    Column {
        Text(
            text = stringResource(Strings.bars_accounts_title),
            style = MpeixTheme.typography.titleLarge,
            color = MpeixTheme.palette.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(bottom = 16.dp)
                .fillMaxWidth()
        )
        val hasAccounts = !state.accounts.isNullOrEmpty()
        if (!hasAccounts) {
            Text(
                text = stringResource(Strings.bars_accounts_empty),
                style = MpeixTheme.typography.bodyLarge,
                color = MpeixTheme.palette.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }

        Column(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .clip(RoundedCornerShape(12.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (hasAccounts) {
                AccountsBlock(
                    accounts = state.accounts,
                    editMode = state.editMode,
                    onClick = actions::onAccountClick,
                    onClickDelete = actions::onDeleteAccountClick,
                )
            }
            // The buttons stay in composition and animate in and out, so the sheet changes its height smoothly
            AnimatedVisibility(visible = !state.editMode) {
                AddButtonBlock(
                    onClick = actions::onAddAccount,
                )
            }
            AnimatedVisibility(visible = hasAccounts) {
                AnimatedContent(
                    targetState = state.editMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "EditAccountsToggle",
                ) { editMode ->
                    if (editMode) {
                        FinishEditingAccountsBlock(
                            onClick = actions::onFinishEditing,
                        )
                    } else {
                        EditAccountsBlock(
                            onClick = actions::onEditAccounts,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditAccountsBlock(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineText = stringResource(Strings.bars_accounts_edit),
        leadingContent = {
            Icon(Icons.Outlined.Settings)
        },
        modifier = modifier
            .background(MpeixTheme.palette.surfaceContainer)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun FinishEditingAccountsBlock(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineText = stringResource(Strings.bars_accounts_finish_editing),
        leadingContent = {
            Icon(Icons.Outlined.Done)
        },
        modifier = modifier
            .background(MpeixTheme.palette.surfaceContainer)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun AddButtonBlock(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        headlineText = stringResource(Strings.bars_accounts_add),
        leadingContent = {
            Icon(Icons.Default.Add)
        },
        modifier = modifier
            .background(MpeixTheme.palette.surfaceContainer)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun AccountsBlock(
    accounts: List<BarsAccount>,
    onClick: (BarsAccount) -> Unit,
    modifier: Modifier = Modifier,
    editMode: Boolean = false,
    onClickDelete: (BarsAccount) -> Unit = { /* no-op */ },
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MpeixTheme.palette.surfaceContainer),
    ) {
        accounts.fastForEach { account ->
            key(account.id) {
                AccountItem(
                    account = account,
                    onClick = { onClick.invoke(account) },
                    editMode = editMode,
                    onClickDelete = { onClickDelete.invoke(account) },
                )
            }
        }
    }
}

/** Asks before [BarsAccountsActions.onConfirmDeleteAccount]: removing the account wipes all its cached data. */
@Composable
private fun DeleteAccountDialog(
    account: BarsAccount?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dialogState = rememberAlertDialogState(dialogVisible = account != null)
    // Keeps the name in the text while the dialog fades out
    var lastAccount by remember { mutableStateOf(account) }
    LaunchedEffect(account) {
        if (account != null) {
            lastAccount = account
            dialogState.showDialog()
        } else {
            dialogState.hideDialog()
        }
    }
    val name = lastAccount?.shortName.orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        state = dialogState,
        title = stringResource(Strings.bars_accounts_delete_title),
        text = stringResource(Strings.bars_accounts_delete_text, name),
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Strings.bars_accounts_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Strings.bars_accounts_delete_cancel))
            }
        },
    )
}

private object NoOpAccountsActions : BarsAccountsActions {
    override fun onBack() = Unit
    override fun onAddAccount() = Unit
    override fun onAccountClick(account: BarsAccount) = Unit
    override fun onEditAccounts() = Unit
    override fun onFinishEditing() = Unit
    override fun onDeleteAccountClick(account: BarsAccount) = Unit
    override fun onConfirmDeleteAccount() = Unit
    override fun onDismissDeleteAccount() = Unit
}

private val PreviewAccounts = listOf(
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

@Preview
@Composable
private fun NoAccountsPreview() {
    MpeixTheme {
        Box(Modifier.background(MpeixTheme.palette.surface)) {
            BarsAccountsScreen(
                state = BarsAccountsState(),
                actions = NoOpAccountsActions,
            )
        }
    }
}

@Preview
@Composable
private fun AccountsPreview() {
    MpeixTheme {
        Box(Modifier.background(MpeixTheme.palette.surface)) {
            BarsAccountsScreen(
                state = BarsAccountsState(
                    accounts = PreviewAccounts,
                    editMode = false,
                ),
                actions = NoOpAccountsActions,
            )
        }
    }
}

@Composable
@Preview
private fun EditPreview() {
    MpeixTheme {
        Box(Modifier.background(MpeixTheme.palette.surface)) {
            BarsAccountsScreen(
                state = BarsAccountsState(
                    accounts = PreviewAccounts,
                    editMode = true,
                ),
                actions = NoOpAccountsActions,
            )
        }
    }
}
