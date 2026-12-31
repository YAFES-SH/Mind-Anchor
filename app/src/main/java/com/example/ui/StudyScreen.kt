package com.example.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CardEntity
import com.example.data.ReviewGrade
import com.example.data.Sm2
import com.example.ui.components.ReminderScheduleModal
import com.example.ui.theme.CardPaletteStyle
import com.example.ui.theme.LocalGradeColors
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.Motion
import com.example.ui.theme.pressScale
import com.example.ui.theme.resolveCardPalette
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyScreen(
    viewModel: StudyViewModel,
    onExit: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    var showReminderModal by remember { mutableStateOf(false) }

    // Auto-dismiss compact top banner quickly so it never stays in the way
    LaunchedEffect(state.requeuedToastNonce, state.showRequeuedBanner) {
        if (state.showRequeuedBanner) {
            delay(1800)
            viewModel.dismissRequeuedBanner()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = state.deckName.ifBlank { "Revise" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.cramMode) "Full chapter cram" else "Smart spaced review",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("study_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (!state.isLoading && state.initialTotal > 0 && !state.sessionFinished) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(end = 14.dp)
                        ) {
                            Text(
                                text = "${state.queue.size} left",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.initialTotal == 0 -> {
                    EmptyDueState(
                        cramMode = state.cramMode,
                        onCramAll = viewModel::restartCram,
                        onBack = onExit
                    )
                }

                state.sessionFinished -> {
                    StudySummaryView(
                        state = state,
                        onBack = onExit,
                        onSetReminder = { showReminderModal = true },
                        onCramAgain = viewModel::restartCram
                    )
                }

                else -> {
                    val card = state.currentCard ?: return@Box
                    val palette = remember(state.currentCardColorKey) {
                        resolveCardPalette(state.currentCardColorKey)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent(isDark),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )

                            // Compact top dismissible notice — never blocks bottom buttons!
                            AnimatedVisibility(
                                visible = state.showRequeuedBanner,
                                enter = fadeIn(tween(120)) + expandVertically(tween(140)),
                                exit = fadeOut(tween(100)) + shrinkVertically(tween(120))
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(Unit) {
                                            detectVerticalDragGestures { _, dragAmount ->
                                                if (dragAmount < -12f) {
                                                    viewModel.dismissRequeuedBanner()
                                                }
                                            }
                                        }
                                        .clickable(role = Role.Button) { viewModel.dismissRequeuedBanner() }
                                        .testTag("requeued_top_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Coming back shortly in this session",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable(role = Role.Button) { viewModel.dismissRequeuedBanner() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = card,
                                contentKey = { "${it.id}-${it.dueDate}" },
                                transitionSpec = {
                                    (slideInHorizontally(Motion.slide) { it / 3 } + fadeIn(tween(180))) togetherWith
                                        (slideOutHorizontally(Motion.slide) { -it / 3 } + fadeOut(tween(120)))
                                },
                                label = "next_card"
                            ) { shown ->
                                val shownKey = shown.colorKey.ifBlank { state.deckColors[shown.deckId] ?: state.deckColorKey }
                                val shownPalette = remember(shownKey) { resolveCardPalette(shownKey) }
                                val isCurrent = shown.id == card.id && shown.dueDate == card.dueDate
                                PearlescentFlashcard(
                                    card = shown,
                                    palette = shownPalette,
                                    isDark = isDark,
                                    revealed = isCurrent && state.isAnswerRevealed,
                                    onTapToReveal = viewModel::revealAnswer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!state.isAnswerRevealed) {
                            Button(
                                onClick = viewModel::revealAnswer,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(bottom = 8.dp)
                                    .testTag("show_answer_button")
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Flip to reveal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            GradeButtonsBar(
                                card = card,
                                onGrade = viewModel::gradeCurrent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReminderModal) {
        val subtitle = when {
            state.singleCardMode -> "Schedule a follow-up alert for this card."
            state.sessionCardIds.size == 1 -> "Schedule a follow-up alert for this card."
            else -> "Apply a reminder across ${state.sessionCardIds.size} card${if (state.sessionCardIds.size == 1) "" else "s"} from this session."
        }
        ReminderScheduleModal(
            title = "Set new reminder",
            subtitle = subtitle,
            onDismiss = { showReminderModal = false },
            onConfirm = { hour, minute, dateMillis, repeatDaily ->
                viewModel.setSessionReminder(context, hour, minute, dateMillis, repeatDaily)
                showReminderModal = false
            }
        )
    }
}

@Composable
private fun PearlescentFlashcard(
    card: CardEntity,
    palette: CardPaletteStyle,
    isDark: Boolean,
    revealed: Boolean,
    onTapToReveal: () -> Unit
) {
    val accent = palette.onCardAccent(isDark)
    val titleInk = palette.onCardTitle(isDark)
    val subtitleInk = palette.onCardSubtitle(isDark)
    val cardShape = remember { RoundedCornerShape(28.dp) }

    var showBack by remember(card.id, card.dueDate) { mutableStateOf(revealed) }
    val rotation = remember(card.id, card.dueDate) { Animatable(0f) }

    LaunchedEffect(revealed) {
        if (revealed && !showBack) {
            rotation.animateTo(90f, tween(140, easing = FastOutLinearInEasing))
            showBack = true
            rotation.snapTo(-90f)
            rotation.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 380f))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 300.dp)
            .graphicsLayer {
                rotationY = rotation.value
                cameraDistance = 12f * density
            }
            .clip(cardShape)
            .background(brush = palette.cardBrush(isDark))
            .border(1.dp, palette.cardBorder(isDark), cardShape)
            .clickable(
                enabled = !revealed,
                role = Role.Button,
                onClick = onTapToReveal
            )
            .testTag("study_flashcard_surface")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.frostedPillBg(isDark))
                            .border(1.dp, palette.frostedPillBorder(isDark), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (showBack) "ANSWER" else "QUESTION",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (showBack) titleInk else accent
                        )
                    }
                    if (card.chapter.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, palette.frostedPillBorder(isDark), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = card.chapter.trim(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = subtitleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = if (card.repetitions > 0) "Rep ${card.repetitions} · ${Sm2.formatInterval(card.intervalDays)}" else "New",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleInk
                )
            }

            if (!showBack) {
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.headlineMedium,
                    color = titleInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_card_front")
                )
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = "Recall the answer first, then tap to flip.",
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.titleMedium,
                    color = subtitleInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_card_front")
                )
                HorizontalDivider(color = palette.frostedPillBorder(isDark))
                Text(
                    text = card.back,
                    style = MaterialTheme.typography.headlineSmall,
                    color = titleInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_card_back")
                )
            }
        }
    }
}

@Composable
private fun GradeButtonsBar(
    card: CardEntity,
    onGrade: (ReviewGrade) -> Unit
) {
    val gradeColors = LocalGradeColors.current
    val view = LocalView.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "How well did you remember?",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradeButton(
                label = "Forgot",
                interval = Sm2.previewIntervalLabel(card, ReviewGrade.AGAIN),
                accent = gradeColors.again,
                container = gradeColors.againContainer,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.REJECT)
                    onGrade(ReviewGrade.AGAIN)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grade_again_button")
            )
            GradeButton(
                label = "Hard",
                interval = Sm2.previewIntervalLabel(card, ReviewGrade.HARD),
                accent = gradeColors.hard,
                container = gradeColors.hardContainer,
                onClick = { onGrade(ReviewGrade.HARD) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grade_hard_button")
            )
            GradeButton(
                label = "Got it",
                interval = Sm2.previewIntervalLabel(card, ReviewGrade.GOOD),
                accent = gradeColors.good,
                container = gradeColors.goodContainer,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    onGrade(ReviewGrade.GOOD)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grade_good_button")
            )
            GradeButton(
                label = "Easy",
                interval = Sm2.previewIntervalLabel(card, ReviewGrade.EASY),
                accent = gradeColors.easy,
                container = gradeColors.easyContainer,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    onGrade(ReviewGrade.EASY)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grade_easy_button")
            )
        }
    }
}

@Composable
private fun GradeButton(
    label: String,
    interval: String,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .pressScale(interaction, pressed = 0.94f)
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = interval,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun EmptyDueState(
    cramMode: Boolean,
    onCramAll: () -> Unit,
    onBack: () -> Unit
) {
    val gradeColors = LocalGradeColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(gradeColors.goodContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = gradeColors.good,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (cramMode) "No cards yet" else "All caught up",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (cramMode) "Add flashcards to this chapter before starting a cram session."
            else "You're right on schedule. Check back later or cram all cards ahead of exams.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        if (!cramMode) {
            Button(
                onClick = onCramAll,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("empty_due_cram_button")
            ) {
                Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cram all cards")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        OutlinedButton(onClick = onBack, shape = RoundedCornerShape(999.dp)) {
            Text("Go back")
        }
    }
}

@Composable
private fun StudySummaryView(
    state: StudyUiState,
    onBack: () -> Unit,
    onSetReminder: () -> Unit,
    onCramAgain: () -> Unit
) {
    val gradeColors = LocalGradeColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(gradeColors.goodContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = gradeColors.good,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Session anchored",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${state.totalGrades} rating${if (state.totalGrades == 1) "" else "s"} across ${state.initialTotal} card${if (state.initialTotal == 1) "" else "s"}.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SummaryGradePill("Forgot", state.againCount, gradeColors.again)
                SummaryGradePill("Hard", state.hardCount, gradeColors.hard)
                SummaryGradePill("Got it", state.goodCount, gradeColors.good)
                SummaryGradePill("Easy", state.easyCount, gradeColors.easy)
            }
        }

        val reminderSummary = state.sessionReminderSummary
        if (reminderSummary != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Reminder set: $reminderSummary",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onBack,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("summary_done_button")
        ) {
            Text("Done")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSetReminder,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("summary_set_reminder_button")
        ) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (reminderSummary != null) "Change reminder" else "Set new reminder")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onCramAgain,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Revise all again")
        }
    }
}

@Composable
private fun SummaryGradePill(label: String, count: Int, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
