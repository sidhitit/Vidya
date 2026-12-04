package com.cf.vidya.designsystem.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object VidyaSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /**
     * Space to leave at the bottom of tab screens so content scrolls clear of the floating bar.
     *
     * The bar sits above the system navigation bar, so that inset is added on top of the bar's own
     * height. It is small with gesture navigation but about 48dp with 3-button navigation; a fixed
     * value let the bar cover the end of the list on phones using buttons.
     */
    val bottomBarClearance: Dp
        @Composable get() = FloatingBarSpace +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    /** The floating bar's height, its 12dp margin, and a little breathing room above it. */
    private val FloatingBarSpace = 88.dp
}
