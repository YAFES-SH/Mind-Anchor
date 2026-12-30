package com.example.ui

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPreferences
import com.example.data.DeckCategories
import com.example.data.DeckWithStats
import com.example.data.formatRelativeRevision
import com.example.ui.components.ColorSwatchPicker
import com.example.ui.components.PearlescentSquircleBadge
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.subjectIcon
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemeMode
import java.util.Calendar
import java.util.TimeZone

private val DeckCardShape = RoundedCornerShape(24.dp)
private val GuideCardShape = RoundedCornerShape(22.dp)
private val PillShape = RoundedCornerShape(999.dp)

private data class IndexedDeckItem(
    val item: DeckWithStats,
    val resolvedCategory: String,
    val eyebrowText: String,
    val searchableText: String
)

private fun buildRestartGreeting(userName: String, launchCycle: Int): String {
    val cleanName = userName.trim().substringBefore(" ")
    val hour = Calendar.getInstance(TimeZone.getDefault()).get(Calendar.HOUR_OF_DAY)
    val timeGreeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }
    val templates = listOf("Hello", timeGreeting, "Hi!")
    val chosen = templates[kotlin.math.abs(launchCycle) % templates.size]
    return when {
        cleanName.isBlank() -> chosen
        chosen.endsWith("!") -> "$chosen $cleanName"
        else -> "$chosen, $cleanName"
    }
}

