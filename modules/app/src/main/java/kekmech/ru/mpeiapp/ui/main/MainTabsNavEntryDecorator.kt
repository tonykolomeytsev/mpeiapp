package kekmech.ru.mpeiapp.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import kekmech.ru.feature_app_settings_api.IsSnowFlakesEnabledFeatureToggle
import kekmech.ru.feature_app_settings_api.data.AppSettingsRepository
import kekmech.ru.lib_navigation.BottomTab
import kekmech.ru.lib_navigation.BottomTabsSwitcher
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.bottomTab
import kekmech.ru.lib_snowfall.Snowfall
import kekmech.ru.lib_snowfall.SnowfallState
import kekmech.ru.mpeiapp.ui.main.icons.AccountCircle
import kekmech.ru.mpeiapp.ui.main.icons.AccountCircleFilled
import kekmech.ru.mpeiapp.ui.main.icons.CalendarToday
import kekmech.ru.mpeiapp.ui.main.icons.CalendarTodayFilled
import kekmech.ru.mpeiapp.ui.main.icons.LocationOn
import kekmech.ru.mpeiapp.ui.main.icons.LocationOnFilled
import kekmech.ru.mpeiapp.ui.main.icons.ModeHeat
import kekmech.ru.mpeiapp.ui.main.icons.ModeHeatFilled
import kekmech.ru.mpeiapp.ui.main.icons.NavigationIcons
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBar
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBarScrim
import kekmech.ru.ui_kit_navigationbar.rail.NavRail
import kekmech.ru.ui_kit_navigationbar.system.SystemNavBarScrim
import kekmech.ru.ui_theme.layout.ContentMaxWidth
import kekmech.ru.ui_theme.layout.LocalBottomNavBarPadding
import kekmech.ru.ui_theme.layout.LocalIsCompactHeight
import kekmech.ru.ui_theme.layout.safeSystemBars
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.koin.compose.koinInject
import kekmech.ru.res_strings.R.string as Strings

// Material 3 adaptive breakpoints: switch from bottom bar to navigation rail on medium/expanded
// width (tablets, landscape phones) or compact height (smaller phones in landscape)
private val RailWidthBreakpoint = ContentMaxWidth
private val CompactHeightBreakpoint = 480.dp

// Space reserved by tab screens when the floating bottom bar overlays their content
private val BottomNavBarPadding = 80.dp

/**
 * Рисует навигацию вокруг корневых экранов табов: плавающий нижний бар в портрете
 * и боковой Navigation Rail слева в ландшафте и на широких экранах.
 *
 * Навигация рисуется внутри экрана, поэтому экраны, открытые поверх таба,
 * перекрывают ее так же, как раньше перекрывали MainFragment.
 */
@Composable
fun rememberMainTabsNavEntryDecorator(): NavEntryDecorator<ScreenKey> {
    val bottomTabsSwitcher = koinInject<BottomTabsSwitcher>()
    val snowFlakesFeatureToggle = koinInject<IsSnowFlakesEnabledFeatureToggle>()
    val appSettingsRepository = koinInject<AppSettingsRepository>()
    // Snow is remembered here, outside of the tab entries, so switching tabs doesn't restart it
    val snowfallState = remember {
        val isSnowEnabled = snowFlakesFeatureToggle.value && appSettingsRepository.getAppSettings().isSnowEnabled
        if (isSnowEnabled) SnowfallState() else null
    }
    return remember(bottomTabsSwitcher, snowfallState) {
        NavEntryDecorator { entry ->
            val selectedTab = entry.bottomTab
            if (selectedTab == null) {
                entry.Content()
            } else {
                MainTabsScaffold(
                    selectedTab = selectedTab,
                    onTabClick = bottomTabsSwitcher::changeTab,
                    snowfallState = snowfallState,
                    content = { entry.Content() },
                )
            }
        }
    }
}

