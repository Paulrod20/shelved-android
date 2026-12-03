package com.paulrod.shelved.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.sign

/**
 * Tracks whether the floating navigation should be collapsed, based on how far the content
 * under it has scrolled in one direction.
 */
@Stable
class NavBarCollapseState(private val thresholdPx: Float) {
    var isCollapsed by mutableStateOf(false)
        private set

    private var travel = 0f

    /** Listens to scrolling in any child list without each screen having to report it. */
    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // Only count movement the list actually made, so overscroll at the edges is ignored.
            onContentScrolled(consumed.y)
            return Offset.Zero
        }
    }

    /** [deltaY] is negative when content moves up (reading further down the list). */
    fun onContentScrolled(deltaY: Float) {
        if (deltaY == 0f) {
            return
        }
        // Restart the count on a direction change so a small wobble can't flip the bar.
        if (travel != 0f && sign(travel) != sign(deltaY)) {
            travel = 0f
        }
        travel += deltaY
        if (travel <= -thresholdPx) {
            isCollapsed = true
            travel = 0f
        } else if (travel >= thresholdPx) {
            isCollapsed = false
            travel = 0f
        }
    }

    fun expand() {
        isCollapsed = false
        travel = 0f
    }
}

@Composable
fun rememberNavBarCollapseState(): NavBarCollapseState {
    val thresholdPx = with(LocalDensity.current) { 24.dp.toPx() }
    return remember(thresholdPx) { NavBarCollapseState(thresholdPx) }
}
