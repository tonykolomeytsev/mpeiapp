package kekmech.ru.ui_kit_topappbar.topappbar

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme

/**
 * # TopAppBarScrim
 *
 * Gradient scrim drawn behind the floating [TopAppBar]: stays at 85% surface opacity from the
 * top of the screen down to `windowInsets.top + fadeStartOffset` (typically the vertical center
 * of the toolbar controls), then eases smoothly to 0% at the bottom edge.
 *
 * Keeping 85% across both the status bar and upper half of the bar keeps status bar icons and
 * centered plain titles readable over scrolling content, while the `EaseInOut` curve avoids a
 * visible edge at either end of the fade.
 *
 * The scrim does not consume touches, so content underneath stays interactive.
 *
 * @param modifier the [Modifier] to be applied to this scrim
 * @param palette colors of the top app bar
 * @param windowInsets top insets included before [fadeStartOffset]
 * @param fadeStartOffset distance below [windowInsets] where the fade from 85% to 0% begins
 */
@Composable
public fun TopAppBarScrim(
    modifier: Modifier = Modifier,
    palette: TopAppBarPalette = TopAppBarPalette.Default,
    windowInsets: WindowInsets = WindowInsets(0),
    fadeStartOffset: Dp = 0.dp,
) {
    val color = palette.scrim
    Spacer(
        modifier = modifier.drawWithCache {
            if (size.height <= 0f) {
                onDrawBehind { /* no-op */ }
            } else {
                val maxStartY = (size.height - 1f).coerceAtLeast(0f)
                val startY = (windowInsets.getTop(this) + fadeStartOffset.toPx())
                    .coerceIn(0f, maxStartY)
                val brush = topScrimBrush(color = color, startY = startY)
                onDrawBehind {
                    drawRect(brush)
                }
            }
        },
    )
}

/**
 * Linear gradients have a visible edge where they end, so alpha follows an ease-in-out curve
 * from top (full scrim alpha) to bottom (0f). The transparent end keeps the scrim RGB to avoid
 * gray tints in the middle of the gradient.
 */
internal fun topScrimBrush(color: Color, startY: Float = 0f): Brush {
    val colorStops = Array(ScrimGradientSteps + 1) { step ->
        val fraction = step.toFloat() / ScrimGradientSteps
        val curveInput = 1f - fraction
        fraction to color.copy(alpha = color.alpha * EaseInOut.transform(curveInput))
    }
    return Brush.verticalGradient(
        colorStops = colorStops,
        startY = startY,
        endY = Float.POSITIVE_INFINITY,
    )
}

private const val ScrimGradientSteps = 8

@Composable
@PreviewLightDark
@Suppress("MagicNumber")
private fun TopAppBarScrimPreview() {
    MpeixTheme {
        Box(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .size(width = 360.dp, height = 200.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(5) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(
                                color = MpeixTheme.palette.primary,
                                shape = RoundedCornerShape(8.dp),
                            ),
                    )
                }
            }
            TopAppBar(
                navigationIcon = { BackIconButton(onClick = {}) },
                title = "Настройки",
                isScrolled = true,
            )
        }
    }
}