@Composable
fun DecksScreen(
    viewModel: DecksViewModel,
    prefState: AppPreferences,
    launchCycle: Int,
    onOpenDeck: (Long) -> Unit,
    onQuickStudy: (Long, Boolean) -> Unit,
    onStartAllDue: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onToggleTheme: (ThemeMode) -> Unit,
    onDismissGuide: () -> Unit
) {
    val decksOrNull by viewModel.decks.collectAsStateWithLifecycle()
    val isLoadingDecks = decksOrNull == null
    val decks = decksOrNull.orEmpty()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val matchingCardCountsByDeck by viewModel.matchingCardCountsByDeck.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current

    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val indexedDecks = remember(decks) {
        decks.map { item ->
            val resolvedCategory = DeckCategories.resolveCategory(
                item.deck.category,
                item.deck.subject,
                item.deck.name,
                item.deck.description
            )
            val cleanSubject = item.deck.subject.trim()
            val eyebrow = if (cleanSubject.isNotBlank() && !cleanSubject.equals(resolvedCategory, ignoreCase = true)) {
                "${resolvedCategory.uppercase()} • ${cleanSubject.uppercase()}"
            } else {
                resolvedCategory.uppercase()
            }
            val searchable = buildString {
                append(item.deck.name)
                append('\n')
                append(item.deck.subject)
                append('\n')
                append(item.deck.description)
                append('\n')
                append(resolvedCategory)
            }
            IndexedDeckItem(
                item = item,
                resolvedCategory = resolvedCategory,
                eyebrowText = eyebrow,
                searchableText = searchable
            )
        }
    }

    val availableCategories = remember(indexedDecks) {
        val active = indexedDecks.map { it.resolvedCategory }.distinct().sorted()
        listOf("All") + active
    }

    val filteredDecks by remember(indexedDecks, searchQuery, selectedCategory, matchingCardCountsByDeck) {
        derivedStateOf {
            val q = searchQuery.trim()
            indexedDecks.filter { entry ->
                val matchesCategory = selectedCategory == "All" ||
                    entry.resolvedCategory.equals(selectedCategory, ignoreCase = true)
                if (!matchesCategory) return@filter false
                if (q.isEmpty()) return@filter true
                entry.searchableText.contains(q, ignoreCase = true) ||
                    (matchingCardCountsByDeck[entry.item.deck.id] ?: 0) > 0
            }
        }
    }

    val totalDue = remember(decks) { decks.sumOf { it.dueCards } }
    val forgottenCount = remember(decks) {
        val threeDaysMs = 3 * 86_400_000L
        val now = System.currentTimeMillis()
        decks.count { it.totalCards > 0 && (it.deck.lastRevisedAt == 0L || now - it.deck.lastRevisedAt > threeDaysMs) }
    }

    val greetingText = remember(prefState.userName, launchCycle) {
        buildRestartGreeting(prefState.userName, launchCycle)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 86.dp)
                    .testTag("add_deck_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add deck")
            }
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
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 184.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clean open top bar — NOT a card
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ProfileAvatar(
                                name = prefState.userName.ifBlank { "Student" },
                                avatarPath = prefState.avatarPath,
                                size = 48.dp,
                                onClick = onOpenProfileSettings,
                                modifier = Modifier.testTag("home_avatar_button")
                            )
                            Column {
                                Text(
                                    text = greetingText,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = prefState.userRole.ifBlank { "Student" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        // High-contrast theme toggle button
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onToggleTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                                }
                                .testTag("home_theme_toggle"),
                            shape = CircleShape,
                            color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                            border = BorderStroke(
                                1.4.dp,
                                if (isDark) Color(0xFF3E485F) else Color(0xFFAAB8CC)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Switch theme",
                                    tint = if (isDark) Color(0xFFFCD34D) else Color(0xFF0B1220),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                // Single-line compact search bar searching decks + card questions & answers
                item(key = "search", contentType = "search") {
                    CompactSearchBar(
                        query = searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        placeholder = "Search...",
                        modifier = Modifier.testTag("home_search_input")
                    )
                }

                // Today's Focus Banner (follows system primary color!)
                if (totalDue > 0) {
                    item(key = "focus_banner", contentType = "banner") {
                        val primary = MaterialTheme.colorScheme.primary
                        val onPrimary = MaterialTheme.colorScheme.onPrimary
                        val bannerBrush = remember(primary) {
                            Brush.linearGradient(
                                colors = listOf(primary.copy(alpha = 0.86f), primary),
                                start = Offset(0f, Float.POSITIVE_INFINITY),
                                end = Offset(Float.POSITIVE_INFINITY, 0f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DeckCardShape)
                                .background(brush = bannerBrush)
                                .border(1.dp, Color.White.copy(alpha = 0.22f), DeckCardShape)
                                .clickable(role = Role.Button, onClick = onStartAllDue)
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                                .testTag("revise_today_banner")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$totalDue card${if (totalDue == 1) "" else "s"} ready to revise",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = onPrimary
                                    )
                                    Text(
                                        text = if (forgottenCount > 0) "$forgottenCount deck${if (forgottenCount == 1) "" else "s"} waiting for a refresher"
                                        else "Keep your streak glowing today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onPrimary.copy(alpha = 0.88f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Surface(
                                    shape = PillShape,
                                    color = onPrimary
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Revise",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dismissible Quick Guide
                if (prefState.showQuickGuide) {
                    item(key = "quick_guide", contentType = "guide") {
                        QuickStartGuideStrip(
                            isDark = isDark,
                            onDismiss = onDismissGuide
                        )
                    }
                }

                // Horizontal Category Pills (resolved from manual choice or auto-detection)
                if (availableCategories.size > 1) {
                    item(key = "categories", contentType = "categories") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableCategories.forEach { cat ->
                                val selected = cat == selectedCategory
                                Surface(
                                    shape = PillShape,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clickable(role = Role.Tab) { selectedCategory = cat }
                                        .testTag("category_chip_$cat")
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Title
                item(key = "section_title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedCategory == "All") "Your library" else selectedCategory,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filteredDecks.size} deck${if (filteredDecks.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isLoadingDecks && filteredDecks.isEmpty()) {
                    item(key = "empty") {
                        EmptyChaptersState(
                            hasSearch = searchQuery.isNotBlank() || selectedCategory != "All",
                            onCreateChapter = { showCreateDialog = true }
                        )
                    }
                } else if (filteredDecks.isNotEmpty()) {
                    items(
                        items = filteredDecks,
                        key = { it.item.deck.id },
                        contentType = { "deck" }
                    ) { entry ->
                        val item = entry.item
                        PearlescentChapterCard(
                            item = item,
                            isDark = isDark,
                            matchedCardCount = matchingCardCountsByDeck[item.deck.id] ?: 0,
                            precomputedCategory = entry.resolvedCategory,
                            precomputedEyebrow = entry.eyebrowText,
                            onClick = { onOpenDeck(item.deck.id) },
                            onStudyClick = {
                                val cram = item.dueCards == 0 && item.totalCards > 0
                                onQuickStudy(item.deck.id, cram)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        DeckEditorDialog(
            title = "New book deck",
            confirmLabel = "Create deck",
            initialName = "",
            initialDescription = "",
            initialSubject = "",
            initialCategory = if (selectedCategory != "All") selectedCategory else "",
            initialColorKey = CardColorTheme.entries[decks.size % CardColorTheme.entries.size].key,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, subject, category, colorKey ->
                viewModel.createDeck(name, desc, subject, category, colorKey) {
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
fun CompactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStartGuideStrip(
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GuideCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick guide",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hide guide",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "Tap + to add a book or course, pick or auto-detect its category, add Q&A cards with optional reminders, then tap Revise.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Rich flat diagonal-gradient deck card (deep bottom-left -> glowing top-right)
 * with crisp white ink and frosted glass chips in both Light & Dark themes.
 */
@Composable
fun PearlescentChapterCard(
    item: DeckWithStats,
    isDark: Boolean,
    matchedCardCount: Int = 0,
    precomputedCategory: String? = null,
    precomputedEyebrow: String? = null,
    onClick: () -> Unit,
    onStudyClick: () -> Unit
) {
    val palette = remember(item.deck.colorKey) { CardColorTheme.fromKey(item.deck.colorKey) }
    val onCardAccent = palette.onCardAccent(isDark)
    val titleInk = palette.onCardTitle(isDark)
    val subtitleInk = palette.onCardSubtitle(isDark)
    val frostedBg = palette.frostedPillBg(isDark)
    val frostedBorder = palette.frostedPillBorder(isDark)

    val resolvedCategory = precomputedCategory ?: remember(item.deck.category, item.deck.subject, item.deck.name, item.deck.description) {
        DeckCategories.resolveCategory(
            item.deck.category,
            item.deck.subject,
            item.deck.name,
            item.deck.description
        )
    }
    val eyebrowText = precomputedEyebrow ?: remember(resolvedCategory, item.deck.subject) {
        val cleanSubject = item.deck.subject.trim()
        if (cleanSubject.isNotBlank() && !cleanSubject.equals(resolvedCategory, ignoreCase = true)) {
            "${resolvedCategory.uppercase()} • ${cleanSubject.uppercase()}"
        } else {
            resolvedCategory.uppercase()
        }
    }
    val masteryFraction = if (item.totalCards > 0) {
        item.masteredCards.toFloat() / item.totalCards.toFloat()
    } else 0f
    val revisedLabel = remember(item.deck.lastRevisedAt) {
        formatRelativeRevision(item.deck.lastRevisedAt)
    }

    val cardInteractionSource = remember { MutableInteractionSource() }
    val playInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DeckCardShape)
            .background(brush = palette.cardBrush(isDark))
            .border(
                width = 1.dp,
                color = palette.cardBorder(isDark),
                shape = DeckCardShape
            )
            .testTag("deck_card_${item.deck.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = cardInteractionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = if (item.totalCards > 0) 56.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PearlescentSquircleBadge(
                    colorTheme = palette,
                    icon = subjectIcon(item.deck.subject.ifBlank { resolvedCategory }),
                    size = 48.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = eyebrowText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = onCardAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.deck.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = titleInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.deck.description.isNotBlank()) {
                        Text(
                            text = item.deck.description,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = subtitleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(frostedBg)
                            .border(1.dp, frostedBorder, PillShape)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (item.dueCards == 0 && item.totalCards > 0) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFFA7F3D0),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = when {
                                    item.totalCards == 0 -> "0 Cards"
                                    item.dueCards > 0 -> "${item.dueCards} due"
                                    else -> "Caught up"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (item.dueCards > 0) onCardAccent else titleInk
                            )
                        }
                    }

                    if (item.totalCards > 0) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(frostedBg)
                                .border(1.dp, frostedBorder, PillShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${item.totalCards} card${if (item.totalCards == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = subtitleInk
                            )
                        }
                    }

                    if (matchedCardCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(Color.White.copy(alpha = 0.28f))
                                .border(1.dp, frostedBorder, PillShape)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "$matchedCardCount match${if (matchedCardCount == 1) "" else "es"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = titleInk
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(frostedBg)
                        .border(1.dp, frostedBorder, PillShape)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = subtitleInk,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = revisedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = subtitleInk
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { masteryFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.26f),
                strokeCap = StrokeCap.Round
            )
        }

        if (item.totalCards > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 16.dp)
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(frostedBg)
                    .border(1.dp, frostedBorder, CircleShape)
                    .clickable(
                        interactionSource = playInteractionSource,
                        indication = ripple(bounded = true),
                        role = Role.Button,
                        onClick = onStudyClick
                    )
                    .testTag("deck_study_button_${item.deck.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Revise ${item.deck.name}",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyChaptersState(
    hasSearch: Boolean,
    onCreateChapter: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = if (hasSearch) "No matching decks or cards" else "Create your first deck",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = if (hasSearch) "Try another keyword across book titles, chapters, or card answers."
                else "Organize your school books, exam topics, or online courses into clean decks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearch) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onCreateChapter,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("empty_create_deck_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add deck", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun DeckEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialDescription: String,
    initialSubject: String = "",
    initialCategory: String = "",
    initialColorKey: String = "mint",
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, subject: String, category: String, colorKey: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var explicitCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var colorKey by remember(initialColorKey) { mutableStateOf(initialColorKey) }

    val autoCategory by remember(subject, name, description) {
        derivedStateOf { DeckCategories.inferCategory(subject, name, description) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Book or deck title") },
                    placeholder = { Text("e.g., Biology Textbook") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Chapter") },
                    placeholder = { Text("e.g., Chapter 4 — Cell Division") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_description_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject (optional)") },
                    placeholder = { Text("Type your subject...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_subject_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (explicitCategory.isBlank()) "Auto-detected: $autoCategory" else "Tap again for Auto",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeckCategories.DEFAULT_CATEGORIES.forEach { cat ->
                            val selected = explicitCategory.equals(cat, ignoreCase = true)
                            val isAutoMatch = explicitCategory.isBlank() && autoCategory.equals(cat, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isAutoMatch -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        selected -> MaterialTheme.colorScheme.primary
                                        isAutoMatch -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.RadioButton) {
                                        explicitCategory = if (selected) "" else cat
                                    }
                                    .testTag("deck_category_chip_$cat")
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected || isAutoMatch) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.onPrimary
                                        isAutoMatch -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Card color shade",
                    style = MaterialTheme.typography.labelLarge
                )
                ColorSwatchPicker(
                    selectedKey = colorKey,
                    onSelect = { colorKey = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedCategory = DeckCategories.resolveCategory(
                        explicitCategory = explicitCategory,
                        subject = subject,
                        deckName = name,
                        description = description
                    )
                    onConfirm(name.trim(), description.trim(), subject.trim(), resolvedCategory, colorKey)
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("deck_dialog_confirm_button")
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
