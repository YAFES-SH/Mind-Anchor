package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CardEntity
import com.example.data.DeckEntity
import com.example.data.DeckWithStats
import com.example.data.RecallRepository
import com.example.data.ReviewGrade
import com.example.data.StatsSnapshot
import com.example.notifications.ReminderScheduler
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DecksViewModel(private val repository: RecallRepository) : ViewModel() {
    val decks: StateFlow<List<DeckWithStats>?> = repository.observeDecksWithStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val matchingCardCountsByDeck: StateFlow<Map<Long, Int>> = combine(
        repository.observeAllCards(),
        _searchQuery
    ) { allCards, rawQuery ->
        val q = rawQuery.trim()
        if (q.isEmpty()) emptyMap()
        else {
            val counts = HashMap<Long, Int>()
            for (card in allCards) {
                if (
                    card.front.contains(q, ignoreCase = true) ||
                    card.back.contains(q, ignoreCase = true) ||
                    card.chapter.contains(q, ignoreCase = true)
                ) {
                    counts[card.deckId] = (counts[card.deckId] ?: 0) + 1
                }
            }
            counts
        }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun createDeck(
        name: String,
        description: String = "",
        subject: String = "",
        category: String = "",
        colorKey: String = "mint",
        onCreated: (Long) -> Unit = {}
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createDeck(name, description, subject, category, colorKey)
            onCreated(id)
        }
    }
}

class DeckDetailViewModel(
    private val repository: RecallRepository,
    private val deckId: Long
) : ViewModel() {
    val deck: StateFlow<DeckEntity?> = repository.observeDeck(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cards: StateFlow<List<CardEntity>> = repository.observeCardsByDeck(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateDeck(
        newName: String,
        newDescription: String,
        newSubject: String,
        newCategory: String,
        newColorKey: String
    ) {
        val current = deck.value ?: return
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateDeck(current, newName, newDescription, newSubject, newCategory, newColorKey)
        }
    }

    fun deleteDeck(context: Context, onDeleted: () -> Unit) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val cardIds = repository.deleteDeck(deckId)
            cardIds.forEach { id -> ReminderScheduler.cancelCardReminder(appContext, id) }
            onDeleted()
        }
    }

    fun deleteCard(context: Context, card: CardEntity) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            ReminderScheduler.cancelCardReminder(appContext, card.id)
            repository.deleteCard(card.id)
        }
    }

    fun restoreCard(context: Context, card: CardEntity) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            repository.restoreCard(card)
            if (card.reminderEnabled) {
                ReminderScheduler.scheduleCardReminder(
                    appContext,
                    card.id,
                    card.reminderHour,
                    card.reminderMinute,
                    card.reminderDateMillis,
                    card.reminderRepeatDaily
                )
            }
        }
    }

    fun bulkImportCards(
        pairs: List<Pair<String, String>>,
        chapter: String = "",
        onImported: (Int) -> Unit = {}
    ) {
        if (pairs.isEmpty()) return
        viewModelScope.launch {
            val count = repository.bulkCreateCards(deckId, pairs, chapter)
            onImported(count)
        }
    }
}

