package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

class RecallRepository(
    private val db: AppDatabase,
    private val deckDao: DeckDao,
    private val cardDao: CardDao,
    private val reviewLogDao: ReviewLogDao,
    private val prefs: Prefs
) {
    fun observeDecksWithStats(): Flow<List<DeckWithStats>> {
        return combine(deckDao.observeAll(), cardDao.observeAll()) { decks, cards ->
            val nowMs = System.currentTimeMillis()
            if (decks.isEmpty()) return@combine emptyList()
            val totalByDeck = HashMap<Long, Int>(decks.size * 2)
            val dueByDeck = HashMap<Long, Int>(decks.size * 2)
            val masteredByDeck = HashMap<Long, Int>(decks.size * 2)
            for (card in cards) {
                val deckId = card.deckId
                totalByDeck[deckId] = (totalByDeck[deckId] ?: 0) + 1
                if (card.dueDate <= nowMs) {
                    dueByDeck[deckId] = (dueByDeck[deckId] ?: 0) + 1
                }
                if (card.repetitions >= 3 && card.intervalDays >= 14) {
                    masteredByDeck[deckId] = (masteredByDeck[deckId] ?: 0) + 1
                }
            }
            decks.map { deck ->
                val id = deck.id
                DeckWithStats(
                    deck = deck,
                    totalCards = totalByDeck[id] ?: 0,
                    dueCards = dueByDeck[id] ?: 0,
                    masteredCards = masteredByDeck[id] ?: 0
                )
            }
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
    }

    fun observeDeck(deckId: Long): Flow<DeckEntity?> = deckDao.observeById(deckId).distinctUntilChanged()

    fun observeCardsByDeck(deckId: Long): Flow<List<CardEntity>> = cardDao.observeByDeck(deckId).distinctUntilChanged()

    fun observeAllCards(): Flow<List<CardEntity>> = cardDao.observeAll().distinctUntilChanged()

    fun observeStats(): Flow<StatsSnapshot> {
        return combine(
            deckDao.observeAll(),
            cardDao.observeAll(),
            reviewLogDao.observeDailyCounts()
        ) { decks, cards, dailyCounts ->
            computeStatsFromDailyCounts(
                totalDecks = decks.size,
                cards = cards,
                dailyCounts = dailyCounts,
                nowMs = System.currentTimeMillis()
            )
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
    }

    /**
     * Intentionally does NOT insert any demo/sample decks or cards.
     */
    suspend fun seedWelcomeDeckIfNeeded() {
        if (!prefs.state.value.seeded) {
            prefs.markSeeded()
        }
    }

    suspend fun getDeck(deckId: Long): DeckEntity? = deckDao.getById(deckId)

    suspend fun getAllDecks(): List<DeckEntity> = deckDao.getAll()

    suspend fun getAllCards(): List<CardEntity> = cardDao.getAll()

    suspend fun getAllLogs(): List<ReviewLogEntity> = reviewLogDao.getAll()

    suspend fun getCard(cardId: Long): CardEntity? = cardDao.getById(cardId)

    suspend fun getCardsWithReminders(): List<CardEntity> = cardDao.getCardsWithReminders()

    suspend fun countDueNow(nowMs: Long = System.currentTimeMillis()): Int = cardDao.countDueNow(nowMs)

    suspend fun getCardsByDeck(deckId: Long): List<CardEntity> = cardDao.getByDeck(deckId)

    suspend fun getStudyQueue(deckId: Long, cramMode: Boolean, nowMs: Long = System.currentTimeMillis()): List<CardEntity> {
        return when {
            deckId <= 0L -> cardDao.getAllDue(nowMs)
            cramMode -> cardDao.getByDeck(deckId)
            else -> cardDao.getDueByDeck(deckId, nowMs)
        }
    }

    suspend fun createDeck(
        name: String,
        description: String = "",
        subject: String = "",
        category: String = "",
        colorKey: String = "mint"
    ): Long {
        val cleanName = name.trim()
        val cleanDesc = description.trim()
        val cleanSubject = subject.trim().takeUnless { it.equals("General", ignoreCase = true) }.orEmpty()
        val resolvedCategory = DeckCategories.resolveCategory(category, cleanSubject, cleanName, cleanDesc)
        return deckDao.insert(
            DeckEntity(
                name = cleanName,
                description = cleanDesc,
                subject = cleanSubject,
                category = resolvedCategory,
                colorKey = colorKey.ifBlank { "mint" },
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateDeck(
        deck: DeckEntity,
        newName: String,
        newDescription: String,
        newSubject: String = deck.subject,
        newCategory: String = deck.category,
        newColorKey: String = deck.colorKey
    ) {
        val cleanName = newName.trim()
        val cleanDesc = newDescription.trim()
        val cleanSubject = newSubject.trim().takeUnless { it.equals("General", ignoreCase = true) }.orEmpty()
        val resolvedCategory = DeckCategories.resolveCategory(newCategory, cleanSubject, cleanName, cleanDesc)
        deckDao.update(
            deck.copy(
                name = cleanName,
                description = cleanDesc,
                subject = cleanSubject,
                category = resolvedCategory,
                colorKey = newColorKey.ifBlank { "mint" }
            )
        )
    }

    suspend fun deleteDeck(deckId: Long): List<Long> {
        val cardIds = cardDao.getByDeck(deckId).map { it.id }
        deckDao.deleteById(deckId)
        return cardIds
    }

    suspend fun saveCard(
        deckId: Long,
        cardId: Long?,
        front: String,
        back: String,
        chapter: String = "",
        colorKey: String = "",
        reminderEnabled: Boolean = false,
        reminderHour: Int = 20,
        reminderMinute: Int = 0,
        reminderRepeatDaily: Boolean = true,
        reminderDateMillis: Long = 0L
    ): Long {
        val now = System.currentTimeMillis()
        val trimmedFront = front.trim()
        val trimmedBack = back.trim()
        val trimmedChapter = chapter.trim()
        val h = reminderHour.coerceIn(0, 23)
        val m = reminderMinute.coerceIn(0, 59)
        return if (cardId == null || cardId <= 0L) {
            cardDao.insert(
                CardEntity(
                    deckId = deckId,
                    front = trimmedFront,
                    back = trimmedBack,
                    chapter = trimmedChapter,
                    colorKey = colorKey,
                    reminderEnabled = reminderEnabled,
                    reminderHour = h,
                    reminderMinute = m,
                    reminderRepeatDaily = reminderRepeatDaily,
                    reminderDateMillis = reminderDateMillis,
                    createdAt = now,
                    dueDate = now
                )
            )
        } else {
            val existing = cardDao.getById(cardId)
            if (existing != null) {
                cardDao.update(
                    existing.copy(
                        front = trimmedFront,
                        back = trimmedBack,
                        chapter = trimmedChapter,
                        colorKey = colorKey,
                        reminderEnabled = reminderEnabled,
                        reminderHour = h,
                        reminderMinute = m,
                        reminderRepeatDaily = reminderRepeatDaily,
                        reminderDateMillis = reminderDateMillis
                    )
                )
                existing.id
            } else {
                cardDao.insert(
                    CardEntity(
                        deckId = deckId,
                        front = trimmedFront,
                        back = trimmedBack,
                        chapter = trimmedChapter,
                        colorKey = colorKey,
                        reminderEnabled = reminderEnabled,
                        reminderHour = h,
                        reminderMinute = m,
                        reminderRepeatDaily = reminderRepeatDaily,
                        reminderDateMillis = reminderDateMillis,
                        createdAt = now,
                        dueDate = now
                    )
                )
            }
        }
    }

    suspend fun bulkCreateCards(
        deckId: Long,
        pairs: List<Pair<String, String>>,
        chapter: String = ""
    ): Int {
        if (pairs.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val cleanChapter = chapter.trim()
        val entities = pairs.mapIndexed { idx, (front, back) ->
            CardEntity(
                deckId = deckId,
                front = front.trim(),
                back = back.trim(),
                chapter = cleanChapter,
                createdAt = now + idx,
                dueDate = now
            )
        }
        cardDao.insertAll(entities)
        return entities.size
    }

    suspend fun restoreCard(card: CardEntity) {
        cardDao.insert(card)
    }

    suspend fun applyReminderToDeck(
        deckId: Long,
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    ): List<Long> {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        cardDao.updateDeckCardsReminder(deckId, true, h, m, dateMillis, repeatDaily)
        return cardDao.getByDeck(deckId).map { it.id }
    }

    suspend fun applyReminderToCards(
        cardIds: List<Long>,
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    ) {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        for (id in cardIds) {
            cardDao.updateCardReminder(id, true, h, m, dateMillis, repeatDaily)
        }
    }

    suspend fun deleteCard(cardId: Long) {
        cardDao.deleteById(cardId)
    }

    suspend fun recordReview(card: CardEntity, grade: ReviewGrade, nowMs: Long = System.currentTimeMillis()): Pair<CardEntity, Boolean> {
        val (sm2Updated, shouldRequeue) = Sm2.applyToCard(card, grade, nowMs)
        val updated = sm2Updated.copy(lastReviewedAt = nowMs)
        db.withTransaction {
            cardDao.update(updated)
            deckDao.updateLastRevised(card.deckId, nowMs)
            reviewLogDao.insert(
                ReviewLogEntity(
                    cardId = card.id,
                    deckId = card.deckId,
                    quality = grade.quality,
                    reviewedAt = nowMs
                )
            )
        }
        return updated to shouldRequeue
    }

    suspend fun mergeBackup(backup: BackupPayload): ImportSummary = db.withTransaction {
        val existingDecks = deckDao.getAll().associateBy { it.name.trim().lowercase(Locale.ROOT) }.toMutableMap()
        val existingCardsByDeck = cardDao.getAll()
            .groupBy { it.deckId }
            .mapValues { (_, list) -> list.map { cardSignature(it.front, it.back) }.toMutableSet() }
            .toMutableMap()

        var decksAdded = 0
        var cardsAdded = 0

        for (backupDeck in backup.decks) {
            val key = backupDeck.name.trim().lowercase(Locale.ROOT)
            if (key.isEmpty()) continue
            val targetDeckId = existingDecks[key]?.id ?: run {
                val subj = backupDeck.subject.trim().takeUnless { it.equals("General", ignoreCase = true) }.orEmpty()
                val cat = DeckCategories.resolveCategory(backupDeck.category, subj, backupDeck.name, backupDeck.description)
                val created = DeckEntity(
                    name = backupDeck.name.trim(),
                    description = backupDeck.description.trim(),
                    subject = subj,
                    category = cat,
                    colorKey = backupDeck.colorKey.ifBlank { "mint" },
                    lastRevisedAt = backupDeck.lastRevisedAt,
                    createdAt = backupDeck.createdAt
                )
                val id = deckDao.insert(created)
                existingDecks[key] = created.copy(id = id)
                decksAdded += 1
                id
            }

            val seen = existingCardsByDeck.getOrPut(targetDeckId) { mutableSetOf() }
            val newCards = mutableListOf<CardEntity>()
            for (c in backupDeck.cards) {
                val front = c.front.trim()
                val back = c.back.trim()
                if (front.isEmpty() || back.isEmpty()) continue
                val sig = cardSignature(front, back)
                if (seen.add(sig)) {
                    newCards.add(
                        CardEntity(
                            deckId = targetDeckId,
                            front = front,
                            back = back,
                            chapter = c.chapter.trim(),
                            colorKey = c.colorKey,
                            reminderEnabled = c.reminderEnabled,
                            reminderHour = c.reminderHour,
                            reminderMinute = c.reminderMinute,
                            reminderRepeatDaily = c.reminderRepeatDaily,
                            reminderDateMillis = c.reminderDateMillis,
                            createdAt = c.createdAt,
                            easeFactor = c.easeFactor.coerceAtLeast(Sm2.MIN_EASE_FACTOR),
                            intervalDays = c.intervalDays.coerceAtLeast(0),
                            repetitions = c.repetitions.coerceAtLeast(0),
                            dueDate = c.dueDate,
                            lastReviewedAt = c.lastReviewedAt
                        )
                    )
                }
            }
            if (newCards.isNotEmpty()) {
                cardDao.insertAll(newCards)
                cardsAdded += newCards.size
            }
        }
        ImportSummary(decksAdded = decksAdded, cardsAdded = cardsAdded)
    }

    private fun cardSignature(front: String, back: String): String {
        return "${front.trim().lowercase(Locale.ROOT)}\u0000${back.trim().lowercase(Locale.ROOT)}"
    }
}

internal fun computeStatsFromDailyCounts(
    totalDecks: Int,
    cards: List<CardEntity>,
    dailyCounts: List<DailyQualityCount>,
    nowMs: Long
): StatsSnapshot {
    val cal = Calendar.getInstance()
    val startOfToday = startOfDayMillis(nowMs, cal)
    val shortWeekdays = DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays

    var dueNow = 0
    var masteredCards = 0
    var easeSum = 0.0
    for (card in cards) {
        if (card.dueDate <= nowMs) dueNow++
        if (card.repetitions >= 3 && card.intervalDays >= 14) masteredCards++
        easeSum += card.easeFactor
    }
    val avgEase = if (cards.isEmpty()) Sm2.DEFAULT_EASE_FACTOR else easeSum / cards.size

    var reviewsToday = 0
    var totalReviews = 0
    var again = 0
    var hard = 0
    var good = 0
    var easy = 0
    val countsByDay = HashMap<Long, Int>(64)

    for (row in dailyCounts) {
        val count = row.n
        if (count <= 0) continue
        totalReviews += count
        val dayStart = parseIsoDateStartMillis(row.day, cal)
        if (dayStart != null) {
            countsByDay[dayStart] = (countsByDay[dayStart] ?: 0) + count
            if (dayStart == startOfToday) reviewsToday += count
        }
        when {
            row.quality < 3 -> again += count
            row.quality == ReviewGrade.HARD.quality -> hard += count
            row.quality == ReviewGrade.GOOD.quality -> good += count
            row.quality == ReviewGrade.EASY.quality -> easy += count
        }
    }

    fun buildRange(daysCount: Int, useShortName: Boolean): List<DailyReviewCount> {
        val result = ArrayList<DailyReviewCount>(daysCount)
        for (offset in daysCount - 1 downTo 0) {
            val dayStart = addDays(startOfToday, -offset, cal)
            cal.timeInMillis = dayStart
            val label = if (useShortName) {
                shortWeekdays[cal.get(Calendar.DAY_OF_WEEK)].take(3)
            } else {
                "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            }
            result.add(
                DailyReviewCount(
                    dayLabel = label,
                    dayStartMs = dayStart,
                    count = countsByDay[dayStart] ?: 0
                )
            )
        }
        return result
    }

    val (currentStreak, longestStreak) = computeStreaks(countsByDay.keys, startOfToday, cal)

    return StatsSnapshot(
        totalDecks = totalDecks,
        totalCards = cards.size,
        dueNow = dueNow,
        masteredCards = masteredCards,
        reviewsToday = reviewsToday,
        totalReviews = totalReviews,
        currentStreakDays = currentStreak,
        longestStreakDays = longestStreak,
        averageEaseFactor = avgEase,
        lastSevenDays = buildRange(7, useShortName = true),
        lastFourteenDays = buildRange(14, useShortName = false),
        lastThirtyDays = buildRange(30, useShortName = false),
        gradeBreakdown = GradeBreakdown(
            again = again,
            hard = hard,
            good = good,
            easy = easy
        )
    )
}

private fun parseIsoDateStartMillis(isoDay: String, cal: Calendar): Long? {
    if (isoDay.length < 10) return null
    val year = isoDay.substring(0, 4).toIntOrNull() ?: return null
    val month = isoDay.substring(5, 7).toIntOrNull() ?: return null
    val day = isoDay.substring(8, 10).toIntOrNull() ?: return null
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, month - 1)
    cal.set(Calendar.DAY_OF_MONTH, day)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun startOfDayMillis(timeMs: Long, cal: Calendar): Long {
    cal.timeInMillis = timeMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun addDays(dayStartMs: Long, days: Int, cal: Calendar): Long {
    cal.timeInMillis = dayStartMs
    cal.add(Calendar.DAY_OF_YEAR, days)
    return cal.timeInMillis
}

private fun computeStreaks(dayStarts: Set<Long>, todayStartMs: Long, cal: Calendar): Pair<Int, Int> {
    if (dayStarts.isEmpty()) return 0 to 0

    val sorted = dayStarts.toLongArray()
    sorted.sort()
    var longest = 1
    var run = 1
    for (i in 1 until sorted.size) {
        val expectedNext = addDays(sorted[i - 1], 1, cal)
        if (sorted[i] == expectedNext) {
            run += 1
            if (run > longest) longest = run
        } else {
            run = 1
        }
    }

    val yesterdayStartMs = addDays(todayStartMs, -1, cal)
    var anchor = when {
        todayStartMs in dayStarts -> todayStartMs
        yesterdayStartMs in dayStarts -> yesterdayStartMs
        else -> return 0 to longest
    }
    var current = 0
    while (anchor in dayStarts) {
        current += 1
        anchor = addDays(anchor, -1, cal)
    }
    return current to longest
}

fun formatRelativeRevision(lastRevisedAt: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (lastRevisedAt <= 0L) return "Not revised yet"
    val diffMs = (nowMs - lastRevisedAt).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2 -> "Revised just now"
        mins < 60 -> "Revised ${mins}m ago"
        hours < 24 -> "Revised ${hours}h ago"
        days == 1L -> "Revised yesterday"
        days < 30 -> "Revised ${days}d ago"
        else -> "Revised ${days / 30}mo ago"
    }
}

fun formatCardRevisionBadge(
    lastReviewedAt: Long,
    repetitions: Int,
    nowMs: Long = System.currentTimeMillis()
): String {
    if (lastReviewedAt <= 0L) {
        return if (repetitions > 0) "Revised" else "New"
    }
    val diffMs = (nowMs - lastReviewedAt).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 30 -> "${days}d ago"
        else -> "${days / 30}mo ago"
    }
}

fun parseBulkCardLines(rawText: String): List<Pair<String, String>> {
    return rawText
        .lineSequence()
        .mapNotNull { line ->
            val sep = line.indexOf('|')
            if (sep < 0) return@mapNotNull null
            val front = line.substring(0, sep).trim()
            val back = line.substring(sep + 1).trim()
            if (front.isEmpty() || back.isEmpty()) null else front to back
        }
        .toList()
}
