package kekmech.ru.mpeiapp.demo.screens.components.topappbar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kekmech.ru.mpeiapp.demo.navigation.LocalNavBackStack
import kekmech.ru.mpeiapp.demo.navigation.NavScreen
import kekmech.ru.mpeiapp.demo.ui.ToggleThemeActionButton
import kekmech.ru.ui_kit_lists.ListItem
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBar
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBarTitleStyle
import kotlinx.serialization.Serializable

private enum class DemoTitleMode(val label: String) {
    Plain("Plain over scrim"),
    Pill("Floating pill"),
    None("Hidden"),
}

private const val DemoItemsCount = 25
private const val MaxActionsCount = 2

@Serializable
internal object ComponentsTopAppBarNavTarget : NavScreen {

    @Composable
    override fun Content() {
        ComponentsTopAppBarScreen()
    }
}

@Suppress("LongMethod")
@Composable
private fun ComponentsTopAppBarScreen() {
    val backStack = LocalNavBackStack.current
    val listState = rememberLazyListState()
    var titleMode by remember { mutableStateOf(DemoTitleMode.Plain) }
    var isLongTitle by remember { mutableStateOf(false) }
    var actionsCount by remember { mutableIntStateOf(1) }
    var showScrim by remember { mutableStateOf(true) }

    val title = when (titleMode) {
        DemoTitleMode.None -> null
        DemoTitleMode.Plain,
        DemoTitleMode.Pill,
        -> if (isLongTitle) "Длинный заголовок экрана с переносом" else "TopAppBar"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackIconButton {
                        backStack.removeLastOrNull()
                    }
                },
                title = title,
                titleStyle = when (titleMode) {
                    DemoTitleMode.Pill -> TopAppBarTitleStyle.Pill
                    DemoTitleMode.Plain,
                    DemoTitleMode.None,
                    -> TopAppBarTitleStyle.Plain
                },
                actions = if (actionsCount > 0) {
                    {
                        if (actionsCount >= MaxActionsCount) {
                            ActionIconButton(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                onClick = { /* no-op */ },
                            )
                        }
                        ToggleThemeActionButton()
                    }
                } else {
                    null
                },
                isScrolled = listState.canScrollBackward,
                showScrim = showScrim,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = innerPadding,
        ) {
            item(key = "title_mode") {
                ListItem(
                    headlineText = "Title mode",
                    supportingText = titleMode.label,
                    modifier = Modifier.clickable {
                        val entries = DemoTitleMode.entries
                        titleMode = entries[(titleMode.ordinal + 1) % entries.size]
                    },
                )
            }
            item(key = "long_title") {
                ListItem(
                    headlineText = "Long title",
                    supportingText = if (isLongTitle) "Enabled" else "Disabled",
                    modifier = Modifier.clickable { isLongTitle = !isLongTitle },
                )
            }
            item(key = "actions_count") {
                ListItem(
                    headlineText = "Actions count",
                    supportingText = when (actionsCount) {
                        0 -> "0 (hidden)"
                        1 -> "1 (floating circle)"
                        else -> "$actionsCount (floating pill)"
                    },
                    modifier = Modifier.clickable {
                        actionsCount = (actionsCount + 1) % (MaxActionsCount + 1)
                    },
                )
            }
            item(key = "show_scrim") {
                ListItem(
                    headlineText = "Gradient scrim",
                    supportingText = if (showScrim) "Visible (85% -> 0%)" else "Hidden",
                    modifier = Modifier.clickable { showScrim = !showScrim },
                )
            }
            items(DemoItemsCount, key = { "item_$it" }) { index ->
                ListItem(
                    headlineText = "List item ${index + 1}",
                    supportingText = "Scrolls behind the floating top bar and gradient scrim",
                )
            }
        }
    }
}