class CardEditViewModel(
    private val repository: RecallRepository,
    private val deckId: Long,
    private val cardId: Long?
) : ViewModel() {
    var front by mutableStateOf("")
        private set

    var back by mutableStateOf("")
        private set

    var chapter by mutableStateOf("")
        private set

    private val _colorKey = MutableStateFlow("cobalt")
    val colorKey: StateFlow<String> = _colorKey.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(false)
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(20)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(0)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    private val _reminderRepeatDaily = MutableStateFlow(true)
    val reminderRepeatDaily: StateFlow<Boolean> = _reminderRepeatDaily.asStateFlow()

    private val _reminderDateMillis = MutableStateFlow(0L)
    val reminderDateMillis: StateFlow<Long> = _reminderDateMillis.asStateFlow()

    private val _isLoaded = MutableStateFlow(cardId == null || cardId <= 0L)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            val deckColor = repository.getDeck(deckId)?.colorKey ?: "cobalt"
            if (cardId != null && cardId > 0L) {
                val existing = repository.getCard(cardId)
                if (existing != null) {
                    front = existing.front
                    back = existing.back
                    chapter = existing.chapter
                    _colorKey.value = existing.colorKey.ifBlank { deckColor }
                    _reminderEnabled.value = existing.reminderEnabled
                    _reminderHour.value = existing.reminderHour
                    _reminderMinute.value = existing.reminderMinute
                    _reminderRepeatDaily.value = existing.reminderRepeatDaily
                    _reminderDateMillis.value = existing.reminderDateMillis
                } else {
                    _colorKey.value = deckColor
                }
            } else {
                _colorKey.value = deckColor
            }
            _isLoaded.value = true
        }
    }

    fun updateFront(value: String) {
        front = value
    }

    fun updateBack(value: String) {
        back = value
    }

    fun updateChapter(value: String) {
        chapter = value
    }

    fun updateColorKey(value: String) {
        _colorKey.value = value
    }

    fun updateReminder(
        enabled: Boolean,
        hour: Int = _reminderHour.value,
        minute: Int = _reminderMinute.value,
        repeatDaily: Boolean = _reminderRepeatDaily.value,
        dateMillis: Long = _reminderDateMillis.value
    ) {
        _reminderEnabled.value = enabled
        _reminderHour.value = hour.coerceIn(0, 23)
        _reminderMinute.value = minute.coerceIn(0, 59)
        _reminderRepeatDaily.value = repeatDaily
        _reminderDateMillis.value = dateMillis
    }

    fun save(context: Context, onSaved: () -> Unit) {
        if (front.isBlank() || back.isBlank()) return
        val appContext = context.applicationContext
        val enabled = _reminderEnabled.value
        val hour = _reminderHour.value
        val minute = _reminderMinute.value
        val repeatDaily = _reminderRepeatDaily.value
        val dateMillis = _reminderDateMillis.value

        viewModelScope.launch {
            val savedId = repository.saveCard(
                deckId = deckId,
                cardId = cardId,
                front = front,
                back = back,
                chapter = chapter,
                colorKey = _colorKey.value,
                reminderEnabled = enabled,
                reminderHour = hour,
                reminderMinute = minute,
                reminderRepeatDaily = repeatDaily,
                reminderDateMillis = dateMillis
            )
            if (enabled) {
                ReminderScheduler.scheduleCardReminder(appContext, savedId, hour, minute, dateMillis, repeatDaily)
            } else {
                ReminderScheduler.cancelCardReminder(appContext, savedId)
            }
            onSaved()
        }
    }

    fun delete(context: Context, onDeleted: () -> Unit) {
        if (cardId == null || cardId <= 0L) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            ReminderScheduler.cancelCardReminder(appContext, cardId)
            repository.deleteCard(cardId)
            onDeleted()
        }
    }
}

@Immutable
data class StudyUiState(
    val isLoading: Boolean = true,
    val deckName: String = "",
    val deckColorKey: String = "cobalt",
    val deckColors: Map<Long, String> = emptyMap(),
    val cramMode: Boolean = false,
    val queue: List<CardEntity> = emptyList(),
    val initialTotal: Int = 0,
    val completedCount: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val againCount: Int = 0,
    val hardCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0,
    val showRequeuedBanner: Boolean = false,
    val requeuedToastNonce: Int = 0,
    val sessionCardIds: List<Long> = emptyList(),
    val singleCardMode: Boolean = false,
    val sessionReminderSummary: String? = null,
    val sessionFinished: Boolean = false
) {
    val currentCard: CardEntity? get() = queue.firstOrNull()
    val currentCardColorKey: String
        get() {
            val card = currentCard ?: return deckColorKey
            return card.colorKey.ifBlank { deckColors[card.deckId] ?: deckColorKey }
        }
    val progress: Float
        get() = if (initialTotal <= 0) 0f
        else (completedCount.toFloat() / initialTotal.toFloat()).coerceIn(0f, 1f)
    val totalGrades: Int get() = againCount + hardCount + goodCount + easyCount
}

