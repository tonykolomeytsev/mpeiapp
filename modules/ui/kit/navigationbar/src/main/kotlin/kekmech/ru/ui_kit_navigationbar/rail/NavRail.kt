package kekmech.ru.ui_kit_navigationbar.rail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.layout.safeSystemBars
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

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
                .selectableGroup()
                .semantics { isTraversalGroup = true },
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
     * Follows M3 `NavigationRailItem` behavior: the whole tab is clickable, while the ripple is drawn
     * only inside the indicator pill, and the indicator fades in and expands from the center when selected.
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
        val palette = palette
        val interactionSource = remember { MutableInteractionSource() }
        val indicatorInteractionSource = remember(interactionSource) {
            IndicatorInteractionSource(interactionSource)
        }
        val indicatorAlpha = animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = IndicatorAlphaAnimationSpec,
            label = "NavRailTabIndicatorAlpha",
        )
        val indicatorWidthFraction = animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = IndicatorWidthAnimationSpec,
            label = "NavRailTabIndicatorWidth",
        )
        val contentColor by animateColorAsState(
            targetValue = if (selected) palette.selectedContent else palette.unselectedContent,
            label = "NavRailTabContent",
        )
        Column(
            modifier = modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = interactionSource,
                    indication = null,
                )
                .onPlaced { indicatorInteractionSource.tabCoordinates = it }
                .padding(form.tabContentPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(width = form.indicatorWidth, height = form.indicatorHeight)
                    .onPlaced { indicatorInteractionSource.indicatorCoordinates = it },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .layout { measurable, constraints ->
                            // Spring may undershoot below zero when the indicator collapses
                            val fraction = indicatorWidthFraction.value.coerceAtLeast(0f)
                            val width = (constraints.maxWidth * fraction).roundToInt()
                            val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.placeRelative((constraints.maxWidth - width) / 2, 0)
                            }
                        }
                        .graphicsLayer { alpha = indicatorAlpha.value }
                        .background(color = palette.selectedTabBackground, shape = form.indicatorShape),
                )
                // Ripple always takes the full indicator size, so it doesn't follow the width animation
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(form.indicatorShape)
                        .indication(indicatorInteractionSource, LocalIndication.current),
                )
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

// M3 standard motion scheme: DefaultEffects for the indicator alpha, FastSpatial for its width
private val IndicatorAlphaAnimationSpec = spring<Float>(dampingRatio = 1f, stiffness = 1600f)
private val IndicatorWidthAnimationSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 1400f)

/**
 * Re-maps presses from the coordinates of the whole tab into the coordinates of the indicator,
 * so the ripple drawn inside the indicator starts under the finger.
 *
 * Same idea as M3 internal `MappedInteractionSource`, but the offset is taken from the actual layout.
 */
private class IndicatorInteractionSource(
    tabInteractionSource: InteractionSource,
) : InteractionSource {

    var tabCoordinates: LayoutCoordinates? = null
    var indicatorCoordinates: LayoutCoordinates? = null

    private val mappedPresses = mutableMapOf<PressInteraction.Press, PressInteraction.Press>()

    override val interactions: Flow<Interaction> = tabInteractionSource.interactions.map { interaction ->
        when (interaction) {
            is PressInteraction.Press -> mapPress(interaction).also { mappedPresses[interaction] = it }
            is PressInteraction.Release -> mappedPresses.remove(interaction.press)
                ?.let(PressInteraction::Release)
                ?: interaction
            is PressInteraction.Cancel -> mappedPresses.remove(interaction.press)
                ?.let(PressInteraction::Cancel)
                ?: interaction
            else -> interaction
        }
    }

    private fun mapPress(press: PressInteraction.Press): PressInteraction.Press {
        val tab = tabCoordinates?.takeIf { it.isAttached } ?: return press
        val indicator = indicatorCoordinates?.takeIf { it.isAttached } ?: return press
        return PressInteraction.Press(indicator.localPositionOf(tab, press.pressPosition))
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
