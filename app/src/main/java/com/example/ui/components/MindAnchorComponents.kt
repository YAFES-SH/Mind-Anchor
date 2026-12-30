package com.example.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.MainActivity
import com.example.data.ProfileImageHelper
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NavPillDarkBg
import com.example.ui.theme.NavPillLightBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

/**
 * Zero-permission photo-picker-only launcher for profile photos:
 * launches the Android Photo Picker (or Gallery MediaStore fallback) so users
 * browse photos directly without opening a file manager.
 */
@Composable
fun rememberSafeImagePicker(
    onBeforeLaunch: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onUnavailable: () -> Unit = {}
): () -> Unit {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val currentOnBeforeLaunch by rememberUpdatedState(onBeforeLaunch)
    val currentOnImagePicked by rememberUpdatedState(onImagePicked)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) currentOnImagePicked(uri)
    }

    val intentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: result.data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        if (uri != null) currentOnImagePicked(uri)
    }

    return remember(context, activity, photoPickerLauncher, intentFallbackLauncher) {
        {
            currentOnBeforeLaunch()

            var launched = false

            // 1. Android system Photo Picker (images only)
            val photoPickerReady = runCatching {
                ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)
            }.getOrDefault(false)

            if (photoPickerReady) {
                launched = runCatching {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }.isSuccess
            }

            // 2. Direct Gallery picker (ACTION_PICK on MediaStore Images)
            if (!launched) {
                val galleryIntent = Intent(Intent.ACTION_PICK).apply {
                    setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                }
                launched = runCatching {
                    intentFallbackLauncher.launch(galleryIntent)
                }.isSuccess
            }

            // 3. Try Photo Picker unconditionally if not yet tried (supports backport/OEM handlers)
            if (!launched && !photoPickerReady) {
                launched = runCatching {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }.isSuccess
            }

            // 4. Native Activity fallback using Photo Picker / Gallery intents only
            if (!launched && activity is MainActivity) {
                launched = activity.launchPhotoPickerLegacy { uri ->
                    if (uri != null) currentOnImagePicked(uri)
                }
            }

            if (!launched) {
                currentOnUnavailable()
            }
        }
    }
}

fun subjectIcon(subject: String): ImageVector {
    val s = subject.trim().lowercase()
    return when {
        s.contains("bio") -> Icons.Rounded.Biotech
        s.contains("sci") || s.contains("chem") -> Icons.Rounded.Science
        s.contains("phys") -> Icons.Rounded.WbSunny
        s.contains("math") || s.contains("calc") || s.contains("stat") -> Icons.Rounded.Calculate
        s.contains("hist") -> Icons.Rounded.HistoryEdu
        s.contains("lang") || s.contains("eng") || s.contains("bangla") || s.contains("arab") -> Icons.Rounded.Translate
        s.contains("comp") || s.contains("code") || s.contains("prog") || s.contains("it") -> Icons.Rounded.Code
        s.contains("med") || s.contains("anat") || s.contains("pharm") -> Icons.Rounded.MedicalServices
        s.contains("law") -> Icons.Rounded.Gavel
        s.contains("course") || s.contains("video") || s.contains("lect") -> Icons.Rounded.PlayCircle
        else -> Icons.Rounded.AutoStories
    }
}

/**
 * Default initials avatar uses MaterialTheme.colorScheme.primary so it follows
 * Android 12+ Material You system colors (falling back to #2563EB on older devices).
 */
@Composable
fun ProfileAvatar(
    name: String,
    avatarPath: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    var bitmap by remember(avatarPath) {
        mutableStateOf(
            if (avatarPath.isNotBlank()) ProfileImageHelper.getCachedBitmap(avatarPath) else null
        )
    }

    LaunchedEffect(avatarPath) {
        if (avatarPath.isBlank()) {
            bitmap = null
        } else if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { ProfileImageHelper.loadAvatarBitmap(avatarPath) }
        }
    }

    val initials = remember(name) {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "MA"
        }
    }

    val bgColor = MaterialTheme.colorScheme.primary
    val inkColor = MaterialTheme.colorScheme.onPrimary

    val clickableMod = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(CircleShape)
    }

    Box(
        modifier = clickableMod
            .background(bgColor)
            .border(
                width = 1.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        val imageBitmap = remember(bmp) {
            if (bmp != null && !bmp.isRecycled) bmp.asImageBitmap() else null
        }
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = inkColor
            )
        }
    }
}

/**
 * Frosted glass squircle icon badge designed for rich gradient deck & stat cards.
 */
