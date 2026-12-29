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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import kekmech.ru.feature_app_settings_api.IsSnowFlakesEnabledFeatureToggle
import kekmech.ru.feature_app_settings_api.data.AppSettingsRepository
import kekmech.ru.lib_navigation.BottomTab
import kekmech.ru.lib_navigation.BottomTabsSwitcher
import kekmech.ru.lib_navigation.ScreenKey
import kekmech.ru.lib_navigation.TabScreenKey
import kekmech.ru.lib_navigation.bottomTab
import kekmech.ru.lib_navigation.decorator.PredictiveBackScrimContainer
import kekmech.ru.lib_navigation.screenKey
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

private data object MainTabsSceneKey

// Map embeds a native GoogleMap MapView (SurfaceView/GPU resources) and re-reads its map type
// setting on open, so it mounts only while active; Compose-only tabs stay warm across switches.
private val BottomTab.keepAliveWhenInactive: Boolean
    get() = this != BottomTab.MAP

/**
 * Combines all root tab entries into a single persistent [Scene] keyed by [MainTabsSceneKey].
 *
 * While a tab is on top of the back stack, keeping one scene key across tab switches avoids
 * tearing down and recreating [MainTabsScaffold], [FloatingNavBar], [Snowfall], and visited tab
 * compositions, and eliminates `NavDisplay`'s extra transition frame between tabs. Pushing a
 * full-screen destination removes [MainTabsScene] until popped, after which the active tab's
 * saveable state is restored via [SaveableStateHolder] and other tabs initialize lazily again.
 */
@Composable
fun rememberMainTabsSceneStrategy(
    backStack: List<ScreenKey>,
    entryProvider: (ScreenKey) -> NavEntry<ScreenKey>,
    saveableStateHolder: SaveableStateHolder,
    canDrawScrim: () -> Boolean,
): SceneStrategy<ScreenKey> {
    val bottomTabsSwitcher = koinInject<BottomTabsSwitcher>()
    val snowFlakesFeatureToggle = koinInject<IsSnowFlakesEnabledFeatureToggle>()
    val appSettingsRepository = koinInject<AppSettingsRepository>()
    // Snow is remembered here, outside of the scene, so pushing screens over tabs doesn't restart it
    val snowfallState = remember {
        val isSnowEnabled = snowFlakesFeatureToggle.value && appSettingsRepository.getAppSettings().isSnowEnabled
        if (isSnowEnabled) SnowfallState() else null
    }
    val currentCanDrawScrim by rememberUpdatedState(canDrawScrim)
    return remember(backStack, entryProvider, saveableStateHolder, bottomTabsSwitcher, snowfallState) {
        MainTabsSceneStrategy(
            backStack = backStack,
            entryProvider = entryProvider,
            saveableStateHolder = saveableStateHolder,
            bottomTabsSwitcher = bottomTabsSwitcher,
            snowfallState = snowfallState,
            canDrawScrim = { currentCanDrawScrim() },
        )
    }
}

private class MainTabsSceneStrategy(
    private val backStack: List<ScreenKey>,
    private val entryProvider: (ScreenKey) -> NavEntry<ScreenKey>,
    private val saveableStateHolder: SaveableStateHolder,
    private val bottomTabsSwitcher: BottomTabsSwitcher,
    private val snowfallState: SnowfallState?,
    private val canDrawScrim: () -> Boolean,
) : SceneStrategy<ScreenKey> {

    private val sceneContent: @Composable () -> Unit = {
        val selectedTab =
            (backStack.lastOrNull { it is TabScreenKey } as? TabScreenKey)?.tab
                ?: BottomTab.DASHBOARD
        PredictiveBackScrimContainer(canDrawScrim = canDrawScrim) {
            MainTabsScaffold(
                selectedTab = selectedTab,
                onTabClick = bottomTabsSwitcher::changeTab,
                snowfallState = snowfallState,
            ) {
                MainTabsHost(
                    selectedTab = selectedTab,
                    entryProvider = entryProvider,
                    saveableStateHolder = saveableStateHolder,
                )
            }
        }
    }

    override fun SceneStrategyScope<ScreenKey>.calculateScene(
        entries: List<NavEntry<ScreenKey>>,
    ): Scene<ScreenKey>? {
        val lastEntry = entries.lastOrNull() ?: return null
        if (lastEntry.bottomTab == null) return null
        return MainTabsScene(
            entries = listOf(lastEntry),
            previousEntries = entries.dropLast(1),
            content = sceneContent,
        )
    }
}

