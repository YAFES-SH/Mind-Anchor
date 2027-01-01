package com.example

import com.example.update.ReleaseNoteBlock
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

    @Test
    fun formatsDownloadSizesCleanly() {
        assertEquals("0 KB", UpdateChecker.formatBytes(0L))
        assertEquals("512 KB", UpdateChecker.formatBytes(512L * 1024L))
        assertEquals("12.5 MB", UpdateChecker.formatBytes((12.5 * 1024.0 * 1024.0).toLong()))
    }

    @Test
    fun parsesReleaseNotesMarkdownAndBundledNotes() {
        val sample = """
            ### Added
            - **Progress bar** for APK downloads
            Notes summary line
            ```bash
            sha256sum -c SHA256SUMS-1.0.2.txt
            ```
        """.trimIndent()
        val blocks = UpdateChecker.parseReleaseNotes(sample)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is ReleaseNoteBlock.Heading)
        assertTrue(blocks[1] is ReleaseNoteBlock.Bullet)
        assertTrue(blocks[2] is ReleaseNoteBlock.Paragraph)
        val codeBlock = blocks[3] as ReleaseNoteBlock.CodeBlock
        assertEquals("bash", codeBlock.language)
        assertEquals("sha256sum -c SHA256SUMS-1.0.2.txt", codeBlock.code)

        val bundled = UpdateChecker.bundledChangelog()
        assertTrue(bundled.isFallback)
        assertEquals("Release v1.0.2", bundled.title)
        assertTrue(UpdateChecker.parseReleaseNotes(bundled.body).isNotEmpty())

        val bundledNext = UpdateChecker.bundledChangelog(currentVersion = "1.0.1")
        assertEquals("Release v1.0.1", bundledNext.title)
        assertEquals("Built-in · v1.0.1", bundledNext.badgeLabel)
    }

    @Test
    fun normalizesVersionsToThreeDigitSemver() {
        assertEquals("1.0.0", UpdateChecker.normalizeVersion("1.0"))
        assertEquals("1.0.0", UpdateChecker.normalizeVersion("v1.0"))
        assertEquals("1.0.1", UpdateChecker.normalizeVersion("v1.0.1"))
        assertEquals("2.0.0", UpdateChecker.normalizeVersion("2"))
        assertEquals("1.2.0-beta.1", UpdateChecker.normalizeVersion("v1.2-beta.1"))
        assertEquals("v1.0.0", UpdateChecker.formatVersionTag("1.0"))
        assertEquals("v1.0.1", UpdateChecker.formatVersionTag("1.0.1"))
        assertEquals("v1.0.1", UpdateChecker.formatVersionTag("v1.0.1"))
        assertEquals("v1.2.0", UpdateChecker.formatVersionTag("v1.2"))
    }
}
