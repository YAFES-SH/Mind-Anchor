package com.example

import com.example.data.CardEntity
import com.example.data.DailyQualityCount
import com.example.data.DeckCategories
import com.example.data.ReviewGrade
import com.example.data.computeStatsFromDailyCounts
import com.example.data.formatCardRevisionBadge
import com.example.data.parseBulkCardLines
import com.example.ui.theme.colorToHex
import com.example.ui.theme.isCustomHexColor
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveCardPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MindAnchorLogicTest {

    @Test
    fun formatEyebrow_hidesGeneralWhenCategoryIsOther() {
        assertEquals("OTHER", DeckCategories.formatEyebrow("Other", "General", "My Notes", ""))
        assertEquals("OTHER", DeckCategories.formatEyebrow("", "", "Random Book", ""))
        assertEquals("SCIENCE", DeckCategories.formatEyebrow("Science", "General", "Physics 101", ""))
        assertEquals("SCIENCE • PHYSICS", DeckCategories.formatEyebrow("Science", "Physics", "Optics", ""))
    }

    @Test
    fun formatCardRevisionBadge_returnsNewOrRelativeTime() {
        val now = 1_700_000_000_000L
        assertEquals("New", formatCardRevisionBadge(0L, 0, now))
        assertEquals("Revised", formatCardRevisionBadge(0L, 2, now))
        assertEquals("Just now", formatCardRevisionBadge(now - 30_000L, 1, now))
        assertEquals("5m ago", formatCardRevisionBadge(now - 5 * 60_000L, 1, now))
        assertEquals("3h ago", formatCardRevisionBadge(now - 3 * 3_600_000L, 1, now))
        assertEquals("Yesterday", formatCardRevisionBadge(now - 24 * 3_600_000L, 1, now))
        assertEquals("4d ago", formatCardRevisionBadge(now - 4 * 86_400_000L, 1, now))
        assertEquals("2mo ago", formatCardRevisionBadge(now - 65 * 86_400_000L, 1, now))
    }

    @Test
    fun parseBulkCardLines_skipsInvalidAndTrimsValid() {
        val input = """
            What is mitosis? | Cell division
            This line has no separator
               | Missing front
            Missing back |   
            SI unit of force | Newton
        """.trimIndent()
        val parsed = parseBulkCardLines(input)
        assertEquals(listOf("What is mitosis?" to "Cell division", "SI unit of force" to "Newton"), parsed)
    }

    @Test
    fun customHexPalette_resolvesAndCaches() {
        assertTrue(isCustomHexColor("#FF5722"))
        assertFalse(isCustomHexColor("mint"))
        val parsed = parseHexColor("#3A7BD5")
        assertNotNull(parsed)
        assertEquals("#3A7BD5", colorToHex(parsed!!))
        val style = resolveCardPalette("#3A7BD5")
        assertTrue(style.isCustom)
        assertEquals("#3A7BD5", style.key)
    }

    @Test
    fun computeStatsFromDailyCounts_matchesStreaksChartsAndGrades() {
        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val nowMs = cal.timeInMillis
        val today = iso.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = iso.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val twoDaysAgo = iso.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -3)
        val fiveDaysAgo = iso.format(cal.time)

        val cards = listOf(
            CardEntity(id = 1, deckId = 1, front = "Q1", back = "A1", easeFactor = 2.6, intervalDays = 20, repetitions = 4, dueDate = nowMs + 86_400_000L),
            CardEntity(id = 2, deckId = 1, front = "Q2", back = "A2", easeFactor = 2.2, intervalDays = 1, repetitions = 1, dueDate = nowMs - 1_000L)
        )
        val dailyCounts = listOf(
            DailyQualityCount(day = today, quality = ReviewGrade.GOOD.quality, n = 3),
            DailyQualityCount(day = today, quality = ReviewGrade.AGAIN.quality, n = 1),
            DailyQualityCount(day = yesterday, quality = ReviewGrade.EASY.quality, n = 2),
            DailyQualityCount(day = twoDaysAgo, quality = ReviewGrade.HARD.quality, n = 1),
            DailyQualityCount(day = fiveDaysAgo, quality = ReviewGrade.GOOD.quality, n = 2)
        )

        val stats = computeStatsFromDailyCounts(
            totalDecks = 1,
            cards = cards,
            dailyCounts = dailyCounts,
            nowMs = nowMs
        )

        assertEquals(1, stats.totalDecks)
        assertEquals(2, stats.totalCards)
        assertEquals(1, stats.dueNow)
        assertEquals(1, stats.masteredCards)
        assertEquals(4, stats.reviewsToday)
        assertEquals(9, stats.totalReviews)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(3, stats.longestStreakDays)
        assertEquals(2.4, stats.averageEaseFactor, 0.0001)
        assertEquals(1, stats.gradeBreakdown.again)
        assertEquals(1, stats.gradeBreakdown.hard)
        assertEquals(5, stats.gradeBreakdown.good)
        assertEquals(2, stats.gradeBreakdown.easy)
        assertEquals(7, stats.lastSevenDays.size)
        assertEquals(14, stats.lastFourteenDays.size)
        assertEquals(30, stats.lastThirtyDays.size)
        assertEquals(4, stats.lastSevenDays.last().count)
    }
}
