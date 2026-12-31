package de.tabmates.androidapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationPermissionPromptTest {
    @Test
    fun dismissedDialog_showsNothing() {
        assertNull(promptAfterRefusal(canExplain = false, deniedBefore = false))
    }

    @Test
    fun firstDenial_explains() {
        assertEquals(
            NotificationPermissionPrompt.RATIONALE,
            promptAfterRefusal(canExplain = true, deniedBefore = false),
        )
    }

    @Test
    fun permanentDenial_pointsToSettings() {
        assertEquals(
            NotificationPermissionPrompt.SETTINGS,
            promptAfterRefusal(canExplain = false, deniedBefore = true),
        )
    }
}
