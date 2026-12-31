package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("SELECT * FROM decks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks ORDER BY createdAt ASC")
    suspend fun getAll(): List<DeckEntity>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    fun observeById(deckId: Long): Flow<DeckEntity?>

    @Query("SELECT * FROM decks WHERE id = :deckId LIMIT 1")
    suspend fun getById(deckId: Long): DeckEntity?

    @Query("SELECT COUNT(*) FROM decks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(deck: DeckEntity): Long

    @Update
    suspend fun update(deck: DeckEntity)

    @Query("UPDATE decks SET lastRevisedAt = :timestamp WHERE id = :deckId")
    suspend fun updateLastRevised(deckId: Long, timestamp: Long)

    @Delete
    suspend fun delete(deck: DeckEntity)

    @Query("DELETE FROM decks WHERE id = :deckId")
    suspend fun deleteById(deckId: Long)
}

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards ORDER BY createdAt ASC")
    suspend fun getAll(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY createdAt DESC")
    fun observeByDeck(deckId: Long): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY dueDate ASC, createdAt ASC")
    suspend fun getByDeck(deckId: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND dueDate <= :nowMs ORDER BY dueDate ASC, createdAt ASC")
    suspend fun getDueByDeck(deckId: Long, nowMs: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE dueDate <= :nowMs ORDER BY dueDate ASC, createdAt ASC")
    suspend fun getAllDue(nowMs: Long): List<CardEntity>

    @Query("SELECT * FROM cards WHERE reminderEnabled = 1")
    suspend fun getCardsWithReminders(): List<CardEntity>

    @Query("SELECT COUNT(*) FROM cards WHERE dueDate <= :nowMs")
    suspend fun countDueNow(nowMs: Long): Int

    @Query("SELECT * FROM cards WHERE id = :cardId LIMIT 1")
    suspend fun getById(cardId: Long): CardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardEntity>)

    @Update
    suspend fun update(card: CardEntity)

    @Query("UPDATE cards SET reminderEnabled = :enabled WHERE id = :cardId")
    suspend fun setReminderEnabled(cardId: Long, enabled: Boolean)

    @Query("UPDATE cards SET reminderEnabled = :enabled, reminderHour = :hour, reminderMinute = :minute, reminderDateMillis = :dateMillis, reminderRepeatDaily = :repeatDaily WHERE id = :cardId")
    suspend fun updateCardReminder(
        cardId: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    )

    @Query("UPDATE cards SET reminderEnabled = :enabled, reminderHour = :hour, reminderMinute = :minute, reminderDateMillis = :dateMillis, reminderRepeatDaily = :repeatDaily WHERE deckId = :deckId")
    suspend fun updateDeckCardsReminder(
        deckId: Long,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    )

    @Query("DELETE FROM cards WHERE id = :cardId")
    suspend fun deleteById(cardId: Long)
}

@Dao
interface ReviewLogDao {
    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC")
    fun observeAll(): Flow<List<ReviewLogEntity>>

    @Query(
        """SELECT date(reviewedAt/1000,'unixepoch','localtime') AS day, quality, COUNT(*) AS n
           FROM review_logs GROUP BY day, quality"""
    )
    fun observeDailyCounts(): Flow<List<DailyQualityCount>>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt ASC")
    suspend fun getAll(): List<ReviewLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ReviewLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ReviewLogEntity>)
}
