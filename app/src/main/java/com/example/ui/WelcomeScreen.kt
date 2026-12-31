package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProfileImageHelper
import com.example.data.StudyRoles
import com.example.ui.components.PearlescentSquircleBadge
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.rememberSafeImagePicker
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private val WelcomeLogoSmallShape = RoundedCornerShape(9.dp)
private val WelcomeHeroBadgeShape = RoundedCornerShape(30.dp)
private val WelcomePillShape = RoundedCornerShape(999.dp)
private val WelcomeStepCardShape = RoundedCornerShape(22.dp)
private val WelcomeButtonShape = RoundedCornerShape(18.dp)
private val WelcomeFieldShape = RoundedCornerShape(16.dp)
private val WelcomePagerSpring = spring<Float>(
    dampingRatio = 0.88f,
    stiffness = Spring.StiffnessMediumLow
)

@Composable
fun WelcomeScreen(
    onBeforeExternalActivity: () -> Unit,
    onFinishOnboarding: (name: String, role: String, avatarPath: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val isDark = LocalIsDarkTheme.current

    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(StudyRoles.first()) }
    var avatarPath by remember { mutableStateOf<String?>(null) }
    var photoHint by remember { mutableStateOf<String?>(null) }

    val launchPhotoPicker = rememberSafeImagePicker(
        onBeforeLaunch = onBeforeExternalActivity,
        onImagePicked = { uri ->
            scope.launch {
                val saved = ProfileImageHelper.saveAvatarFromUri(context, uri)
                if (saved != null) {
                    avatarPath = saved
                    photoHint = null
                } else {
                    photoHint = "Could not load that image. Try another photo."
                }
            }
        },
        onUnavailable = {
            photoHint = "No photo picker available on this device."
        }
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with logo & skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mind_anchor_mark),
                        contentDescription = "Mind Anchor logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(WelcomeLogoSmallShape)
                    )
                    Text(
                        text = "Mind Anchor",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (pagerState.currentPage < 2) {
                    TextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                        modifier = Modifier.testTag("welcome_skip_button")
                    ) {
                        Text("Skip")
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Full-width edge-to-edge HorizontalPager — GPU depth transition, zero outer clipping!
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapAnimationSpec = WelcomePagerSpring
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            val clamped = abs(pageOffset).coerceIn(0f, 1f)
                            alpha = 1f - (clamped * 0.28f)
                            val scale = 1f - (clamped * 0.04f)
                            scaleX = scale
                            scaleY = scale
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                    ) {
                        when (page) {
                            0 -> WelcomeHeroPage(isDark = isDark)
                            1 -> WelcomeHowItWorksPage(isDark = isDark)
                            else -> WelcomeProfileSetupPage(
                                name = name,
                                nameError = nameError,
                                onNameChange = {
                                    name = it
                                    if (nameError && it.isNotBlank()) nameError = false
                                },
                                selectedRole = selectedRole,
                                onSelectRole = { selectedRole = it },
                                avatarPath = avatarPath,
                                photoHint = photoHint,
                                onPickPhoto = launchPhotoPicker
                            )
                        }
                    }
                }
            }

            // Bottom indicator dots + primary button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        val active = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                            label = "welcome_dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(WelcomePillShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else if (name.trim().isEmpty()) {
                            nameError = true
                        } else {
                            onFinishOnboarding(
                                name.trim(),
                                selectedRole,
                                avatarPath
                            )
                        }
                    },
                    shape = WelcomeButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("welcome_continue_button")
                ) {
                    Text(
                        text = when (pagerState.currentPage) {
                            0 -> "Continue"
                            1 -> "Set up my profile"
                            else -> "Start learning"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeroPage(isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(WelcomeHeroBadgeShape)
                .border(1.2.dp, Color.White.copy(alpha = if (isDark) 0.22f else 0.72f), WelcomeHeroBadgeShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.mind_anchor_mark),
                contentDescription = "Mind Anchor app emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "Anchor every\nchapter you study.",
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Built for school, college, university, and online course learners worldwide. Revise the right chapters right before you forget them.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(26.dp))

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HighlightPill("Smart revision", CardColorTheme.COBALT, isDark)
            HighlightPill("Any subject", CardColorTheme.MINT, isDark)
            HighlightPill("Card alerts", CardColorTheme.PEACH, isDark)
        }
    }
}

