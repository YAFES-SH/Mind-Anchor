package com.example

import com.example.update.ReleaseNoteBlock
import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
        assertEquals("Release v1.0.0", bundled.title)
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

    @Test
    fun selectsAndSortsAllPublishedReleases() {
        val json = """
            [
              {"tag_name":"v1.0.1","body":"Old","html_url":"https://example.com/101","prerelease":false,"draft":false},
              {"tag_name":"v1.0.5","body":"Draft","html_url":"https://example.com/105","prerelease":false,"draft":true},
              {"tag_name":"v1.0.4","body":"Beta","html_url":"https://example.com/104","prerelease":true,"draft":false},
              {"tag_name":"v1.0.2","body":"New","html_url":"https://example.com/102","prerelease":false,"draft":false}
            ]
        """.trimIndent()
        val entries = UpdateChecker.selectReleasesFromJson(json, currentVersion = "1.0.2")
        assertEquals(3, entries.size)
        assertEquals("v1.0.4", entries[0].tag)
        assertEquals("Pre-release", entries[0].badgeLabel)
        assertEquals("v1.0.2", entries[1].tag)
        assertEquals("Latest · Installed", entries[1].badgeLabel)
        assertEquals("v1.0.1", entries[2].tag)
        assertEquals("GitHub Release", entries[2].badgeLabel)
    }
}
