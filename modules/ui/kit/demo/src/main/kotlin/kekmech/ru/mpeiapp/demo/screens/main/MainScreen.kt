package kekmech.ru.mpeiapp.demo.screens.main

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import kekmech.ru.mpeiapp.demo.navigation.LocalNavBackStack
import kekmech.ru.mpeiapp.demo.navigation.NavScreen
import kekmech.ru.mpeiapp.demo.screens.colors.ColorsScreen
import kekmech.ru.mpeiapp.demo.screens.components.ComponentsScreen
import kekmech.ru.mpeiapp.demo.screens.elmslie.ElmDemoScreen
import kekmech.ru.mpeiapp.demo.screens.shimmers.ShimmersScreen
import kekmech.ru.mpeiapp.demo.screens.typography.TypographyScreen
import kekmech.ru.mpeiapp.demo.ui.SectionItem
import kekmech.ru.mpeiapp.demo.ui.ToggleThemeActionButton
import kekmech.ru.ui_kit_topappbar.topappbar.TopAppBar
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
internal object MainScreen : NavScreen {

    @Composable
    override fun Content() {
        MainScreen()
    }
}

@Suppress("LongMethod")
@Composable
private fun MainScreen() {
    val backStack = LocalNavBackStack.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = "MpeiX Ui Kit Demo",
                actions = {
                    ToggleThemeActionButton()
                },
                isScrolled = listState.canScrollBackward,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item("colors") {
                SectionItem(
                    onClick = {
                        backStack.add(ColorsScreen)
                    },
                    name = "Colors",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item("typography") {
                SectionItem(
                    onClick = {
                        backStack.add(TypographyScreen)
                    },
                    name = "Typography",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item("components") {
                SectionItem(
                    onClick = {
                        backStack.add(ComponentsScreen)
                    },
                    name = "Components",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item("elmslie") {
                val randomArgument = remember { Random.nextInt() }
                SectionItem(
                    onClick = {
                        backStack.add(ElmDemoScreen(randomArgument = randomArgument))
                    },
                    name = "ELM Demo (arg = $randomArgument)",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item("shimmers") {
                SectionItem(
                    onClick = {
                        backStack.add(ShimmersScreen)
                    },
                    name = "Shimmers",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