@Composable
internal fun MainTabsScaffold(
    selectedTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    snowfallState: SnowfallState?,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < CompactHeightBreakpoint
        val useNavRail = maxWidth >= RailWidthBreakpoint || isCompactHeight
        CompositionLocalProvider(LocalIsCompactHeight provides isCompactHeight) {
            if (useNavRail) {
                MainTabsRailLayout(
                    selectedTab = selectedTab,
                    onTabClick = onTabClick,
                    content = content,
                )
            } else {
                MainTabsBottomBarLayout(
                    selectedTab = selectedTab,
                    onTabClick = onTabClick,
                    content = content,
                )
            }
        }
        if (snowfallState != null) {
            Snowfall(
                state = snowfallState,
                color = if (isSystemInDarkTheme()) SnowFlakeColorDark else SnowFlakeColorLight,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MainTabsBottomBarLayout(
    selectedTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        // Навигация плавает поверх контента, поэтому экраны табов добавляют отступ снизу
        // из LocalBottomNavBarPadding поверх системной навигации
        CompositionLocalProvider(LocalBottomNavBarPadding provides BottomNavBarPadding) {
            content()
        }
        MainNavigationBar(
            selectedTab = selectedTab,
            onTabClick = onTabClick,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun MainTabsRailLayout(
    selectedTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    content: @Composable () -> Unit,
) {
    val startInsets = WindowInsets.safeSystemBars.only(WindowInsetsSides.Start)
    val scrimInsets = WindowInsets.tappableElement.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
    Row(Modifier.fillMaxSize()) {
        MainNavigationRail(
            selectedTab = selectedTab,
            onTabClick = onTabClick,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .consumeWindowInsets(startInsets),
        ) {
            CompositionLocalProvider(LocalBottomNavBarPadding provides 0.dp) {
                content()
            }
            // In rail mode there is no FloatingNavBarScrim at the bottom, so 3-button system nav
            // on the bottom (tablets) or end edge (phones in landscape) uses the system scrim.
            SystemNavBarScrim(
                modifier = Modifier.fillMaxSize(),
                windowInsets = scrimInsets,
            )
        }
    }
}

private val SnowFlakeColorLight = Color(0xFFBCCCE8)
private val SnowFlakeColorDark = Color.White.copy(alpha = 0.75f)

@Composable
private fun MainNavigationBar(
    selectedTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Скрим растягивается от верха навигации до нижнего края экрана
    Box(modifier.fillMaxWidth()) {
        FloatingNavBarScrim(Modifier.matchParentSize())
        FloatingNavBar(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        ) {
            BottomTab.entries.forEach { tab ->
                Tab(
                    selected = tab == selectedTab,
                    onClick = { onTabClick(tab) },
                    iconSelected = tab.iconSelected,
                    iconUnselected = tab.iconUnselected,
                    label = stringResource(tab.label),
                )
            }
        }
    }
}

@Composable
private fun MainNavigationRail(
    selectedTab: BottomTab,
    onTabClick: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavRail(modifier = modifier) {
        BottomTab.entries.forEach { tab ->
            Tab(
                selected = tab == selectedTab,
                onClick = { onTabClick(tab) },
                iconSelected = tab.iconSelected,
                iconUnselected = tab.iconUnselected,
                label = stringResource(tab.label),
            )
        }
    }
}

private val BottomTab.iconSelected: ImageVector
    get() = when (this) {
        BottomTab.DASHBOARD -> NavigationIcons.ModeHeatFilled
        BottomTab.SCHEDULE -> NavigationIcons.CalendarTodayFilled
        BottomTab.MAP -> NavigationIcons.LocationOnFilled
        BottomTab.PROFILE -> NavigationIcons.AccountCircleFilled
    }

private val BottomTab.iconUnselected: ImageVector
    get() = when (this) {
        BottomTab.DASHBOARD -> NavigationIcons.ModeHeat
        BottomTab.SCHEDULE -> NavigationIcons.CalendarToday
        BottomTab.MAP -> NavigationIcons.LocationOn
        BottomTab.PROFILE -> NavigationIcons.AccountCircle
    }

private val BottomTab.label: Int
    get() = when (this) {
        BottomTab.DASHBOARD -> Strings.navigation_name_dashboard
        BottomTab.SCHEDULE -> Strings.navigation_name_schedule
        BottomTab.MAP -> Strings.navigation_name_map
        BottomTab.PROFILE -> Strings.navigation_name_profile
    }

@PreviewLightDark
@Composable
private fun MainTabsScaffoldPortraitPreview() {
    MpeixTheme {
        MainTabsScaffold(
            selectedTab = BottomTab.DASHBOARD,
            onTabClick = {},
            snowfallState = null,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MpeixTheme.palette.surface),
            )
        }
    }
}

@Preview(device = "spec:width=891dp,height=411dp,dpi=420")
@Composable
private fun MainTabsScaffoldLandscapePreview() {
    MainTabsScaffoldPortraitPreview()
}

@Preview(device = Devices.TABLET)
@Composable
private fun MainTabsScaffoldTabletPreview() {
    MainTabsScaffoldPortraitPreview()
}
