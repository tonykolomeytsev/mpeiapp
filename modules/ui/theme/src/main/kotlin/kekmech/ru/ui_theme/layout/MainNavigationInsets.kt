package kekmech.ru.ui_theme.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Extra bottom padding reserved for the floating bottom navigation bar when it overlays
 * tab screens. Equals `0.dp` when navigation is shown as a docked rail on the start edge
 * or on non-tab screens.
 */
public val LocalBottomNavBarPadding: ProvidableCompositionLocal<Dp> = compositionLocalOf { 0.dp }

/**
 * Union of [WindowInsets.systemBars] and [WindowInsets.displayCutout] (excluding IME),
 * so content stays clear of both system bars and camera cutouts in portrait and landscape.
 */
public val WindowInsets.Companion.safeSystemBars: WindowInsets
    @Composable
    get() = systemBars.union(displayCutout)
