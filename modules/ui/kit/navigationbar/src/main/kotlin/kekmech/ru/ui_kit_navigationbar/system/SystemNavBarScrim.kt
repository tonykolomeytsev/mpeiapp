package kekmech.ru.ui_kit_navigationbar.system

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsEndWidth
import androidx.compose.foundation.layout.windowInsetsStartWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBarPalette
import kekmech.ru.ui_kit_navigationbar.floating.FloatingNavBarScrim
import kekmech.ru.ui_kit_navigationbar.floating.horizontalScrimBrush
import kekmech.ru.ui_kit_navigationbar.floating.scrimBrush
import kekmech.ru.ui_theme.theme.MpeixTheme

/**
 * # SystemNavBarScrim
 *
 * Scrim under the 3-button system navigation bar, so the buttons stay readable over the content
 * scrolled under them. The system bar itself is transparent: the app is drawn edge-to-edge
 * and doesn't let the system draw its own scrim.
 *
 * Supports all 3-button bar placements: bottom (portrait phones and tablets) as well as start/end
 * edges (phones in landscape). The scrim is not drawn at all with gesture navigation because
 * [WindowInsets.tappableElement] is empty there. The color matches [FloatingNavBarScrim].
 *
 * Place the scrim over the screen content filling the container:
 * ```kotlin
 * Box(Modifier.fillMaxSize()) {
 *     content()
 *     SystemNavBarScrim(Modifier.fillMaxSize())
 * }
 * ```
 *
 * The scrim doesn't consume touches.
 *
 * @param modifier the [Modifier] to be applied to this scrim container
 * @param windowInsets tappable insets to cover, defaults to [WindowInsets.tappableElement]. Pass
 * `WindowInsets.tappableElement.only(...)` to exclude edges already covered by another surface
 * (for example, a docked navigation rail on the start edge)
 */
@Composable
public fun SystemNavBarScrim(
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.tappableElement,
) {
    // Tappable element insets are empty with gesture navigation: the gesture area isn't tappable
    Box(modifier = modifier) {
        BottomSystemNavBarScrim(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsBottomHeight(windowInsets),
        )
        SideSystemNavBarScrim(
            isStart = true,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .windowInsetsStartWidth(windowInsets),
        )
        SideSystemNavBarScrim(
            isStart = false,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsEndWidth(windowInsets),
        )
    }
}

@Composable
private fun BottomSystemNavBarScrim(modifier: Modifier = Modifier) {
    val color = FloatingNavBarPalette.Default.scrim
    val fadeHeight = with(LocalDensity.current) { ScrimFadeSize.toPx() }
    val brush = remember(color, fadeHeight) { scrimBrush(color, endY = fadeHeight) }
    Spacer(
        modifier
            .fillMaxWidth()
            .background(brush),
    )
}

@Composable
private fun SideSystemNavBarScrim(
    isStart: Boolean,
    modifier: Modifier = Modifier,
) {
    val color: Color = FloatingNavBarPalette.Default.scrim
    val fadeWidth = with(LocalDensity.current) { ScrimFadeSize.toPx() }
    Spacer(
        modifier
            .fillMaxHeight()
            .drawWithCache {
                if (size.width <= 0f) {
                    onDrawBehind { /* no-op */ }
                } else {
                    val isPhysicalLeft = (layoutDirection == LayoutDirection.Ltr) == isStart
                    val clampedFade = fadeWidth.coerceAtMost(size.width)
                    val brush = if (isPhysicalLeft) {
                        horizontalScrimBrush(
                            color = color,
                            startX = (size.width - clampedFade).coerceAtLeast(0f),
                            endX = size.width,
                            reversed = true,
                        )
                    } else {
                        horizontalScrimBrush(
                            color = color,
                            startX = 0f,
                            endX = clampedFade,
                            reversed = false,
                        )
                    }
                    onDrawBehind { drawRect(brush) }
                }
            },
    )
}

private val ScrimFadeSize = 16.dp

@Composable
@PreviewLightDark
@Suppress("MagicNumber")
private fun SystemNavBarScrimPreview() {
    MpeixTheme {
        Box(
            modifier = Modifier
                .background(MpeixTheme.palette.surface)
                .size(width = 360.dp, height = 160.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) {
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
            // Previews have no system bars, so the scrim gets the height of the 3-button bar
            BottomSystemNavBarScrim(
                Modifier
                    .align(Alignment.BottomCenter)
                    .height(48.dp),
            )
        }
    }
}
