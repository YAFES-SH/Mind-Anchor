package com.example

import com.example.data.CardEntity
import com.example.data.ReviewGrade
import com.example.data.Sm2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2Test {
    private val now = 1_700_000_000_000L

    @Test
    fun qualityBelowThreeResetsRepetitionsAndRequeues() {
        val result = Sm2.review(
            currentEaseFactor = 2.5,
            currentIntervalDays = 18,
            currentRepetitions = 4,
            grade = ReviewGrade.AGAIN,
            nowMs = now
        )
        assertEquals(0, result.repetitions)
        assertEquals(1, result.intervalDays)
        assertTrue(result.shouldRequeueInSession)
        assertEquals(now + Sm2.MILLIS_PER_DAY, result.dueDate)
    }

    @Test
    fun goodProgressionFollowsOneSixThenEaseMultiplier() {
        val first = Sm2.review(2.5, 0, 0, ReviewGrade.GOOD, now)
        assertEquals(1, first.intervalDays)
        assertEquals(1, first.repetitions)
        assertFalse(first.shouldRequeueInSession)

        val second = Sm2.review(first.easeFactor, first.intervalDays, first.repetitions, ReviewGrade.GOOD, now)
        assertEquals(6, second.intervalDays)
        assertEquals(2, second.repetitions)

        val third = Sm2.review(second.easeFactor, second.intervalDays, second.repetitions, ReviewGrade.GOOD, now)
        assertEquals(15, third.intervalDays)
        assertEquals(3, third.repetitions)
    }

    @Test
    fun easeFactorNeverDropsBelowMinimum() {
        var ease = 2.5
        repeat(20) {
            val res = Sm2.review(ease, 1, 0, ReviewGrade.AGAIN, now)
            ease = res.easeFactor
        }
        assertEquals(Sm2.MIN_EASE_FACTOR, ease, 0.0001)
    }

    @Test
    fun easyGradeIncreasesEaseFactor() {
        val res = Sm2.review(2.5, 0, 0, ReviewGrade.EASY, now)
        assertTrue(res.easeFactor > 2.5)
        assertFalse(res.shouldRequeueInSession)
    }

    @Test
    fun previewLabelReturnsNowForAgainAndDaysForGood() {
        val card = CardEntity(deckId = 1, front = "Q", back = "A")
        assertEquals("Now", Sm2.previewIntervalLabel(card, ReviewGrade.AGAIN))
        assertEquals("1d", Sm2.previewIntervalLabel(card, ReviewGrade.GOOD))
    }
}
