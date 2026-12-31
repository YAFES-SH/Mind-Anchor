package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val subject: String = "",
    val category: String = "",
    val colorKey: String = "cobalt",
    val lastRevisedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = DeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId"), Index("dueDate")]
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val front: String,
    val back: String,
    val chapter: String = "",
    val colorKey: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val reminderRepeatDaily: Boolean = true,
    val reminderDateMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val easeFactor: Double = Sm2.DEFAULT_EASE_FACTOR,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueDate: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = 0L
)

@Immutable
@Entity(
    tableName = "review_logs",
    indices = [Index("reviewedAt"), Index("cardId"), Index("deckId")]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val deckId: Long,
    val quality: Int,
    val reviewedAt: Long = System.currentTimeMillis()
)

@Immutable
data class DeckWithStats(
    val deck: DeckEntity,
    val totalCards: Int,
    val dueCards: Int,
    val masteredCards: Int
)

@Immutable
data class DailyQualityCount(
    val day: String,
    val quality: Int,
    val n: Int
)

@Immutable
data class DailyReviewCount(
    val dayLabel: String,
    val dayStartMs: Long,
    val count: Int
)

@Immutable
data class GradeBreakdown(
    val again: Int = 0,
    val hard: Int = 0,
    val good: Int = 0,
    val easy: Int = 0
) {
    val total: Int get() = again + hard + good + easy
}

enum class StatsRange(val days: Int, val label: String) {
    SEVEN_DAYS(7, "Last 7 days"),
    FOURTEEN_DAYS(14, "Last 14 days"),
    THIRTY_DAYS(30, "Last 1 month")
}

@Immutable
data class StatsSnapshot(
    val totalDecks: Int = 0,
    val totalCards: Int = 0,
    val dueNow: Int = 0,
    val masteredCards: Int = 0,
    val reviewsToday: Int = 0,
    val totalReviews: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val averageEaseFactor: Double = Sm2.DEFAULT_EASE_FACTOR,
    val lastSevenDays: List<DailyReviewCount> = emptyList(),
    val lastFourteenDays: List<DailyReviewCount> = emptyList(),
    val lastThirtyDays: List<DailyReviewCount> = emptyList(),
    val gradeBreakdown: GradeBreakdown = GradeBreakdown()
) {
    fun seriesFor(range: StatsRange): List<DailyReviewCount> {
        return when (range) {
            StatsRange.SEVEN_DAYS -> lastSevenDays
            StatsRange.FOURTEEN_DAYS -> lastFourteenDays
            StatsRange.THIRTY_DAYS -> lastThirtyDays
        }
    }
}

val StudySubjects = listOf(
    "General",
    "Science",
    "Biology",
    "Physics",
    "Chemistry",
    "Math",
    "History",
    "Languages",
    "Computer",
    "Medical",
    "Law",
    "Course"
)

val StudyRoles = listOf(
    "School Student",
    "College Student",
    "University Student",
    "Online Course Learner",
    "Exam Candidate",
    "Self-Learner"
)
