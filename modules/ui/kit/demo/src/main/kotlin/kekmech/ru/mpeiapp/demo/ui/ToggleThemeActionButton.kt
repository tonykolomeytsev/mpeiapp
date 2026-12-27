package kekmech.ru.mpeiapp.demo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import kekmech.ru.mpeiapp.demo.R
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBarActionsScope

@Composable
fun TopAppBarActionsScope.ToggleThemeActionButton() {
    val themeController = LocalUiKitThemeController.current
    ActionIconButton(
        painter = if (themeController.darkThemeEnabled()) {
            painterResource(R.drawable.ic_light_mode_24)
        } else {
            painterResource(R.drawable.ic_dark_mode_24)
        },
        contentDescription = null,
        onClick = { themeController.toggleDarkTheme() },
    )
}