class StudyViewModel(
    private val repository: RecallRepository,
    private val deckId: Long,
    private val cramMode: Boolean,
    private val singleCardId: Long? = null
) : ViewModel() {
    private val _state = MutableStateFlow(StudyUiState(cramMode = cramMode, singleCardMode = singleCardId != null && singleCardId > 0L))
    val state: StateFlow<StudyUiState> = _state.asStateFlow()

    init {
        loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val allDecks = repository.getAllDecks().associateBy { it.id }
            val deck = if (deckId > 0L) allDecks[deckId] else null
            val cards = if (singleCardId != null && singleCardId > 0L) {
                listOfNotNull(repository.getCard(singleCardId))
            } else {
                repository.getStudyQueue(deckId, cramMode)
            }
            val title = when {
                singleCardId != null && singleCardId > 0L -> deck?.name ?: "Card review"
                deckId <= 0L -> "All Due Chapters"
                else -> deck?.name ?: "Revise"
            }
            _state.value = StudyUiState(
                isLoading = false,
                deckName = title,
                deckColorKey = deck?.colorKey ?: "cobalt",
                deckColors = allDecks.mapValues { it.value.colorKey },
                cramMode = cramMode,
                singleCardMode = singleCardId != null && singleCardId > 0L,
                queue = cards,
                sessionCardIds = cards.map { it.id },
                initialTotal = cards.size,
                sessionFinished = false
            )
        }
    }

    fun revealAnswer() {
        _state.update { s ->
            if (!s.isAnswerRevealed && s.currentCard != null) s.copy(isAnswerRevealed = true) else s
        }
    }

    fun dismissRequeuedBanner() {
        _state.update { s ->
            if (s.showRequeuedBanner) s.copy(showRequeuedBanner = false) else s
        }
    }

    private var grading = false

    fun gradeCurrent(grade: ReviewGrade) {
        if (grading) return
        val current = _state.value.currentCard ?: return
        val isAgain = grade == ReviewGrade.AGAIN
        grading = true

        viewModelScope.launch {
            try {
                val (updatedCard, shouldRequeue) = withContext(Dispatchers.IO) {
                    repository.recordReview(current, grade)
                }
                _state.update { currentState ->
                    if (currentState.currentCard?.id != current.id) return@update currentState
                    val remaining = buildList(currentState.queue.size) {
                        for (i in 1 until currentState.queue.size) {
                            add(currentState.queue[i])
                        }
                        if (shouldRequeue) {
                            add(updatedCard)
                        }
                    }
                    currentState.copy(
                        queue = remaining,
                        completedCount = if (shouldRequeue) currentState.completedCount else currentState.completedCount + 1,
                        isAnswerRevealed = false,
                        againCount = currentState.againCount + if (grade == ReviewGrade.AGAIN) 1 else 0,
                        hardCount = currentState.hardCount + if (grade == ReviewGrade.HARD) 1 else 0,
                        goodCount = currentState.goodCount + if (grade == ReviewGrade.GOOD) 1 else 0,
                        easyCount = currentState.easyCount + if (grade == ReviewGrade.EASY) 1 else 0,
                        showRequeuedBanner = isAgain,
                        requeuedToastNonce = if (isAgain) currentState.requeuedToastNonce + 1 else currentState.requeuedToastNonce,
                        sessionFinished = remaining.isEmpty()
                    )
                }
            } finally {
                grading = false
            }
        }
    }

    fun setSessionReminder(
        context: Context,
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    ) {
        val appContext = context.applicationContext
        val currentState = _state.value
        viewModelScope.launch {
            val targetIds = withContext(Dispatchers.IO) {
                when {
                    singleCardId != null && singleCardId > 0L -> {
                        repository.applyReminderToCards(listOf(singleCardId), hour, minute, dateMillis, repeatDaily)
                        listOf(singleCardId)
                    }
                    deckId > 0L -> {
                        repository.applyReminderToDeck(deckId, hour, minute, dateMillis, repeatDaily)
                    }
                    else -> {
                        repository.applyReminderToCards(currentState.sessionCardIds, hour, minute, dateMillis, repeatDaily)
                        currentState.sessionCardIds
                    }
                }
            }
            for (id in targetIds) {
                ReminderScheduler.scheduleCardReminder(appContext, id, hour, minute, dateMillis, repeatDaily)
            }
            val summary = ReminderScheduler.formatReminderSummary(hour, minute, dateMillis, repeatDaily)
            _state.update { it.copy(sessionReminderSummary = summary) }
        }
    }

    fun restartCram() {
        viewModelScope.launch {
            val allDecks = repository.getAllDecks().associateBy { it.id }
            val deck = if (deckId > 0L) allDecks[deckId] else null
            val cards = when {
                singleCardId != null && singleCardId > 0L -> listOfNotNull(repository.getCard(singleCardId))
                deckId <= 0L -> repository.getAllCards()
                else -> repository.getStudyQueue(deckId, cramMode = true)
            }
            _state.value = StudyUiState(
                isLoading = false,
                deckName = when {
                    singleCardId != null && singleCardId > 0L -> deck?.name ?: "Card review"
                    deckId <= 0L -> "All Chapters"
                    else -> deck?.name ?: "Revise"
                },
                deckColorKey = deck?.colorKey ?: "cobalt",
                deckColors = allDecks.mapValues { it.value.colorKey },
                cramMode = true,
                singleCardMode = singleCardId != null && singleCardId > 0L,
                queue = cards,
                sessionCardIds = cards.map { it.id },
                initialTotal = cards.size,
                sessionFinished = false
            )
        }
    }
}

class StatsViewModel(repository: RecallRepository) : ViewModel() {
    val stats: StateFlow<StatsSnapshot> = repository.observeStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StatsSnapshot()
        )
}

class RecallViewModelFactory(
    private val repository: RecallRepository,
    private val deckId: Long = 0L,
    private val cardId: Long? = null,
    private val cramMode: Boolean = false
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DecksViewModel::class.java) -> DecksViewModel(repository) as T
            modelClass.isAssignableFrom(DeckDetailViewModel::class.java) -> DeckDetailViewModel(repository, deckId) as T
            modelClass.isAssignableFrom(CardEditViewModel::class.java) -> CardEditViewModel(repository, deckId, cardId) as T
            modelClass.isAssignableFrom(StudyViewModel::class.java) -> StudyViewModel(repository, deckId, cramMode, cardId) as T
            modelClass.isAssignableFrom(StatsViewModel::class.java) -> StatsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
