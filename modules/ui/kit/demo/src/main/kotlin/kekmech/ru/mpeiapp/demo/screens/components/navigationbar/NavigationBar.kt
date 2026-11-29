package kekmech.ru.mpeiapp.demo.screens.components.navigationbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kekmech.ru.mpeiapp.demo.navigation.NavScreen
import kekmech.ru.mpeiapp.demo.ui.UiKitScreen
import kekmech.ru.ui_kit_lists.ListItem
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBar
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBarScrim
import kekmech.ru.ui_kit_navigationbar.rail.NavRail
import kekmech.ru.ui_theme.layout.ContentMaxWidth
import kekmech.ru.ui_theme.layout.safeSystemBars
import kotlinx.serialization.Serializable

private val CompactHeightBreakpoint = 480.dp

private data class DemoTab(
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
    val label: String,
)

private val DemoTabs = listOf(
    DemoTab(Icons.Filled.Home, Icons.Outlined.Home, "Главная"),
    DemoTab(Icons.Filled.DateRange, Icons.Outlined.DateRange, "Расписание"),
    DemoTab(Icons.Filled.LocationOn, Icons.Outlined.LocationOn, "Карта"),
    DemoTab(Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle, "Профиль"),
)

@Serializable
internal object NavigationBarScreenNavTarget : NavScreen {

    @Composable
    override fun Content() {
        NavigationBarScreen()
    }
}

@Suppress("LongMethod", "MagicNumber")
@Composable
private fun NavigationBarScreen() {
    var selectedItemIdx by remember { mutableIntStateOf(0) }
    UiKitScreen(
        title = "Navigation bar",
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Top),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            val useNavRail = maxWidth >= ContentMaxWidth || maxHeight < CompactHeightBreakpoint
            val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues()
            if (useNavRail) {
                val startInsets = WindowInsets.safeSystemBars.only(WindowInsetsSides.Start)
                Row(Modifier.fillMaxSize()) {
                    NavRail(
                        windowInsets = WindowInsets.safeSystemBars.only(
                            WindowInsetsSides.Start + WindowInsetsSides.Bottom,
                        ),
                    ) {
                        DemoTabs.forEachIndexed { index, tab ->
                            Tab(
                                selected = selectedItemIdx == index,
                                onClick = { selectedItemIdx = index },
                                iconSelected = tab.iconSelected,
                                iconUnselected = tab.iconUnselected,
                                label = tab.label,
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .consumeWindowInsets(startInsets),
                        contentPadding = PaddingValues(bottom = navigationBarsPadding.calculateBottomPadding()),
                    ) {
                        items(30) { idx ->
                            ListItem(
                                headlineText = "List item ${idx + 1}",
                                supportingText = "Displayed beside the navigation rail",
                            )
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize()) {
                    // Content to scroll under the navigation bar and its scrim
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = navigationBarsPadding.calculateBottomPadding() + 80.dp),
                    ) {
                        items(30) { idx ->
                            ListItem(
                                headlineText = "List item ${idx + 1}",
                                supportingText = "Scrolls under the navigation bar",
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                    ) {
                        FloatingNavBarScrim(Modifier.matchParentSize())
                        FloatingNavBar(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        ) {
                            DemoTabs.forEachIndexed { index, tab ->
                                Tab(
                                    selected = selectedItemIdx == index,
                                    onClick = { selectedItemIdx = index },
                                    iconSelected = tab.iconSelected,
                                    iconUnselected = tab.iconUnselected,
                                    label = tab.label,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
