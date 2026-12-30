package kekmech.ru.feature_bars_impl.presentation.screen.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kekmech.ru.feature_bars_impl.navigation.BarsDetailsScreenKey
import kekmech.ru.lib_navigation.LocalRouter
import kekmech.ru.lib_navigation.PopBackStack
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun BarsDetailsEntry(key: BarsDetailsScreenKey) {
    val router = LocalRouter.current
    val viewModel = koinViewModel<BarsDetailsViewModel> { parametersOf(key) }
    val discipline by viewModel.discipline.collectAsState()
    BarsDetailsScreen(
        discipline = discipline,
        onBackClick = { router.executeCommand(PopBackStack()) },
    )
}
