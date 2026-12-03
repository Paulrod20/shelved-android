package com.paulrod.shelved.ui.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavBarCollapseStateTest {
    private val state = NavBarCollapseState(thresholdPx = 50f)

    @Test
    fun scrollingDownPastThresholdCollapses() {
        state.onContentScrolled(-30f)
        assertFalse(state.isCollapsed)

        state.onContentScrolled(-30f)
        assertTrue(state.isCollapsed)
    }

    @Test
    fun scrollingUpPastThresholdExpands() {
        state.onContentScrolled(-60f)
        state.onContentScrolled(60f)

        assertFalse(state.isCollapsed)
    }

    @Test
    fun smallBackAndForthDoesNotToggle() {
        repeat(10) {
            state.onContentScrolled(-40f)
            state.onContentScrolled(40f)
        }

        assertFalse(state.isCollapsed)
    }

    @Test
    fun expandResetsCollapsedState() {
        state.onContentScrolled(-60f)
        state.expand()

        assertFalse(state.isCollapsed)
    }
}
