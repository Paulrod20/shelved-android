package com.paulrod.shelved.ui.about

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutLinksTest {
    private val mailto = feedbackMailto(appVersion = "1.0.0", androidVersion = "15", device = "Google Pixel 9")

    @Test
    fun addressesTheFeedbackInbox() {
        assertTrue(mailto.startsWith("mailto:$FeedbackEmail?"))
    }

    @Test
    fun putsVersionInSubjectAndDeviceInBody() {
        assertTrue(mailto.contains("subject=Shelved%201.0.0%20feedback"))
        assertTrue(mailto.contains("Device%3A%20Google%20Pixel%209"))
    }

    @Test
    fun encodesSpacesSoMailAppsDoNotShowPlusSigns() {
        assertFalse(mailto.contains("+"))
    }
}
