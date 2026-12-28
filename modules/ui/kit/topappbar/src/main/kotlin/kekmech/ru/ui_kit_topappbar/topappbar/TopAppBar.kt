package kekmech.ru.ui_kit_topappbar.topappbar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.layout.LocalIsCompactHeight
import kekmech.ru.ui_theme.layout.safeSystemBars
import kekmech.ru.ui_theme.theme.MpeixTheme

public enum class TopAppBarTitleStyle {
    /** Plain text drawn directly over the gradient scrim without a pill container. */
    Plain,

    /** Text wrapped in a floating pill container matching the navigation and action controls. */
    Pill,
}

private enum class TopAppBarSlot {
    NavigationIcon,
    Title,
    Actions,
}

/**
 * # TopAppBar
 *
 * iOS / Gemini / Samsung One UI–style floating top toolbar:
 * - Optional floating circular navigation button (48x48 dp) on the start edge
 * - Optional centered title as plain text over the gradient scrim or inside a floating pill
 * - Optional floating actions container (circle for 1 action, pill for 2+ actions) on the end edge
 * - Top-to-bottom 85% → 0% gradient scrim underneath ([TopAppBarScrim])
 *
 * At rest (`isScrolled = false`), pill controls blend into the screen surface with no elevation.
 * When content scrolls behind the bar (`isScrolled = true`), controls smoothly animate to the
 * floating container color and drop shadow.
 *
 * The bar spans full width (iPadOS-like behavior on wide screens) and does not consume touches
 * in the empty areas between controls, so scrolled content underneath remains interactive.
 *
 * Usage:
 * ```kotlin
 * val listState = rememberLazyListState()
 * TopAppBar(
 *     navigationIcon = { BackIconButton(onClick = onBack) },
 *     title = "Настройки",
 *     isScrolled = listState.canScrollBackward,
 *     actions = {
 *         ActionIconButton(
 *             imageVector = Icons.Outlined.Search,
 *             contentDescription = "Search",
 *             onClick = onSearch,
 *         )
 *     },
 * )
 * ```
 */
@Composable
public fun TopAppBar(
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable TopAppBarNavigationIconScope.() -> Unit)? = null,
    title: String? = null,
    titleStyle: TopAppBarTitleStyle = TopAppBarTitleStyle.Plain,
    actions: (@Composable TopAppBarActionsScope.() -> Unit)? = null,
    isScrolled: Boolean = false,
    showScrim: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.safeSystemBars
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
    palette: TopAppBarPalette = TopAppBarPalette.Default,
    form: TopAppBarForm = TopAppBarForm.Default,
) {
    val topPadding = if (LocalIsCompactHeight.current) form.compactTopPadding else form.topPadding
    val containerColor = animateColorAsState(
        targetValue = if (isScrolled) palette.scrolledContainer else palette.container,
        animationSpec = ContainerColorAnimationSpec,
        label = "TopAppBarContainerColor",
    )
    val elevation = animateDpAsState(
        targetValue = if (isScrolled) form.scrolledElevation else form.elevation,
        animationSpec = ElevationAnimationSpec,
        label = "TopAppBarElevation",
    )
    val appearance = remember(containerColor, elevation) {
        TopAppBarContainerAppearance(
            containerColor = containerColor,
            elevation = elevation,
        )
    }
    val navigationScope = remember(palette, form, appearance) {
        TopAppBarNavigationIconScope(palette, form, appearance)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (showScrim) {
            TopAppBarScrim(
                modifier = Modifier.matchParentSize(),
                palette = palette,
                windowInsets = windowInsets,
                fadeStartOffset = topPadding + form.controlHeight / 2,
            )
        }
        TopAppBarRow(
            form = form,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .padding(
                    start = form.horizontalPadding,
                    end = form.horizontalPadding,
                    top = topPadding,
                    bottom = form.bottomPadding,
                ),
        ) {
            if (navigationIcon != null) {
                Box(Modifier.layoutId(TopAppBarSlot.NavigationIcon)) {
                    navigationScope.navigationIcon()
                }
            }
            if (title != null) {
                TopAppBarTitle(
                    title = title,
                    titleStyle = titleStyle,
                    palette = palette,
                    form = form,
                    appearance = appearance,
                    modifier = Modifier.layoutId(TopAppBarSlot.Title),
                )
            }
            if (actions != null) {
                FloatingActionsPill(
                    palette = palette,
                    form = form,
                    appearance = appearance,
                    modifier = Modifier.layoutId(TopAppBarSlot.Actions),
                    content = actions,
                )
            }
        }
    }
}

/**
 * Places [TopAppBarSlot.NavigationIcon] at start, [TopAppBarSlot.Actions] at end, and centers
 * [TopAppBarSlot.Title] horizontally across the full bar width — shifting smoothly within the
 * remaining gap between buttons and ellipsizing only when the title would otherwise collide.
 */
