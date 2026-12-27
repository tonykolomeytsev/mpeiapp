package kekmech.ru.ui_kit_topappbar.topappbar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role

public class TopAppBarNavigationIconScope internal constructor(
    private val palette: TopAppBarPalette,
    private val form: TopAppBarForm,
) {

    @Composable
    public fun BackIconButton(onClick: () -> Unit) {
        IconButton(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = null,
            onClick = onClick,
        )
    }

    @Composable
    public fun CloseIconButton(onClick: () -> Unit) {
        IconButton(
            imageVector = Icons.Outlined.Close,
            contentDescription = null,
            onClick = onClick,
        )
    }

    @Composable
    public fun IconButton(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        FloatingCircleIconButton(
            onClick = onClick,
            palette = palette,
            form = form,
            modifier = modifier,
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = palette.content,
                modifier = Modifier.size(form.iconSize),
            )
        }
    }

    @Composable
    public fun IconButton(
        painter: Painter,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        FloatingCircleIconButton(
            onClick = onClick,
            palette = palette,
            form = form,
            modifier = modifier,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = palette.content,
                modifier = Modifier.size(form.iconSize),
            )
        }
    }
}

public class TopAppBarActionsScope internal constructor(
    private val palette: TopAppBarPalette,
    private val form: TopAppBarForm,
) {

    @Composable
    public fun CloseIconButton(onClick: () -> Unit) {
        ActionIconButton(
            imageVector = Icons.Outlined.Close,
            contentDescription = null,
            onClick = onClick,
        )
    }

    @Composable
    public fun ActionIconButton(
        imageVector: ImageVector,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        PillActionButton(
            onClick = onClick,
            form = form,
            modifier = modifier,
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = palette.content,
                modifier = Modifier.size(form.iconSize),
            )
        }
    }

    @Composable
    public fun ActionIconButton(
        painter: Painter,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        onClick: () -> Unit,
    ) {
        PillActionButton(
            onClick = onClick,
            form = form,
            modifier = modifier,
        ) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = palette.content,
                modifier = Modifier.size(form.iconSize),
            )
        }
    }
}

@Composable
private fun FloatingCircleIconButton(
    onClick: () -> Unit,
    palette: TopAppBarPalette,
    form: TopAppBarForm,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(form.controlHeight)
            .shadow(
                elevation = form.elevation,
                shape = form.shape,
            )
            .background(
                color = palette.container,
                shape = form.shape,
            )
            .clip(form.shape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

@Composable
private fun PillActionButton(
    onClick: () -> Unit,
    form: TopAppBarForm,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(form.controlHeight)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        content()
    }
}

/**
 * Floating pill container for [TopAppBar] actions: a 48x48 dp circle when hosting a single action,
 * expanding into a capsule for multiple actions, and collapsing to 0x0 when empty.
 */
@Composable
internal fun FloatingActionsPill(
    palette: TopAppBarPalette,
    form: TopAppBarForm,
    modifier: Modifier = Modifier,
    content: @Composable TopAppBarActionsScope.() -> Unit,
) {
    val scope = remember(palette, form) { TopAppBarActionsScope(palette, form) }
    val heightDp = form.controlHeight
    val multiActionHorizontalPaddingDp = form.multiActionHorizontalPadding
    CompositionLocalProvider(LocalContentColor provides palette.content) {
        Layout(
            content = { scope.content() },
            modifier = modifier
                .shadow(
                    elevation = form.elevation,
                    shape = form.shape,
                )
                .background(
                    color = palette.container,
                    shape = form.shape,
                )
                .clip(form.shape),
        ) { measurables, constraints ->
            if (measurables.isEmpty()) {
                return@Layout layout(0, 0) {}
            }
            val heightPx = heightDp.roundToPx()
            val horizontalPaddingPx = if (measurables.size > 1) {
                multiActionHorizontalPaddingDp.roundToPx()
            } else {
                0
            }
            val childConstraints = constraints.copy(
                minWidth = 0,
                minHeight = 0,
                maxHeight = heightPx,
            )
            val placeables = measurables.map { it.measure(childConstraints) }
            val contentWidth = placeables.sumOf { it.width }
            val totalWidth = maxOf(heightPx, contentWidth + horizontalPaddingPx * 2)
                .coerceAtMost(constraints.maxWidth)
            layout(totalWidth, heightPx) {
                var x = (totalWidth - contentWidth) / 2
                placeables.forEach { placeable ->
                    placeable.placeRelative(
                        x = x,
                        y = (heightPx - placeable.height) / 2,
                    )
                    x += placeable.width
                }
            }
        }
    }
}
