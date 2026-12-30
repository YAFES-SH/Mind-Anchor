package com.example.data

import kotlin.math.max
import kotlin.math.roundToInt

enum class ReviewGrade(val quality: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(3, "Hard"),
    GOOD(4, "Good"),
    EASY(5, "Easy")
}

data class Sm2Result(
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val dueDate: Long,
    val shouldRequeueInSession: Boolean
)

/**
 * Pure Kotlin implementation of the SM-2 spaced repetition algorithm.
 */
object Sm2 {
    const val DEFAULT_EASE_FACTOR = 2.5
    const val MIN_EASE_FACTOR = 1.3
    const val MILLIS_PER_DAY = 86_400_000L

    fun review(
        currentEaseFactor: Double,
        currentIntervalDays: Int,
        currentRepetitions: Int,
        grade: ReviewGrade,
        nowMs: Long
    ): Sm2Result {
        val q = grade.quality

        val newRepetitions: Int
        val newIntervalDays: Int
        if (q < 3) {
            newRepetitions = 0
            newIntervalDays = 1
        } else {
            newIntervalDays = when (currentRepetitions) {
                0 -> 1
                1 -> 6
                else -> {
                    val base = if (currentIntervalDays <= 0) 6 else currentIntervalDays
                    (base * currentEaseFactor).roundToInt().coerceAtLeast(1)
                }
            }
            newRepetitions = currentRepetitions + 1
        }

        val delta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val newEase = max(MIN_EASE_FACTOR, currentEaseFactor + delta)
        val dueDate = nowMs + newIntervalDays * MILLIS_PER_DAY

        return Sm2Result(
            easeFactor = newEase,
            intervalDays = newIntervalDays,
            repetitions = newRepetitions,
            dueDate = dueDate,
            shouldRequeueInSession = q < 3
        )
    }

    fun applyToCard(card: CardEntity, grade: ReviewGrade, nowMs: Long): Pair<CardEntity, Boolean> {
        val result = review(
            currentEaseFactor = card.easeFactor,
            currentIntervalDays = card.intervalDays,
            currentRepetitions = card.repetitions,
            grade = grade,
            nowMs = nowMs
        )
        val updated = card.copy(
            easeFactor = result.easeFactor,
            intervalDays = result.intervalDays,
            repetitions = result.repetitions,
            dueDate = result.dueDate
        )
        return updated to result.shouldRequeueInSession
    }

    fun previewIntervalLabel(card: CardEntity, grade: ReviewGrade): String {
        if (grade == ReviewGrade.AGAIN) return "Now"
        val result = review(
            currentEaseFactor = card.easeFactor,
            currentIntervalDays = card.intervalDays,
            currentRepetitions = card.repetitions,
            grade = grade,
            nowMs = 0L
        )
        return formatInterval(result.intervalDays)
    }

    fun formatInterval(days: Int): String {
        return when {
            days <= 0 -> "Due"
            days == 1 -> "1d"
            days < 30 -> "${days}d"
            days < 365 -> {
                val months = (days / 30.0).roundToInt().coerceAtLeast(1)
                "${months}mo"
            }
            else -> {
                val years = (days / 365.0)
                if (years < 10.0) String.format(java.util.Locale.US, "%.1fy", years)
                else "${years.roundToInt()}y"
            }
        }
    }
}
