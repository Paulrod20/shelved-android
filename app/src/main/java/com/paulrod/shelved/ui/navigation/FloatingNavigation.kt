package com.paulrod.shelved.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.paulrod.shelved.ui.theme.Accent
import com.paulrod.shelved.ui.theme.Surface
import com.paulrod.shelved.ui.theme.TextMuted
import kotlin.math.roundToInt

enum class Destination(
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    BACKLOG("Backlog", Icons.Filled.Gamepad, Icons.Outlined.Gamepad),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search),
    STATS("Stats", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person),
}

private val ExpandedHeight = 64.dp
private val BottomGap = 12.dp
private val SideMargin = 24.dp
private val CollapsedWidth = 208.dp
private val NavShape = RoundedCornerShape(30.dp)

// A damping ratio under 1 lets the spring overshoot its target once, which is the "bounce".
private val NavSpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

/** Bottom padding screens need so their last item can scroll clear of the floating bar. */
@Composable
fun floatingNavigationClearance(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + BottomGap + ExpandedHeight + BottomGap

@Composable
fun FloatingNavigation(
    selected: Destination,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Destination) -> Unit,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 1 = expanded, 0 = collapsed. Overshoots slightly past both ends while bouncing.
    val progress = animateFloatAsState(if (collapsed) 0f else 1f, NavSpring, label = "nav progress")
    // Labels can't have a negative size, so only the width gets the overshoot.
    val labelFraction = { progress.value.coerceIn(0f, 1f) }

    Row(
        modifier = modifier
            .padding(bottom = bottomInset + BottomGap)
            .springWidth(progress::value)
            .clip(NavShape)
            .background(Surface.copy(alpha = .96f))
            .border(1.dp, Color.White.copy(alpha = .10f), NavShape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Destination.entries.forEach { item ->
            val active = item == selected
            val tint by animateColorAsState(if (active) Accent else TextMuted, label = "tab tint")
            // Read in the draw phase so the animation doesn't recompose the tab every frame.
            val scale = animateFloatAsState(if (active) 1f else .94f, label = "tab scale")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(RoundedCornerShape(25.dp))
                    .background(if (active) Accent.copy(alpha = .17f) else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(item) }
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    if (active) item.activeIcon else item.inactiveIcon,
                    item.label,
                    tint = tint,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    item.label,
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier
                        .collapseHeight(labelFraction)
                        .graphicsLayer { alpha = labelFraction() }
                        .padding(top = 3.dp),
                )
            }
        }
    }
}

/**
 * Animates width between the collapsed pill and the full row. The value is read during layout,
 * not composition, so each animation frame only re-measures the bar instead of recomposing it.
 */
private fun Modifier.springWidth(progress: () -> Float) = layout { measurable, constraints ->
    val fullWidth = constraints.maxWidth - (SideMargin * 2).roundToPx()
    val width = lerp(CollapsedWidth.toPx(), fullWidth.toFloat(), progress())
        .roundToInt()
        .coerceIn(0, constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(width, placeable.height) { placeable.place(0, 0) }
}

/** Shrinks the reported height so the bar gets shorter as the labels fade out. */
private fun Modifier.collapseHeight(fraction: () -> Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, (placeable.height * fraction()).roundToInt()) { placeable.place(0, 0) }
}
