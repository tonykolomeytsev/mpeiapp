package kekmech.ru.feature_bars_auth_impl.presentation.screen.accounts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccount
import kekmech.ru.feature_bars_auth_api.domain.usecase.ResolveProfileToOpenUseCase
import kekmech.ru.feature_bars_auth_impl.navigation.BarsLoginScreenKey
import kekmech.ru.lib_navigation.PopBackStack
import kekmech.ru.lib_navigation.ReplaceScreen
import kekmech.ru.lib_navigation.Router
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

internal interface BarsAccountsActions {
    fun onBack()
    fun onAddAccount()
    fun onAccountClick(account: BarsAccount)
    fun onEditAccounts()
    fun onFinishEditing()
    fun onDeleteAccountClick(account: BarsAccount)
    fun onConfirmDeleteAccount()
    fun onDismissDeleteAccount()
}

@Immutable
internal data class BarsAccountsState(
    /** Null until the first emission from [BarsAuthRepository]. */
    val accounts: List<BarsAccount>? = null,
    val editMode: Boolean = false,
    /** Account waiting for confirmation of deletion. */
    val accountToDelete: BarsAccount? = null,
)

/**
 * Known accounts. A signed-in account becomes the active profile, others and "Add account" open the login screen.
 * In edit mode accounts can be removed together with their cached data.
 */
internal class BarsAccountsViewModel(
    private val authRepository: BarsAuthRepository,
    private val resolveProfileToOpen: ResolveProfileToOpenUseCase,
    private val router: Router,
) : ViewModel(), BarsAccountsActions {

    val state: StateFlow<BarsAccountsState>
        field = MutableStateFlow(BarsAccountsState())

    init {
        authRepository.observeAccounts()
            .onEach { accounts ->
                state.update {
                    it.copy(
                        accounts = accounts,
                        // Nothing left to edit
                        editMode = it.editMode && accounts.isNotEmpty(),
                        accountToDelete = it.accountToDelete?.takeIf { pending ->
                            accounts.any { account -> account.id == pending.id }
                        },
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    override fun onBack() {
        router.executeCommand(PopBackStack())
    }

    override fun onAddAccount() {
        // The login replaces the sheet: back from it leads to the screen under the sheet
        router.executeCommand(ReplaceScreen(BarsLoginScreenKey()))
    }

    override fun onAccountClick(account: BarsAccount) {
        // Null if the account needs login first
        val profileId = resolveProfileToOpen(account)
        if (profileId != null) {
            authRepository.selectProfile(profileId)
            router.executeCommand(PopBackStack())
        } else {
            // Expired session or unfinished login: resumes the live attempt or prefills the username
            router.executeCommand(ReplaceScreen(BarsLoginScreenKey(account.id.value)))
        }
    }

    override fun onEditAccounts() {
        state.update { it.copy(editMode = !it.accounts.isNullOrEmpty()) }
    }

    override fun onFinishEditing() {
        state.update { it.copy(editMode = false, accountToDelete = null) }
    }

    override fun onDeleteAccountClick(account: BarsAccount) {
        state.update { it.copy(accountToDelete = account) }
    }

    override fun onDismissDeleteAccount() {
        state.update { it.copy(accountToDelete = null) }
    }

    override fun onConfirmDeleteAccount() {
        val account = state.value.accountToDelete ?: return
        state.update { it.copy(accountToDelete = null) }
        // The main screen must not keep showing the profile whose cache is being wiped
        if (authRepository.getCurrentProfileId()?.accountId == account.id) {
            authRepository.clearCurrentProfile()
        }
        viewModelScope.launch {
            try {
                authRepository.removeAccount(account.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to remove BARS account")
            }
        }
    }
}
