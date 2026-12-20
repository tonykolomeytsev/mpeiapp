package kekmech.ru.feature_bars_auth_impl.presentation.screen.login

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginState
import kekmech.ru.feature_bars_auth_api.domain.model.BarsLoginStep
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.AbortedLayout
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.CodeLayout
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.CompletedLayout
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.CredentialsLayout
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.SubaccountsLayout
import kekmech.ru.feature_bars_auth_impl.presentation.screen.login.layout.VerificationMethodsLayout
import kekmech.ru.lib_navigation.HideKeyboardOnPause

/**
 * Login screen. Every step is a separate screen with its own Scaffold.
 * Layouts of the steps are in the `layout` package.
 */
@Composable
internal fun BarsLoginScreen(
    state: BarsLoginState,
    actions: BarsLoginActions,
) {
    HideKeyboardOnPause()
    // On the first step and after the error system back closes the screen as usual,
    // in the middle of the attempt it goes to the previous step
    BackHandler(enabled = state.step !is BarsLoginStep.EnterCredentials && state.step !is BarsLoginStep.Aborted) {
        actions.onBack()
    }

    when (val step = state.step) {
        is BarsLoginStep.EnterCredentials -> CredentialsLayout(step, state, actions)
        is BarsLoginStep.ChooseVerificationMethod -> VerificationMethodsLayout(step, state, actions)
        is BarsLoginStep.EnterCode -> CodeLayout(step, state, actions)
        is BarsLoginStep.ChooseSubaccount -> SubaccountsLayout(step, state, actions)
        is BarsLoginStep.Completed -> CompletedLayout()
        is BarsLoginStep.Aborted -> AbortedLayout(step, actions)
    }
}
