package com.paulrod.shelved.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.paulrod.shelved.ui.theme.Background
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

// Hoisted because Haze compares custom styles by identity.
// Kept deliberately light, like X: content stays almost readable under the status bar, with
// just enough softening and darkening to keep the white status icons legible.
private val FrostedStyle = HazeBlurStyle {
    blurRadius(8.dp)
    backgroundColor(Background)
    colorEffects(listOf(HazeColorEffect.tint(Background.copy(alpha = .15f))))
    // Full strength behind the clock and icons, then fading to nothing by the bottom edge,
    // so there's no visible line where the strip ends.
    mask(Brush.verticalGradient(0f to Color.Black, .45f to Color.Black, 1f to Color.Transparent))
}

/**
 * Frosted strip behind the system status bar. Blurs whatever content marked with
 * `hazeSource(state)` scrolls underneath. Android 11 and older get a translucent tint instead.
 */
@Composable
fun FrostedStatusBar(state: HazeState, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            // Only sample what's actually under the strip; otherwise the green add button just
            // below it bleeds a tint into the status bar while the list is at the top.
            .hazeBlur(input = HazeInput.Sources(state), style = FrostedStyle, expandLayerBounds = false),
    )
}