private class MainTabsScene(
    override val entries: List<NavEntry<ScreenKey>>,
    override val previousEntries: List<NavEntry<ScreenKey>>,
    override val content: @Composable () -> Unit,
) : Scene<ScreenKey> {

    override val key: Any = MainTabsSceneKey

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MainTabsScene) return false
        return key == other.key &&
            entries == other.entries &&
            previousEntries == other.previousEntries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entries.hashCode()
        result = 31 * result + previousEntries.hashCode()
        return result
    }
}

/**
 * Keeps visited Compose-only tabs warm in composition while [MainTabsScene] is active, measuring,
 * placing, and drawing only [selectedTab]. Inactive tabs are unplaced (zero layout/draw/hit-test
 * work), hidden from accessibility/semantics, and capped at [Lifecycle.State.CREATED] so
 * `repeatOnLifecycle(STARTED)` collectors (such as BARS `UpdatedAt`) and analytics pause cleanly.
 *
 * Tabs are invoked directly from [entryProvider] instead of `NavDisplay`'s decorated entries so
 * inactive tabs can stay composed after leaving the back stack:
 * - ELM stores are deliberately scoped to the Activity (`viewModelStoreOwner = activity`) so tab
 *   state survives tab switches and pushed screens.
 * - `LocalResultEventBus` is hoisted in `App` so tabs and pushed screens share one bus.
 * - Saveable state and per-tab lifecycle are supplied here; tab scrims live in [MainTabsScaffold].
 */
@Composable
private fun MainTabsHost(
    selectedTab: BottomTab,
    entryProvider: (ScreenKey) -> NavEntry<ScreenKey>,
    saveableStateHolder: SaveableStateHolder,
) {
    val keptTabs = remember { LinkedHashSet<BottomTab>() }
    SideEffect {
        if (selectedTab.keepAliveWhenInactive) {
            keptTabs.add(selectedTab)
        }
    }
    val renderedTabs = buildList(keptTabs.size + 1) {
        addAll(keptTabs)
        if (selectedTab !in keptTabs) add(selectedTab)
    }
    val measurePolicy = remember(selectedTab) {
        MeasurePolicy { measurables, constraints ->
            val activePlaceable = measurables
                .firstOrNull { it.layoutId == selectedTab }
                ?.measure(constraints)
            layout(constraints.maxWidth, constraints.maxHeight) {
                activePlaceable?.place(0, 0)
            }
        }
    }
    Layout(
        content = {
            renderedTabs.forEach { tab ->
                key(tab) {
                    val isSelected = tab == selectedTab
                    val tabLifecycleOwner = rememberLifecycleOwner(
                        maxLifecycle = if (isSelected) Lifecycle.State.RESUMED else Lifecycle.State.CREATED,
                    )
                    val tabEntry = remember(tab, entryProvider) { entryProvider(tab.screenKey) }
                    val boxModifier = Modifier
                        .layoutId(tab)
                        .fillMaxSize()
                        .then(
                            if (isSelected) {
                                Modifier
                            } else {
                                Modifier.clearAndSetSemantics { hideFromAccessibility() }
                            },
                        )
                    CompositionLocalProvider(LocalLifecycleOwner provides tabLifecycleOwner) {
                        saveableStateHolder.SaveableStateProvider(tab) {
                            Box(boxModifier) {
                                tabEntry.Content()
                            }
                        }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
        measurePolicy = measurePolicy,
    )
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
