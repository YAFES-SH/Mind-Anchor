package com.example.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.MainActivity
import com.example.data.ProfileImageHelper
import com.example.ui.theme.CardColorTheme
import com.example.ui.theme.CardPaletteStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.Motion
import com.example.ui.theme.NavPillDarkBg
import com.example.ui.theme.NavPillLightBg
import com.example.ui.theme.colorToHex
import com.example.ui.theme.colorToHsv
import com.example.ui.theme.hsvToColor
import com.example.ui.theme.isCustomHexColor
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.pressScale
import com.example.ui.theme.resolveCardPalette
import com.example.ui.theme.toStyle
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
    PearlescentSquircleBadge(
        palette = colorTheme.toStyle(),
        icon = icon,
        modifier = modifier,
        size = size
    )
}

@Composable
fun PearlescentSquircleBadge(
    palette: CardPaletteStyle,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val isDark = LocalIsDarkTheme.current
    val rimColor = palette.glassBorder(isDark)
    val shape = remember(size) { RoundedCornerShape(size * 0.30f) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = palette.badgeBrush(isDark))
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

private val RainbowSweepBrush = Brush.sweepGradient(
    colors = listOf(
        Color(0xFFFF3B30),
        Color(0xFFFF9500),
        Color(0xFFFFCC00),
        Color(0xFF34C759),
        Color(0xFF00C7BE),
        Color(0xFF007AFF),
        Color(0xFF5856D6),
        Color(0xFFFF2D55),
        Color(0xFFFF3B30)
    )
)

@Composable
fun ColorSwatchPicker(
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var showCustomDialog by remember { mutableStateOf(false) }
    val customSelected = isCustomHexColor(selectedKey)
    val customStyle = if (customSelected) resolveCardPalette(selectedKey) else null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Custom color picker circle (rainbow ring)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(RainbowSweepBrush)
                .border(
                    width = if (customSelected) 2.5.dp else 1.2.dp,
                    color = if (customSelected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.55f),
                    shape = CircleShape
                )
                .clickable(role = Role.Button) { showCustomDialog = true }
                .testTag("color_swatch_custom"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .then(
                        if (customStyle != null) {
                            Modifier.background(brush = customStyle.cardBrush(isDark))
                        } else {
                            Modifier.background(color = MaterialTheme.colorScheme.surface)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (customSelected) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = "Pick custom color",
                    tint = if (customSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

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

    if (showCustomDialog) {
        val initialColor = remember(selectedKey) {
            parseHexColor(selectedKey) ?: resolveCardPalette(selectedKey).lightGradMid
        }
        CustomColorPickerDialog(
            initialColor = initialColor,
            onDismiss = { showCustomDialog = false },
            onConfirm = { hex ->
                onSelect(hex)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val initialHsv = remember(initialColor) { colorToHsv(initialColor) }
    var hue by remember { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember { mutableFloatStateOf(initialHsv.second.coerceIn(0.35f, 0.92f)) }
    var value by remember { mutableFloatStateOf(initialHsv.third.coerceIn(0.42f, 0.88f)) }

    val pickedColor = hsvToColor(hue, saturation, value)
    val hexCode = colorToHex(pickedColor)
    val previewStyle = resolveCardPalette(hexCode)

    val hueGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(
                hsvToColor(0f, 0.9f, 0.95f),
                hsvToColor(60f, 0.9f, 0.95f),
                hsvToColor(120f, 0.9f, 0.95f),
                hsvToColor(180f, 0.9f, 0.95f),
                hsvToColor(240f, 0.9f, 0.95f),
                hsvToColor(300f, 0.9f, 0.95f),
                hsvToColor(360f, 0.9f, 0.95f)
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick custom color", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(brush = previewStyle.cardBrush(isDark))
                        .border(1.dp, previewStyle.cardBorder(isDark), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Preview deck",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = previewStyle.onCardTitle(isDark)
                            )
                            Text(
                                text = hexCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = previewStyle.onCardSubtitle(isDark)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(pickedColor)
                                .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Hue", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(hueGradient)
                    )
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = hsvToColor(hue, 0.9f, 0.9f),
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier.testTag("custom_color_hue_slider")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Richness", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = saturation,
                        onValueChange = { saturation = it },
                        valueRange = 0.25f..1f,
                        modifier = Modifier.testTag("custom_color_saturation_slider")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Brightness", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0.35f..0.95f,
                        modifier = Modifier.testTag("custom_color_value_slider")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hexCode) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("custom_color_confirm_button")
            ) {
                Text("Use color", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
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

/**
 * Split floating dock with a single flying/morphing indicator drawn behind the row:
 * - Travels continuously Home -> Revise -> Stats -> Settings using [Motion.indicator].
 * - Morphs from a white pill inside the left capsule into a primary-colored circle on the orb.
 * - Mirrors horizontally for RTL locales and fires CONTEXT_CLICK haptics on tab switches.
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
    val view = LocalView.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val mainTabs = remember(tabs) { if (tabs.size > 1) tabs.dropLast(1) else tabs }
    val trailingTab = remember(tabs) { if (tabs.size > 1) tabs.last() else null }

    val selectedIndex = remember(tabs, selectedRoute) {
        tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    }
    val position = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = Motion.indicator,
        label = "dock_position"
    )
    val dockInteraction = remember { MutableInteractionSource() }

    val triggerSelect: (String) -> Unit = remember(onSelectTab, view) {
        { route ->
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            onSelectTab(route)
        }
    }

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
                .widthIn(max = 420.dp)
                .pressScale(dockInteraction, pressed = 0.99f)
                .drawBehind {
                    val orb = 62.dp.toPx()
                    val gap = 10.dp.toPx()
                    val inset = 6.dp.toPx()
                    val capsule = size.width - orb - gap
                    val slot = (capsule - 2f * inset) / mainTabs.size.coerceAtLeast(1)

                    fun mirrorX(left: Float, w: Float): Float =
                        if (isRtl) size.width - left - w else left

                    // Capsule background
                    drawRoundRect(
                        color = pillBg,
                        topLeft = Offset(mirrorX(0f, capsule), 0f),
                        size = Size(capsule, orb),
                        cornerRadius = CornerRadius(orb / 2f)
                    )
                    // Detached Settings orb background
                    val orbLeft = mirrorX(capsule + gap, orb)
                    drawCircle(
                        color = pillBg,
                        radius = orb / 2f,
                        center = Offset(orbLeft + orb / 2f, orb / 2f)
                    )

                    fun rect(i: Int): Rect {
                        return if (i < mainTabs.size) {
                            val left = inset + i * slot
                            Rect(Offset(mirrorX(left, slot), inset), Size(slot, orb - 2f * inset))
                        } else {
                            Rect(Offset(orbLeft, 0f), Size(orb, orb))
                        }
                    }

                    val maxIndex = (tabs.size - 1).coerceAtLeast(0)
                    val p = position.value.coerceIn(0f, maxIndex.toFloat())
                    val i = p.toInt().coerceAtMost((maxIndex - 1).coerceAtLeast(0))
                    val r = if (maxIndex == 0) rect(0) else lerp(rect(i), rect(i + 1), p - i)
                    val morphToOrb = if (mainTabs.isNotEmpty()) {
                        (p - (mainTabs.size - 1).toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val indicatorColor = lerp(DockActiveChipBg, primary, morphToOrb)

                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = r.topLeft,
                        size = r.size,
                        cornerRadius = CornerRadius(r.height / 2f)
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left capsule borders & interactive tab slots (background drawn on parent Row)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp),
                shape = DockPillShape,
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, borderCol)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mainTabs.forEach { tab ->
                        val selected = tab.route == selectedRoute
                        val onTabClick = remember(tab.route, triggerSelect) { { triggerSelect(tab.route) } }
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

            // Right detached circular button: Settings
            if (trailingTab != null) {
                val onOrbClick = remember(trailingTab.route, triggerSelect) { { triggerSelect(trailingTab.route) } }
                DockSettingsOrb(
                    tab = trailingTab,
                    selected = trailingTab.route == selectedRoute,
                    primary = primary,
                    onPrimary = onPrimary,
                    borderCol = borderCol,
                    onClick = onOrbClick
                )
            }
        }
    }
}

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
        animationSpec = Motion.indicator,
        label = "dock_tab_progress"
    )
    val tintState = animateColorAsState(
        targetValue = if (selected) DockActiveInk else DockInactiveInk,
        animationSpec = tween(durationMillis = 140),
        label = "dock_tab_tint"
    )

    Box(
        modifier = modifier
            .pressScale(interaction, pressed = 0.94f)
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
    borderCol: Color,
    onClick: () -> Unit
) {
    val tintState = animateColorAsState(
        targetValue = if (selected) onPrimary else DockInactiveInk,
        animationSpec = tween(durationMillis = 140),
        label = "settings_orb_tint"
    )
    val gearTurn = animateFloatAsState(
        targetValue = if (selected) 90f else 0f,
        animationSpec = Motion.indicator,
        label = "settings_orb_turn"
    )
    val interaction = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .size(62.dp)
            .pressScale(interaction, pressed = 0.94f)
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
                modifier = Modifier
                    .size(23.dp)
                    .graphicsLayer { rotationZ = gearTurn.value }
            )
        }
    }
}
