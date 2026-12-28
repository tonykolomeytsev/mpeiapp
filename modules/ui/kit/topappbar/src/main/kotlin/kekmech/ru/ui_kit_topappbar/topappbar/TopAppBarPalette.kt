package kekmech.ru.ui_kit_topappbar.topappbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import kekmech.ru.ui_theme.theme.MpeixTheme

@Immutable
public sealed class TopAppBarPalette {

    internal abstract val container: Color @Composable @ReadOnlyComposable get

    internal abstract val scrolledContainer: Color @Composable @ReadOnlyComposable get

    internal abstract val content: Color @Composable @ReadOnlyComposable get

    internal abstract val scrim: Color @Composable @ReadOnlyComposable get

    public data object Default : TopAppBarPalette() {
        override val container: Color @Composable @ReadOnlyComposable get() = MpeixTheme.palette.surface
        override val scrolledContainer: Color
            @Composable @ReadOnlyComposable get() = MpeixTheme.palette.floatingContainer
        override val content: Color @Composable @ReadOnlyComposable get() = MpeixTheme.palette.onSurface
        override val scrim: Color @Composable @ReadOnlyComposable get() = MpeixTheme.palette.surface.copy(alpha = 0.85f)
    }
}
