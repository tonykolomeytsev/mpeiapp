package kekmech.ru.ui_kit_navigationbar.rail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme

@Immutable
public sealed class NavRailForm {

    internal abstract val width: Dp @Composable @ReadOnlyComposable get
    internal abstract val dividerThickness: Dp @Composable @ReadOnlyComposable get
    internal abstract val indicatorWidth: Dp @Composable @ReadOnlyComposable get
    internal abstract val indicatorHeight: Dp @Composable @ReadOnlyComposable get
    internal abstract val indicatorShape: Shape @Composable @ReadOnlyComposable get
    internal abstract val tabShape: Shape @Composable @ReadOnlyComposable get
    internal abstract val contentPadding: PaddingValues @Composable @ReadOnlyComposable get
    internal abstract val tabContentPadding: PaddingValues @Composable @ReadOnlyComposable get
    internal abstract val tabSpacing: Dp @Composable @ReadOnlyComposable get
    internal abstract val iconLabelSpacing: Dp @Composable @ReadOnlyComposable get
    internal abstract val iconSize: Dp @Composable @ReadOnlyComposable get
    internal abstract val labelTextStyle: TextStyle @Composable @ReadOnlyComposable get

    public data object Default : NavRailForm() {
        override val width: Dp @Composable @ReadOnlyComposable get() = 80.dp
        override val dividerThickness: Dp @Composable @ReadOnlyComposable get() = 1.dp
        override val indicatorWidth: Dp @Composable @ReadOnlyComposable get() = 56.dp
        override val indicatorHeight: Dp @Composable @ReadOnlyComposable get() = 32.dp
        override val indicatorShape: Shape @Composable @ReadOnlyComposable get() = RoundedCornerShape(percent = 50)
        override val tabShape: Shape @Composable @ReadOnlyComposable get() = RoundedCornerShape(12.dp)
        override val contentPadding: PaddingValues
            @Composable @ReadOnlyComposable get() = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        override val tabContentPadding: PaddingValues
            @Composable @ReadOnlyComposable get() = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        override val tabSpacing: Dp @Composable @ReadOnlyComposable get() = 8.dp
        override val iconLabelSpacing: Dp @Composable @ReadOnlyComposable get() = 4.dp
        override val iconSize: Dp @Composable @ReadOnlyComposable get() = 24.dp
        override val labelTextStyle: TextStyle @Composable @ReadOnlyComposable get() = MpeixTheme.typography.labelSmall
    }
}
