package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalIsDarkTheme

private val HeroCardShape = RoundedCornerShape(24.dp)
private val RevisePillShape = RoundedCornerShape(999.dp)

@Composable
fun ReviseHubScreen(
    viewModel: DecksViewModel,
    onStartAllDue: () -> Unit,
    onStartDeckStudy: (Long, Boolean) -> Unit,
    onOpenDeck: (Long, String, String) -> Unit,
    onGoHome: () -> Unit
) {
    val decksOrNull by viewModel.decks.collectAsStateWithLifecycle()
    val isLoadingDecks = decksOrNull == null
    val decks = decksOrNull.orEmpty()
    val isDark = LocalIsDarkTheme.current

    val dueDecks = remember(decks) {
        decks.filter { it.dueCards > 0 }.sortedByDescending { it.dueCards }
    }
    val staleDecks = remember(decks) {
        decks
            .filter { it.dueCards == 0 && it.totalCards > 0 }
            .sortedBy { it.deck.lastRevisedAt }
    }
    val hasAnyCards = remember(decks) { decks.any { it.totalCards > 0 } }
    val hasAnyRevised = remember(decks) { decks.any { it.deck.lastRevisedAt > 0L } }
    val totalDue = remember(dueDecks) { dueDecks.sumOf { it.dueCards } }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val heroBrush = remember(primary) {
        Brush.linearGradient(
            colors = listOf(primary.copy(alpha = 0.85f), primary),
            start = Offset(0f, Float.POSITIVE_INFINITY),
            end = Offset(Float.POSITIVE_INFINITY, 0f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 144.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "title", contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Revise",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Never miss an older chapter or lecture.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isLoadingDecks) item(key = "hero_queue", contentType = "hero") {
                Surface(
                    shape = HeroCardShape,
                    color = if (totalDue > 0) primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (totalDue > 0) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (totalDue > 0) Modifier.background(brush = heroBrush)
                                    else Modifier
                                )
                                .padding(22.dp)
                        ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        totalDue > 0 -> Icons.Rounded.FlashOn
                                        decks.isEmpty() || !hasAnyCards || !hasAnyRevised -> Icons.Rounded.AutoStories
                                        else -> Icons.Rounded.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        totalDue > 0 -> onPrimary
                                        decks.isEmpty() || !hasAnyCards || !hasAnyRevised -> primary
                                        else -> EmeraldSuccess
                                    },
                                    modifier = Modifier.size(30.dp)
                                )
                                Column {
                                    Text(
                                        text = when {
                                            totalDue > 0 -> "$totalDue card${if (totalDue == 1) "" else "s"} due across ${dueDecks.size} deck${if (dueDecks.size == 1) "" else "s"}"
                                            decks.isEmpty() -> "No chapters added yet"
                                            !hasAnyCards -> "Add flashcards to begin"
                                            !hasAnyRevised -> "No chapters revised yet"
                                            else -> "All chapters are up to date"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (totalDue > 0) onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            totalDue > 0 -> "Smart revision queue brings overdue cards first."
                                            decks.isEmpty() -> "Create your first book deck on Home to start revising."
                                            !hasAnyCards -> "Open a deck on Home and add your first Q&A cards."
                                            !hasAnyRevised -> "Pick any chapter below to start your first revision."
                                            else -> "Pick any chapter below to refresh ahead of exams."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (totalDue > 0) onPrimary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (totalDue > 0) {
                                Button(
                                    onClick = onStartAllDue,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = onPrimary,
                                        contentColor = primary
                                    ),
                                    shape = RevisePillShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("revise_all_due_button")
                                ) {
                                    Text(
                                        "Revise all due now",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            } else if (decks.isEmpty() || !hasAnyCards) {
                                Button(
                                    onClick = onGoHome,
                                    shape = RevisePillShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("revise_go_home_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (decks.isEmpty()) "Go to Home & create deck" else "Open Home to add cards",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (dueDecks.isNotEmpty()) {
                item(key = "due_header", contentType = "section_header") {
                    Text(
                        text = "Due today",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(
                    items = dueDecks,
                    key = { "due_${it.deck.id}" },
                    contentType = { "deck" }
                ) { item ->
                    Box(modifier = Modifier.animateItem()) {
                        PearlescentChapterCard(
                            item = item,
                            isDark = isDark,
                            sharedSource = "revise",
                            onClick = { onOpenDeck(item.deck.id, "revise", item.deck.colorKey) },
                            onStudyClick = { onStartDeckStudy(item.deck.id, false) }
                        )
                    }
                }
            }

            if (staleDecks.isNotEmpty()) {
                item(key = "stale_header", contentType = "section_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Refresh older chapters",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                items(
                    items = staleDecks,
                    key = { "stale_${it.deck.id}" },
                    contentType = { "deck" }
                ) { item ->
                    Box(modifier = Modifier.animateItem()) {
                        PearlescentChapterCard(
                            item = item,
                            isDark = isDark,
                            sharedSource = "revise",
                            onClick = { onOpenDeck(item.deck.id, "revise", item.deck.colorKey) },
                            onStudyClick = { onStartDeckStudy(item.deck.id, true) }
                        )
                    }
                }
            }
        }
    }
}
