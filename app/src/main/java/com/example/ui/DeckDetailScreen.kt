package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CardEntity
import com.example.data.DeckCategories
import com.example.data.Sm2
import com.example.data.formatRelativeRevision
import com.example.notifications.ReminderScheduler
import com.example.ui.components.PearlescentSquircleBadge
import com.example.ui.components.subjectIcon
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.LocalIsDarkTheme

private val DeckOverviewShape = RoundedCornerShape(24.dp)
private val DeckDetailPillShape = RoundedCornerShape(999.dp)
private val DeckCardRowShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailScreen(
    viewModel: DeckDetailViewModel,
    onBack: () -> Unit,
    onStartStudy: (Boolean) -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (Long) -> Unit,
    onPlayCard: (Long) -> Unit
) {
    val context = LocalContext.current
    val deck by viewModel.deck.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val deckPalette = remember(deck?.colorKey) { CardColorTheme.fromKey(deck?.colorKey) }

    var query by remember { mutableStateOf("") }
    var showEditDeckDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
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
    val filteredCards = remember(cards, query) {
        val q = query.trim()
        if (q.isEmpty()) cards
        else cards.filter {
            it.front.contains(q, ignoreCase = true) || it.back.contains(q, ignoreCase = true)
        }
    }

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
                    val eyebrowText = remember(resolvedCategory, currentDeck?.subject) {
                        val cleanSubject = currentDeck?.subject.orEmpty().trim()
                        if (cleanSubject.isNotBlank() && !cleanSubject.equals(resolvedCategory, ignoreCase = true)) {
                            "${resolvedCategory.uppercase()} • ${cleanSubject.uppercase()}"
                        } else {
                            resolvedCategory.uppercase()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    colorTheme = deckPalette,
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

                if (cards.size >= 4) {
                    item(key = "search") {
                        CompactSearchBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Filter cards...",
                            modifier = Modifier.testTag("deck_search_input")
                        )
                    }
                }

                item(key = "cards_header") {
                    Text(
                        text = "Flashcards (${filteredCards.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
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
                                Text(
                                    text = if (cards.isEmpty()) "Tap Add Card to create a flashcard with its own color and reminder."
                                    else "Try another search term.",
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
                        val deckColorKey = deck?.colorKey
                        val cardPalette = remember(card.colorKey, deckColorKey) {
                            CardColorTheme.fromKey(card.colorKey.ifBlank { deckColorKey })
                        }
                        PearlescentCardRow(
                            card = card,
                            palette = cardPalette,
                            isDark = isDark,
                            nowMs = now,
                            onClick = { onEditCard(card.id) },
                            onPlayClick = { onPlayCard(card.id) }
                        )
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
    palette: CardColorTheme,
    isDark: Boolean,
    nowMs: Long,
    onClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val isDue = card.dueDate <= nowMs
    val onCardAccent = palette.onCardAccent(isDark)
    val badgeText = if (isDue) "Due" else Sm2.formatInterval(card.intervalDays)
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
    val frostedBg = palette.frostedPillBg(isDark)
    val frostedBorder = palette.frostedPillBorder(isDark)
    val shape = DeckCardRowShape
    val rowInteractionSource = remember { MutableInteractionSource() }
    val playInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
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
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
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