@Composable
fun PearlescentSquircleBadge(
    colorTheme: CardColorTheme,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val isDark = LocalIsDarkTheme.current
    val rimColor = colorTheme.glassBorder(isDark)
    val shape = remember(size) { RoundedCornerShape(size * 0.30f) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = colorTheme.badgeBrush(isDark))
            .border(
                width = 1.dp,
                color = rimColor,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

@Composable
fun ColorSwatchPicker(
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CardColorTheme.entries.forEach { palette ->
            val selected = palette.key.equals(selectedKey, ignoreCase = true)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(brush = palette.cardBrush(isDark))
                    .border(
                        width = if (selected) 2.5.dp else 1.2.dp,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                    .clickable(role = Role.RadioButton) { onSelect(palette.key) }
                    .testTag("color_swatch_${palette.key}"),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = palette.displayName,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Immutable
data class FloatingNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val DockActiveChipBg = Color.White
private val DockActiveInk = Color(0xFF0B1220)
private val DockInactiveInk = Color(0xFFB8C2D6)
private val DockBorderDark = Color(0xFF2D364A)
private val DockBorderLight = Color(0xFF222938)
private val DockPillShape = RoundedCornerShape(999.dp)
private val DockSlideSpring = spring<Float>(
    dampingRatio = 0.86f,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Ultra-smooth split floating dock modeled for zero-reflow 60/120fps on Android 11–17:
 * - Left capsule uses static equal-width slots (ZERO animated weight relayouts!)
 *   with a single solid pill indicator gliding smoothly via GPU `graphicsLayer { translationX }`.
 * - Right detached circular orb holds Settings — never expands.
 */
@Composable
fun FloatingPillNavBar(
    tabs: List<FloatingNavTab>,
    selectedRoute: String?,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val pillBg = if (isDark) NavPillDarkBg else NavPillLightBg
    val borderCol = if (isDark) DockBorderDark else DockBorderLight
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    val mainTabs = remember(tabs) { if (tabs.size > 1) tabs.dropLast(1) else tabs }
    val trailingTab = remember(tabs) { if (tabs.size > 1) tabs.last() else null }

    val activeMainIndex = remember(mainTabs, selectedRoute) {
        mainTabs.indexOfFirst { it.route == selectedRoute }
    }
    val hasActiveMain = activeMainIndex >= 0
    val targetIndex = if (hasActiveMain) activeMainIndex.toFloat() else 0f
    // Keep State objects (no `by`) so animation ticks happen ONLY inside graphicsLayer without recomposing the dock!
    val animatedIndexState = animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = DockSlideSpring,
        label = "dock_slide_index"
    )
    val indicatorAlphaState = animateFloatAsState(
        targetValue = if (hasActiveMain) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "dock_indicator_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left capsule: Home, Revise, Stats — zero layout thrash & zero per-frame recomposition!
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp),
                shape = DockPillShape,
                color = pillBg,
                border = BorderStroke(1.2.dp, borderCol)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                ) {
                    val slotCount = mainTabs.size.coerceAtLeast(1)
                    val slotWidthDp = maxWidth / slotCount
                    val slotWidthPx = constraints.maxWidth.toFloat() / slotCount.toFloat()

                    // Single GPU-animated sliding white pill indicator (draw/layer phase only)
                    Box(
                        modifier = Modifier
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = animatedIndexState.value * slotWidthPx
                                alpha = indicatorAlphaState.value
                            }
                            .background(
                                color = DockActiveChipBg,
                                shape = DockPillShape
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = tab.route == selectedRoute
                            val onTabClick = remember(tab.route, onSelectTab) { { onSelectTab(tab.route) } }
                            DockTabSlot(
                                tab = tab,
                                selected = selected,
                                onClick = onTabClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // Right detached circular button: Settings (never expands!)
            if (trailingTab != null) {
                val onOrbClick = remember(trailingTab.route, onSelectTab) { { onSelectTab(trailingTab.route) } }
                DockSettingsOrb(
                    tab = trailingTab,
                    selected = trailingTab.route == selectedRoute,
                    primary = primary,
                    onPrimary = onPrimary,
                    pillBg = pillBg,
                    borderCol = borderCol,
                    onClick = onOrbClick
                )
            }
        }
    }
}

/**
 * Isolated leaf composable for each tab inside the left dock capsule.
 * Icon + label stay mounted permanently so switching tabs causes ZERO measure/layout
 * passes and ZERO font re-shaping; selection is driven strictly in the GPU layer phase.
 */
@Composable
private fun DockTabSlot(
    tab: FloatingNavTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val density = LocalDensity.current
    val gapDp = 4.dp
    val gapPx = with(density) { gapDp.toPx() }
    var textWidthPx by remember { mutableIntStateOf(0) }

    val progressState = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = DockSlideSpring,
        label = "dock_tab_progress"
    )
    val tintState = animateColorAsState(
        targetValue = if (selected) DockActiveInk else DockInactiveInk,
        animationSpec = tween(durationMillis = 140),
        label = "dock_tab_tint"
    )

    Box(
        modifier = modifier
            .clip(DockPillShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(tab.testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    val p = progressState.value.coerceIn(0f, 1f)
                    // Shift row right when unselected so the icon rests dead-center in the slot
                    translationX = (1f - p) * ((textWidthPx + gapPx) * 0.5f)
                }
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = tintState.value,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                        val p = progressState.value.coerceIn(0f, 1f)
                        val sc = 1.0f + 0.12f * (1f - p)
                        scaleX = sc
                        scaleY = sc
                    }
            )
            Spacer(modifier = Modifier.width(gapDp))
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                ),
                color = tintState.value,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .onSizeChanged { textWidthPx = it.width }
                    .graphicsLayer {
                        val p = progressState.value.coerceIn(0f, 1f)
                        alpha = p
                        val sc = 0.86f + 0.14f * p
                        scaleX = sc
                        scaleY = sc
                    }
            )
        }
    }
}

@Composable
private fun DockSettingsOrb(
    tab: FloatingNavTab,
    selected: Boolean,
    primary: Color,
    onPrimary: Color,
    pillBg: Color,
    borderCol: Color,
    onClick: () -> Unit
) {
    val bgState = animateColorAsState(
        targetValue = if (selected) primary else pillBg,
        animationSpec = tween(durationMillis = 140),
        label = "settings_orb_bg"
    )
    val tintState = animateColorAsState(
        targetValue = if (selected) onPrimary else DockInactiveInk,
        animationSpec = tween(durationMillis = 140),
        label = "settings_orb_tint"
    )
    val interaction = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .size(62.dp)
            .testTag(tab.testTag),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(
            1.2.dp,
            if (selected) primary else borderCol
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawCircle(color = bgState.value) }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = tintState.value,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}


