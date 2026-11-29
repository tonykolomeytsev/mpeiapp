package kekmech.ru.ui_kit_navigationbar.rail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.layout.safeSystemBars
import kekmech.ru.ui_theme.theme.MpeixTheme

/**
 * # NavRail
 *
 * Material 3 docked full-height navigation rail for landscape and wide screens.
 * Sits on the start edge of the screen with vertically centered destinations and
 * a pill-shaped active indicator around the selected icon.
 *
 * The background extends edge-to-edge behind system bars and display cutouts on the start edge,
 * while the destinations stay clear of [windowInsets].
 *
 * @param modifier the [Modifier] to be applied to this navigation rail
 * @param palette colors of the navigation rail
 * @param form shapes and sizes of the navigation rail
 * @param windowInsets insets applied inside the rail container so destinations stay clear of system bars and cutouts
 * @param content the destinations of this navigation rail, typically 3-5 [NavRailScope.Tab]s
 */
@Composable
public fun NavRail(
    modifier: Modifier = Modifier,
    palette: NavRailPalette = NavRailPalette.Default,
    form: NavRailForm = NavRailForm.Default,
    windowInsets: WindowInsets = WindowInsets.safeSystemBars.only(
        WindowInsetsSides.Start + WindowInsetsSides.Vertical,
    ),
    content: @Composable NavRailScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(windowInsets)
                .width(form.width)
                .verticalScroll(rememberScrollState())
                .padding(form.contentPadding)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(form.tabSpacing, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val scope = remember(this, palette, form) { NavRailScope(this, palette, form) }
            scope.content()
        }
        VerticalDivider(
            thickness = form.dividerThickness,
            color = palette.divider,
        )
    }
}

public class NavRailScope internal constructor(
    columnScope: ColumnScope,
    private val palette: NavRailPalette,
    private val form: NavRailForm,
) : ColumnScope by columnScope {

    /**
     * Destination tab of the [NavRail].
     *
     * @param selected whether this tab is selected
     * @param onClick called when this tab is clicked
     * @param iconSelected icon displayed when the tab is selected
     * @param iconUnselected icon displayed when the tab is not selected
     * @param label text label for this tab
     * @param modifier the [Modifier] to be applied to this tab
     */
    @Composable
    public fun Tab(
        selected: Boolean,
        onClick: () -> Unit,
        iconSelected: ImageVector,
        iconUnselected: ImageVector,
        label: String,
        modifier: Modifier = Modifier,
    ) {
        val form = form
        val indicatorColor by animateColorAsState(
            targetValue = if (selected) palette.selectedTabBackground else palette.background.copy(alpha = 0f),
            label = "NavRailTabIndicator",
        )
        val contentColor by animateColorAsState(
            targetValue = if (selected) palette.selectedContent else palette.unselectedContent,
            label = "NavRailTabContent",
        )
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(form.tabShape)
                .clickable(
                    role = Role.Tab,
                    onClick = onClick,
                )
                .semantics { this.selected = selected }
                .padding(form.tabContentPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(width = form.indicatorWidth, height = form.indicatorHeight)
                    .background(color = indicatorColor, shape = form.indicatorShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selected) iconSelected else iconUnselected,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(form.iconSize),
                )
            }
            Spacer(Modifier.height(form.iconLabelSpacing))
            Text(
                text = label,
                color = contentColor,
                style = form.labelTextStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@PreviewLightDark
@Suppress("MagicNumber")
private fun NavRailPreview() {
    MpeixTheme {
        Box(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .height(360.dp),
        ) {
            var selectedItemIdx by remember { mutableIntStateOf(0) }
            NavRail {
                Tab(
                    selected = selectedItemIdx == 0,
                    onClick = { selectedItemIdx = 0 },
                    iconSelected = Icons.Filled.Home,
                    iconUnselected = Icons.Outlined.Home,
                    label = "Главная",
                )
                Tab(
                    selected = selectedItemIdx == 1,
                    onClick = { selectedItemIdx = 1 },
                    iconSelected = Icons.Filled.DateRange,
                    iconUnselected = Icons.Outlined.DateRange,
                    label = "Расписание",
                )
                Tab(
                    selected = selectedItemIdx == 2,
                    onClick = { selectedItemIdx = 2 },
                    iconSelected = Icons.Filled.LocationOn,
                    iconUnselected = Icons.Outlined.LocationOn,
                    label = "Карта",
                )
                Tab(
                    selected = selectedItemIdx == 3,
                    onClick = { selectedItemIdx = 3 },
                    iconSelected = Icons.Filled.AccountCircle,
                    iconUnselected = Icons.Outlined.AccountCircle,
                    label = "Профиль",
                )
            }
        }
    }
}
