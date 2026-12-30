package com.example

import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun comparesNumericDottedVersionsCorrectly() {
        assertTrue(UpdateChecker.compareVersions("v1.10", "1.2") > 0)
        assertTrue(UpdateChecker.compareVersions("2.0.0", "1.9.9") > 0)
        assertTrue(UpdateChecker.compareVersions("1.0", "1.0.1") < 0)
        assertEquals(0, UpdateChecker.compareVersions("v1.0.0", "1.0"))
        assertEquals(0, UpdateChecker.compareVersions("1.2", "1.2.0"))
    }

    @Test
    fun rejectsPlaceholderRepository() {
        assertFalse(UpdateChecker.isRepoConfigured("your-username/mind-anchor"))
        assertFalse(UpdateChecker.isRepoConfigured(""))
        assertTrue(UpdateChecker.isRepoConfigured("alice/mind-anchor"))
    }
}
