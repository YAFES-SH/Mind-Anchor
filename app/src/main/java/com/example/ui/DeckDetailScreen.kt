package com.example.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CardEntity
import com.example.data.DeckCategories
import com.example.data.Sm2
import com.example.data.formatCardRevisionBadge
import com.example.data.formatRelativeRevision
import com.example.data.parseBulkCardLines
import com.example.notifications.ReminderScheduler
import com.example.ui.components.PearlescentSquircleBadge
import com.example.ui.components.subjectIcon
import com.example.ui.theme.CardPaletteStyle
import com.example.ui.theme.LocalAnimatedVisibilityScope
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSharedTransitionScope
import com.example.ui.theme.pressScale
import com.example.ui.theme.resolveCardPalette
import kotlinx.coroutines.launch

private val DeckOverviewShape = RoundedCornerShape(24.dp)
private val DeckDetailPillShape = RoundedCornerShape(999.dp)
private val DeckCardRowShape = RoundedCornerShape(20.dp)
private val SwipeDeleteBgColor = Color(0xFFDC2626)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DeckDetailScreen(
    viewModel: DeckDetailViewModel,
    initialDeckId: Long = 0L,
    initialColorKey: String = "mint",
    sharedSource: String = "home",
    onBack: () -> Unit,
    onStartStudy: (Boolean) -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (Long) -> Unit,
    onPlayCard: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deck by viewModel.deck.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val resolvedColorKey = deck?.colorKey?.ifBlank { initialColorKey } ?: initialColorKey
    val deckPalette = remember(resolvedColorKey) { resolveCardPalette(resolvedColorKey) }

    var query by remember { mutableStateOf("") }
    var selectedChapter by remember { mutableStateOf("All") }
    var showEditDeckDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val now = remember(cards) { System.currentTimeMillis() }
    val (dueCount, masteredCount) = remember(cards, now) {
        var due = 0
        var mastered = 0
        for (card in cards) {
            if (card.dueDate <= now) due++
            if (card.repetitions >= 3 && card.intervalDays >= 14) mastered++
        }
        due to mastered
    }

    val availableChapters = remember(cards) {
        val chapters = cards.mapNotNull { card ->
            card.chapter.trim().takeIf { it.isNotEmpty() }
        }.distinct().sorted()
        if (chapters.isEmpty()) emptyList() else listOf("All") + chapters
    }

    LaunchedEffect(availableChapters) {
        if (selectedChapter != "All" && selectedChapter !in availableChapters) {
            selectedChapter = "All"
        }
    }

    val filteredCards by remember(cards, query, selectedChapter) {
        derivedStateOf {
            val q = query.trim()
            cards.filter { card ->
                val matchesChapter = selectedChapter == "All" ||
                    card.chapter.trim().equals(selectedChapter, ignoreCase = true)
                if (!matchesChapter) return@filter false
                if (q.isEmpty()) true
                else card.front.contains(q, ignoreCase = true) ||
                    card.back.contains(q, ignoreCase = true) ||
                    card.chapter.contains(q, ignoreCase = true)
            }
        }
    }

    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalAnimatedVisibilityScope.current
    val effectiveDeckId = deck?.id ?: initialDeckId
    val overviewSharedModifier = if (sharedScope != null && visibilityScope != null && effectiveDeckId > 0L) {
        with(sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "deck-$sharedSource-$effectiveDeckId"),
                animatedVisibilityScope = visibilityScope,
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
            )
        }
    } else Modifier

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            val dismissState = rememberSwipeToDismissBoxState()
            LaunchedEffect(dismissState.currentValue) {
                if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
            }
            LaunchedEffect(snackbarHostState.currentSnackbarData) {
                if (snackbarHostState.currentSnackbarData != null) {
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }
            }
            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {},
                content = { SnackbarHost(snackbarHostState) }
            )
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = deck?.name ?: "Chapter",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("deck_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showBulkImportDialog = true },
                        modifier = Modifier.testTag("deck_bulk_import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Bulk import cards"
                        )
                    }
                    IconButton(
                        onClick = { showEditDeckDialog = true },
                        modifier = Modifier.testTag("deck_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit deck"
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("deck_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete deck",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCard,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Card") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = DeckDetailPillShape,
                modifier = Modifier.testTag("add_card_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "overview") {
                    val titleInk = deckPalette.onCardTitle(isDark)
                    val subtitleInk = deckPalette.onCardSubtitle(isDark)
                    val onCardAccent = deckPalette.onCardAccent(isDark)
                    val currentDeck = deck
                    val resolvedCategory = remember(currentDeck) {
                        if (currentDeck == null) "Other"
                        else DeckCategories.resolveCategory(
                            currentDeck.category,
                            currentDeck.subject,
                            currentDeck.name,
                            currentDeck.description
                        )
                    }
                    val eyebrowText = remember(currentDeck) {
                        if (currentDeck == null) "OTHER"
                        else DeckCategories.formatEyebrow(
                            category = currentDeck.category,
                            subject = currentDeck.subject,
                            deckName = currentDeck.name,
                            description = currentDeck.description
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(overviewSharedModifier)
                            .clip(DeckOverviewShape)
                            .background(brush = deckPalette.cardBrush(isDark))
                            .border(1.dp, deckPalette.cardBorder(isDark), DeckOverviewShape)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PearlescentSquircleBadge(
                                    palette = deckPalette,
                                    icon = subjectIcon(currentDeck?.subject.orEmpty().ifBlank { resolvedCategory }),
                                    size = 52.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = eyebrowText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = onCardAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val overviewRevised = remember(currentDeck?.lastRevisedAt) {
                                        formatRelativeRevision(currentDeck?.lastRevisedAt ?: 0L)
                                    }
                                    Text(
                                        text = overviewRevised,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = titleInk
                                    )
                                    val deckDescription = currentDeck?.description.orEmpty()
                                    if (deckDescription.isNotBlank()) {
                                        Text(
                                            text = deckDescription,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subtitleInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                MiniDeckStat("Due", dueCount.toString(), onCardAccent, subtitleInk)
                                MiniDeckStat("Cards", cards.size.toString(), titleInk, subtitleInk)
                                MiniDeckStat("Mastered", masteredCount.toString(), Color(0xFFA7F3D0), subtitleInk)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onStartStudy(false) },
                                    enabled = cards.isNotEmpty(),
                                    shape = DeckDetailPillShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = deckPalette.lightGradStart,
                                        disabledContainerColor = Color.White.copy(alpha = 0.30f),
                                        disabledContentColor = Color.White.copy(alpha = 0.72f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("study_due_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (dueCount > 0) "Revise ($dueCount)" else "Revise all",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onStartStudy(true) },
                                    enabled = cards.isNotEmpty(),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = deckPalette.frostedPillBg(isDark),
                                        contentColor = titleInk,
                                        disabledContainerColor = deckPalette.frostedPillBg(isDark).copy(alpha = 0.5f),
                                        disabledContentColor = titleInk.copy(alpha = 0.5f)
                                    ),
                                    border = BorderStroke(1.dp, deckPalette.frostedPillBorder(isDark)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("study_cram_button")
                                ) {
                                    Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Cram all",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (cards.isNotEmpty()) {
                    item(key = "search") {
                        CompactSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Search question, answer, or chapter...",
                            modifier = Modifier.testTag("deck_search_input")
                        )
                    }
                }

                if (availableChapters.isNotEmpty()) {
                    item(key = "chapter_filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableChapters.forEach { chapterLabel ->
                                val selected = chapterLabel == selectedChapter
                                Surface(
                                    shape = DeckDetailPillShape,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(DeckDetailPillShape)
                                        .clickable(role = Role.Tab) { selectedChapter = chapterLabel }
                                        .testTag("chapter_filter_chip_$chapterLabel")
                                ) {
                                    Text(
                                        text = chapterLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "cards_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedChapter == "All") {
                                "Flashcards (${filteredCards.size})"
                            } else {
                                "$selectedChapter (${filteredCards.size})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (cards.isNotEmpty()) {
                            Text(
                                text = "Swipe left to delete",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (filteredCards.isEmpty()) {
                    item(key = "empty_cards") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Style,
                                    contentDescription = null,
                                    tint = deckPalette.accent(isDark),
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (cards.isEmpty()) "No cards yet" else "No matching cards",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                val emptyHint = remember(cards.isEmpty()) {
                                    if (cards.isEmpty()) {
                                        buildAnnotatedString {
                                            append("Tap ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Add Card") }
                                            append(" to create a flashcard with its own chapter, color, and reminder.")
                                        }
                                    } else {
                                        buildAnnotatedString {
                                            append("Try another chapter or search term.")
                                        }
                                    }
                                }
                                Text(
                                    text = emptyHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredCards,
                        key = { it.id },
                        contentType = { "card" }
                    ) { card ->
                        val deckColorKey = resolvedColorKey
                        val cardPalette = remember(card.colorKey, deckColorKey) {
                            resolveCardPalette(card.colorKey.ifBlank { deckColorKey })
                        }
                        Box(modifier = Modifier.animateItem()) {
                            SwipeableCardRow(
                                card = card,
                                palette = cardPalette,
                                isDark = isDark,
                                nowMs = now,
                                onClick = { onEditCard(card.id) },
                                onPlayClick = { onPlayCard(card.id) },
                                onDelete = {
                                    viewModel.deleteCard(context, card)
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Card deleted",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreCard(context, card)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDeckDialog && deck != null) {
        DeckEditorDialog(
            title = "Edit book deck",
            confirmLabel = "Save",
            initialName = deck!!.name,
            initialDescription = deck!!.description,
            initialSubject = deck!!.subject,
            initialCategory = deck!!.category,
            initialColorKey = deck!!.colorKey,
            onDismiss = { showEditDeckDialog = false },
            onConfirm = { newName, newDesc, newSubject, newCategory, newColor ->
                viewModel.updateDeck(newName, newDesc, newSubject, newCategory, newColor)
                showEditDeckDialog = false
            }
        )
    }

    if (showBulkImportDialog) {
        BulkImportDialog(
            defaultChapter = if (selectedChapter != "All") selectedChapter else "",
            onDismiss = { showBulkImportDialog = false },
            onImport = { pairs, chapter ->
                showBulkImportDialog = false
                viewModel.bulkImportCards(pairs, chapter) { count ->
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Imported $count card${if (count == 1) "" else "s"}",
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this deck?") },
            text = { Text("All ${cards.size} cards inside \"${deck?.name.orEmpty()}\" will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteDeck(context, onBack)
                    },
                    modifier = Modifier.testTag("confirm_delete_deck_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SwipeableCardRow(
    card: CardEntity,
    palette: CardPaletteStyle,
    isDark: Boolean,
    nowMs: Long,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(DeckCardRowShape)
                    .background(SwipeDeleteBgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete card",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        content = {
            PearlescentCardRow(
                card = card,
                palette = palette,
                isDark = isDark,
                nowMs = nowMs,
                onClick = onClick,
                onPlayClick = onPlayClick
            )
        }
    )
}

@Composable
private fun BulkImportDialog(
    defaultChapter: String,
    onDismiss: () -> Unit,
    onImport: (pairs: List<Pair<String, String>>, chapter: String) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    var chapter by remember(defaultChapter) { mutableStateOf(defaultChapter) }
    val validPairs by remember(rawText) {
        derivedStateOf { parseBulkCardLines(rawText) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Bulk import cards", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Paste one card per line as Question | Answer. Lines without | are skipped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter (optional)") },
                    placeholder = { Text("e.g., Chapter 2") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_chapter_input")
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = { Text("What is mitosis? | Cell division\nSI unit of force | Newton") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_import_text_input")
                )
                Text(
                    text = "${validPairs.size} valid card${if (validPairs.size == 1) "" else "s"} detected",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (validPairs.isNotEmpty()) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(validPairs, chapter.trim()) },
                enabled = validPairs.isNotEmpty(),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("bulk_import_confirm_button")
            ) {
                Text("Import (${validPairs.size})", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MiniDeckStat(
    label: String,
    value: String,
    color: Color,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
    }
}

@Composable
private fun PearlescentCardRow(
    card: CardEntity,
    palette: CardPaletteStyle,
    isDark: Boolean,
    nowMs: Long,
    onClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val isDue = card.dueDate <= nowMs
    val onCardAccent = palette.onCardAccent(isDark)
    val badgeText = if (isDue) "Due" else Sm2.formatInterval(card.intervalDays)
    val revisionStatus = remember(card.lastReviewedAt, card.repetitions, nowMs) {
        formatCardRevisionBadge(card.lastReviewedAt, card.repetitions, nowMs)
    }
    val reminderLabel = remember(
        card.reminderEnabled,
        card.reminderHour,
        card.reminderMinute,
        card.reminderDateMillis,
        card.reminderRepeatDaily
    ) {
        if (card.reminderEnabled) {
            ReminderScheduler.formatReminderSummary(
                card.reminderHour,
                card.reminderMinute,
                card.reminderDateMillis,
                card.reminderRepeatDaily
            )
        } else null
    }

    val titleInk = palette.onCardTitle(isDark)
    val subtitleInk = palette.onCardSubtitle(isDark)
    val frostedBg = palette.frostedPillBg(isDark)
    val frostedBorder = palette.frostedPillBorder(isDark)
    val shape = DeckCardRowShape
    val rowInteractionSource = remember { MutableInteractionSource() }
    val playInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(rowInteractionSource)
            .clip(shape)
            .background(brush = palette.cardBrush(isDark))
            .border(1.dp, palette.cardBorder(isDark), shape)
            .testTag("card_row_${card.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = rowInteractionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(start = 16.dp, end = 66.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (card.chapter.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, frostedBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = card.chapter.trim(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = titleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.back.isNotBlank()) {
                    Text(
                        text = card.back,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(frostedBg)
                            .border(1.dp, frostedBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDue) onCardAccent else titleInk
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(frostedBg)
                            .border(1.dp, frostedBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = revisionStatus,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = subtitleInk
                        )
                    }
                    if (reminderLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = "Reminder set",
                                tint = onCardAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = reminderLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = onCardAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .pressScale(playInteractionSource, pressed = 0.90f)
                .minimumInteractiveComponentSize()
                .size(42.dp)
                .clip(CircleShape)
                .background(frostedBg)
                .border(1.dp, frostedBorder, CircleShape)
                .clickable(
                    interactionSource = playInteractionSource,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = onPlayClick
                )
                .testTag("card_play_button_${card.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Revise card",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
