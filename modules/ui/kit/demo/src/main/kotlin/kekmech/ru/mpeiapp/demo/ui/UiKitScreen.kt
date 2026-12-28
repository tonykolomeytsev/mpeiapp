package kekmech.ru.mpeiapp.demo.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import kekmech.ru.mpeiapp.demo.navigation.LocalNavBackStack
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBar

@Composable
fun UiKitScreen(
    title: String,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val backStack = LocalNavBackStack.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = title,
                navigationIcon = {
                    BackIconButton {
                        backStack.removeLastOrNull()
                    }
                },
                actions = {
                    ToggleThemeActionButton()
                },
            )
        },
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}