@Composable
private fun TopAppBarRow(
    form: TopAppBarForm,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val controlHeightDp = form.controlHeight
    val slotSpacingDp = form.slotSpacing
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val minHeightPx = controlHeightDp.roundToPx()
        val spacingPx = slotSpacingDp.roundToPx()
        val relaxed = constraints.copy(minWidth = 0, minHeight = 0)

        val navPlaceable = measurables
            .firstOrNull { it.layoutId == TopAppBarSlot.NavigationIcon }
            ?.measure(relaxed)
        val navWidth = navPlaceable?.width ?: 0

        val actionsMaxWidth = (totalWidth - navWidth - if (navWidth > 0) spacingPx else 0)
            .coerceAtLeast(0)
        val actionsPlaceable = measurables
            .firstOrNull { it.layoutId == TopAppBarSlot.Actions }
            ?.measure(relaxed.copy(maxWidth = actionsMaxWidth))
        val actionsWidth = actionsPlaceable?.width ?: 0

        val leftBound = if (navWidth > 0) navWidth + spacingPx else 0
        val rightBound = (totalWidth - if (actionsWidth > 0) actionsWidth + spacingPx else 0)
            .coerceAtLeast(leftBound)
        val titleMaxWidth = (rightBound - leftBound).coerceAtLeast(0)

        val titlePlaceable = measurables
            .firstOrNull { it.layoutId == TopAppBarSlot.Title }
            ?.measure(relaxed.copy(maxWidth = titleMaxWidth))
        val titleWidth = titlePlaceable?.width ?: 0

        val height = maxOf(
            minHeightPx,
            navPlaceable?.height ?: 0,
            titlePlaceable?.height ?: 0,
            actionsPlaceable?.height ?: 0,
        )

        layout(totalWidth, height) {
            navPlaceable?.placeRelative(
                x = 0,
                y = (height - navPlaceable.height) / 2,
            )
            actionsPlaceable?.placeRelative(
                x = totalWidth - actionsWidth,
                y = (height - actionsPlaceable.height) / 2,
            )
            titlePlaceable?.let { placedTitle ->
                val centeredX = (totalWidth - titleWidth) / 2
                val maxTitleX = (rightBound - titleWidth).coerceAtLeast(leftBound)
                val titleX = centeredX.coerceIn(leftBound, maxTitleX)
                placedTitle.placeRelative(
                    x = titleX,
                    y = (height - placedTitle.height) / 2,
                )
            }
        }
    }
}

@Stable
internal class TopAppBarContainerAppearance(
    val containerColor: State<Color>,
    val elevation: State<Dp>,
)

/**
 * Draws a clipped pill/circle background and shadow whose color and elevation animate in the
 * graphics/draw phases without recomposing [TopAppBar] slots.
 */
internal fun Modifier.floatingTopAppBarSurface(
    appearance: TopAppBarContainerAppearance,
    shape: Shape,
): Modifier = this
    .graphicsLayer {
        shadowElevation = appearance.elevation.value.toPx().coerceAtLeast(0f)
        this.shape = shape
        clip = true
    }
    .drawBehind {
        drawRect(color = appearance.containerColor.value)
    }

private val ContainerColorAnimationSpec = spring<Color>(stiffness = Spring.StiffnessMediumLow)
private val ElevationAnimationSpec = spring<Dp>(stiffness = Spring.StiffnessMediumLow)

@Composable
private fun TopAppBarTitle(
    title: String,
    titleStyle: TopAppBarTitleStyle,
    palette: TopAppBarPalette,
    form: TopAppBarForm,
    appearance: TopAppBarContainerAppearance,
    modifier: Modifier = Modifier,
) {
    when (titleStyle) {
        TopAppBarTitleStyle.Plain -> Text(
            text = title,
            style = form.plainTitleTextStyle,
            color = palette.content,
            // Single-line bar; long titles (e.g. a teacher's full name) truncate with "…"
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )

        TopAppBarTitleStyle.Pill -> Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .height(form.controlHeight)
                .floatingTopAppBarSurface(
                    appearance = appearance,
                    shape = form.shape,
                )
                .padding(horizontal = form.titlePillHorizontalPadding),
        ) {
            Text(
                text = title,
                style = form.pillTitleTextStyle,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@PreviewLightDark
private fun TopAppBarVariantsPreview() {
    MpeixTheme {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Настройки (вверху)",
                isScrolled = false,
            )
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Настройки (прокручено)",
                isScrolled = true,
            )
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Быстрый просмотр",
                titleStyle = TopAppBarTitleStyle.Pill,
                isScrolled = true,
            )
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Все заметки",
                isScrolled = true,
                actions = {
                    ActionIconButton(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        onClick = {},
                    )
                },
            )
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Длинный заголовок экрана в пилюле",
                titleStyle = TopAppBarTitleStyle.Pill,
                isScrolled = true,
                actions = {
                    ActionIconButton(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        onClick = {},
                    )
                    ActionIconButton(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = null,
                        onClick = {},
                    )
                },
            )
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                isScrolled = false,
                actions = { CloseIconButton(onClick = {}) },
            )
        }
    }
}
