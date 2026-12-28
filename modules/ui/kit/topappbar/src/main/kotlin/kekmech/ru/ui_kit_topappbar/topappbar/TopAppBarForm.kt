package kekmech.ru.ui_kit_topappbar.topappbar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.ui_theme.theme.MpeixTheme

@Immutable
public sealed class TopAppBarForm {

    internal abstract val controlHeight: Dp @Composable @ReadOnlyComposable get
    internal abstract val iconSize: Dp @Composable @ReadOnlyComposable get
    internal abstract val shape: Shape @Composable @ReadOnlyComposable get
    internal abstract val elevation: Dp @Composable @ReadOnlyComposable get
    internal abstract val scrolledElevation: Dp @Composable @ReadOnlyComposable get
    internal abstract val horizontalPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val topPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val compactTopPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val bottomPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val slotSpacing: Dp @Composable @ReadOnlyComposable get
    internal abstract val titlePillHorizontalPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val multiActionHorizontalPadding: Dp @Composable @ReadOnlyComposable get
    internal abstract val plainTitleTextStyle: TextStyle @Composable @ReadOnlyComposable get
    internal abstract val pillTitleTextStyle: TextStyle @Composable @ReadOnlyComposable get

    public data object Default : TopAppBarForm() {
        override val controlHeight: Dp @Composable @ReadOnlyComposable get() = 48.dp
        override val iconSize: Dp @Composable @ReadOnlyComposable get() = 24.dp
        override val shape: Shape @Composable @ReadOnlyComposable get() = RoundedCornerShape(percent = 50)
        override val elevation: Dp @Composable @ReadOnlyComposable get() = 0.dp
        override val scrolledElevation: Dp @Composable @ReadOnlyComposable get() = 2.dp
        override val horizontalPadding: Dp @Composable @ReadOnlyComposable get() = 8.dp
        override val topPadding: Dp @Composable @ReadOnlyComposable get() = 4.dp
        override val compactTopPadding: Dp @Composable @ReadOnlyComposable get() = 4.dp
        override val bottomPadding: Dp @Composable @ReadOnlyComposable get() = 12.dp
        override val slotSpacing: Dp @Composable @ReadOnlyComposable get() = 12.dp
        override val titlePillHorizontalPadding: Dp @Composable @ReadOnlyComposable get() = 20.dp
        override val multiActionHorizontalPadding: Dp @Composable @ReadOnlyComposable get() = 4.dp
        override val plainTitleTextStyle: TextStyle
            @Composable @ReadOnlyComposable get() = MpeixTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 24.sp,
            )
        override val pillTitleTextStyle: TextStyle
            @Composable @ReadOnlyComposable get() = MpeixTheme.typography.titleMedium
    }
}
