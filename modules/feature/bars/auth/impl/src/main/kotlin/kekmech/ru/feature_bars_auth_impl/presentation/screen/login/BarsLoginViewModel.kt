package kekmech.ru.feature_bars_auth_impl.presentation.screen.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kekmech.ru.feature_bars_auth_api.data.repository.BarsAuthRepository
import kekmech.ru.feature_bars_auth_api.domain.model.BarsAccountId
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginError
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginStep
import kekmech.ru.feature_bars_auth_api.domain.model.BarsSubaccountId
import kekmech.ru.feature_bars_auth_api.domain.model.VerificationMethodId
import kekmech.ru.feature_bars_auth_api.domain.session.BarsLoginSession
import kekmech.ru.feature_bars_auth_impl.navigation.BarsLoginScreenKey
import kekmech.ru.feature_bars_auth_impl.navigation.CloseBarsLogin
import kekmech.ru.lib_navigation.PopBackStack
import kekmech.ru.lib_navigation.Router
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val SUCCESS_DISPLAY_MILLIS = 2000L

/** Wrong codes allowed in one attempt. The site shows no limit, so the app sets one. */
internal const val MAX_CODE_ATTEMPTS = 3

internal interface BarsLoginActions {
    /** Back arrow and system back: the previous step, or closes the screen on the first one. */
    fun onBack()

    /** Closes the screen from any step. The session stays alive, so the account can resume it. */
    fun onClose()

    /** Starts the attempt again after [BarsLoginStep.Aborted]. */
    fun onRetry()
    fun onSubmitCredentials(username: String, password: String)
    fun onChooseVerificationMethod(id: VerificationMethodId)
    fun onSubmitCode(code: String)
    fun onResendCode()
    fun onChooseSubaccount(id: BarsSubaccountId)
}

/**
 * Login screen backed by [BarsLoginSession].
 *
 * The session is not cancelled when the screen is closed mid-flow: `resumeLogin` returns the live attempt
 * for ~3 minutes, so the user can leave while waiting for the code and come back from the account list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class BarsLoginViewModel(
    private val key: BarsLoginScreenKey,
    private val authRepository: BarsAuthRepository,
    private val router: Router,
) : ViewModel(), BarsLoginActions {

    private val session = MutableStateFlow(newSession())
    private var completionJob: Job? = null

    /** Wrong codes in the current attempt. At [MAX_CODE_ATTEMPTS] the session is cancelled. */
    private val wrongCodes = MutableStateFlow(0)

    val state: StateFlow<BarsLoginState> = combine(session.flatMapLatest { it.state }, wrongCodes) { login, wrong ->
        if (wrong >= MAX_CODE_ATTEMPTS) TOO_MANY_CODES else login
    }.stateIn(viewModelScope, SharingStarted.Eagerly, session.value.state.value)

    init {
        watchCompletion(session.value)
    }

    override fun onBack() {
        val currentSession = session.value
        val currentState = state.value
        when (currentState.step) {
            is BarsLoginStep.EnterCredentials,
            is BarsLoginStep.Aborted -> router.executeCommand(PopBackStack())

            is BarsLoginStep.Completed -> Unit
            else -> if (!currentState.isWorking) viewModelScope.launch { currentSession.back() }
        }
    }

    override fun onClose() {
        router.executeCommand(PopBackStack())
    }

    override fun onRetry() {
        session.value.cancel()
        wrongCodes.value = 0
        session.value = newSession().also(::watchCompletion)
    }

    override fun onSubmitCredentials(username: String, password: String) =
        act { submitCredentials(username.trim(), password) }

    override fun onChooseVerificationMethod(id: VerificationMethodId) = act { chooseVerificationMethod(id) }

    override fun onSubmitCode(code: String) = act {
        val before = this.state.value
        if (before.isWorking || before.step !is BarsLoginStep.EnterCode) return@act
        if (wrongCodes.value >= MAX_CODE_ATTEMPTS) return@act
        submitCode(code.trim())
        val after = this.state.value
        if (after.error == BarsLoginError.InvalidCode) {
            wrongCodes.update { it + 1 }
            if (wrongCodes.value >= MAX_CODE_ATTEMPTS) this.cancel()
        }
    }

    override fun onResendCode() = act { resendCode() }

    override fun onChooseSubaccount(id: BarsSubaccountId) = act { chooseSubaccount(id) }

    override fun onCleared() {
        // Nothing to keep on the first step and after a terminal error
        when (state.value.step) {
            is BarsLoginStep.EnterCredentials,
            is BarsLoginStep.Aborted -> session.value.cancel()

            else -> Unit
        }
    }

    private fun newSession(): BarsLoginSession =
        key.accountId
            ?.let { authRepository.resumeLogin(BarsAccountId(it)) }
            ?: authRepository.startLogin()

    private fun watchCompletion(session: BarsLoginSession) {
        completionJob?.cancel()
        completionJob = viewModelScope.launch {
            val completed = session.state
                .map { it.step }
                .filterIsInstance<BarsLoginStep.Completed>()
                .first()
            authRepository.selectProfile(completed.profileId)
            delay(SUCCESS_DISPLAY_MILLIS.milliseconds)
            router.executeCommand(CloseBarsLogin())
        }
    }

    private fun act(action: suspend BarsLoginSession.() -> Unit) {
        val currentSession = session.value
        viewModelScope.launch { currentSession.action() }
    }

    private companion object {
        val TOO_MANY_CODES = BarsLoginState(
            step = BarsLoginStep.Aborted(BarsLoginError.TooManyCodeAttempts),
            isWorking = false,
            error = null,
        )
    }
}