@Composable
private fun HighlightPill(label: String, theme: CardColorTheme, isDark: Boolean) {
    Box(
        modifier = Modifier
            .clip(WelcomePillShape)
            .background(brush = theme.cardBrush(isDark))
            .border(1.dp, theme.cardBorder(isDark), WelcomePillShape)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = theme.onCardTitle(isDark),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun WelcomeHowItWorksPage(isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Simple 3-step rhythm",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "A calm, clear way to remember books, chapters, formulas, and lectures.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepPreviewCard(
                step = "1",
                title = "Create a chapter deck",
                body = "Group notes by subject, book chapter, or video course with its own solid pastel color.",
                icon = Icons.Rounded.Book,
                theme = CardColorTheme.COBALT,
                isDark = isDark
            )
            StepPreviewCard(
                step = "2",
                title = "Add Q&A flashcards",
                body = "Write short Q&A cards one by one inside each deck with custom colors.",
                icon = Icons.Rounded.Style,
                theme = CardColorTheme.MINT,
                isDark = isDark
            )
            StepPreviewCard(
                step = "3",
                title = "Set card reminders",
                body = "Give any card its own daily reminder so important chapters stay fresh.",
                icon = Icons.Rounded.NotificationsActive,
                theme = CardColorTheme.PEACH,
                isDark = isDark
            )
        }
    }
}

@Composable
private fun StepPreviewCard(
    step: String,
    title: String,
    body: String,
    icon: ImageVector,
    theme: CardColorTheme,
    isDark: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WelcomeStepCardShape)
            .background(brush = theme.cardBrush(isDark))
            .border(1.dp, theme.cardBorder(isDark), WelcomeStepCardShape)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PearlescentSquircleBadge(colorTheme = theme, icon = icon, size = 48.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "STEP $step · $title",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = theme.onCardTitle(isDark)
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.onCardSubtitle(isDark)
                )
            }
        }
    }
}

@Composable
private fun WelcomeProfileSetupPage(
    name: String,
    nameError: Boolean,
    onNameChange: (String) -> Unit,
    selectedRole: String,
    onSelectRole: (String) -> Unit,
    avatarPath: String?,
    photoHint: String?,
    onPickPhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Create your profile",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Personalize your space with your name and optional photo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(26.dp))

        Box(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onPickPhoto)
                .testTag("welcome_avatar_picker"),
            contentAlignment = Alignment.BottomEnd
        ) {
            ProfileAvatar(
                name = name.ifBlank { "Student" },
                avatarPath = avatarPath.orEmpty(),
                size = 104.dp
            )
            Box(
                modifier = Modifier
                    .offset(x = 3.dp, y = 3.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddAPhoto,
                    contentDescription = "Choose profile photo",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = photoHint ?: if (avatarPath == null) "Tap to add photo (optional)" else "Tap to change photo",
            style = MaterialTheme.typography.labelMedium,
            color = if (photoHint != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Your name") },
            placeholder = { Text("e.g., Rafi, Lucas, Kenji") },
            isError = nameError,
            supportingText = if (nameError) {
                {
                    Text(
                        "Username is required to continue.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else null,
            singleLine = true,
            shape = WelcomeFieldShape,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("welcome_name_input")
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "What are you studying?",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudyRoles.forEach { role ->
                val selected = role == selectedRole
                Surface(
                    shape = WelcomePillShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.2.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.RadioButton) { onSelectRole(role) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = role,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
