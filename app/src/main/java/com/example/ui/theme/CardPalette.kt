package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Rich flat diagonal-gradient palettes for BOTH Light and Dark themes:
 * - Deep rich base (bottom-left) flowing smoothly into a glowing luminous accent (top-right),
 *   just like modern PDF Tools / Apple glass hero cards.
 * - Ensures crisp, unmistakable contrast on BOTH white/light canvas AND obsidian dark canvas
 *   (no washed-out pale cards fading into the white background!).
 * - All [Brush] instances are pre-cached for zero allocation during scroll.
 */
@Immutable
enum class CardColorTheme(
    val key: String,
    val displayName: String,
    val accentLight: Color,
    val accentDark: Color,
    val lightGradStart: Color, // bottom-left (deep saturated jewel tone)
    val lightGradMid: Color,
    val lightGradEnd: Color,   // top-right (luminous vibrant glow)
    val darkGradStart: Color,  // bottom-left (deep obsidian tint)
    val darkGradMid: Color,
    val darkGradEnd: Color,    // top-right (glowing jewel accent)
    val onCardAccentLight: Color,
    val onCardAccentDark: Color
) {
    MINT(
        key = "mint",
        displayName = "Mint",
        accentLight = Color(0xFF0F766E),
        accentDark = Color(0xFF5EEAD4),
        lightGradStart = Color(0xFF0A3D3B),
        lightGradMid = Color(0xFF0F6B64),
        lightGradEnd = Color(0xFF1EA89A),
        darkGradStart = Color(0xFF072423),
        darkGradMid = Color(0xFF0D4643),
        darkGradEnd = Color(0xFF177A72),
        onCardAccentLight = Color(0xFFCCFBF1),
        onCardAccentDark = Color(0xFF5EEAD4)
    ),
    COBALT(
        key = "cobalt",
        displayName = "Ocean",
        accentLight = Color(0xFF1D4ED8),
        accentDark = Color(0xFF93C5FD),
        lightGradStart = Color(0xFF152C66),
        lightGradMid = Color(0xFF1E49B8),
        lightGradEnd = Color(0xFF3B82F6),
        darkGradStart = Color(0xFF0D1B38),
        darkGradMid = Color(0xFF18366E),
        darkGradEnd = Color(0xFF2B60B8),
        onCardAccentLight = Color(0xFFDBEAFE),
        onCardAccentDark = Color(0xFF93C5FD)
    ),
    LAVENDER(
        key = "lavender",
        displayName = "Iris",
        accentLight = Color(0xFF6D28D9),
        accentDark = Color(0xFFC4B5FD),
        lightGradStart = Color(0xFF321766),
        lightGradMid = Color(0xFF5B26B8),
        lightGradEnd = Color(0xFF8B5CF6),
        darkGradStart = Color(0xFF1D1236),
        darkGradMid = Color(0xFF3A236B),
        darkGradEnd = Color(0xFF6440B5),
        onCardAccentLight = Color(0xFFEDE9FE),
        onCardAccentDark = Color(0xFFC4B5FD)
    ),
    PEACH(
        key = "peach",
        displayName = "Coral",
        accentLight = Color(0xFFC2410C),
        accentDark = Color(0xFFFDBA74),
        lightGradStart = Color(0xFF571C10),
        lightGradMid = Color(0xFF9E3619),
        lightGradEnd = Color(0xFFDF6432),
        darkGradStart = Color(0xFF33150E),
        darkGradMid = Color(0xFF612B1A),
        darkGradEnd = Color(0xFF9E492B),
        onCardAccentLight = Color(0xFFFFEDD5),
        onCardAccentDark = Color(0xFFFDBA74)
    ),
    SKY(
        key = "sky",
        displayName = "Glacier",
        accentLight = Color(0xFF0369A1),
        accentDark = Color(0xFF7DD3FC),
        lightGradStart = Color(0xFF0A334F),
        lightGradMid = Color(0xFF0C5F8F),
        lightGradEnd = Color(0xFF1A96D4),
        darkGradStart = Color(0xFF082030),
        darkGradMid = Color(0xFF10405F),
        darkGradEnd = Color(0xFF1E70A3),
        onCardAccentLight = Color(0xFFE0F2FE),
        onCardAccentDark = Color(0xFF7DD3FC)
    ),
    ROSE(
        key = "rose",
        displayName = "Blush",
        accentLight = Color(0xFFBE123C),
        accentDark = Color(0xFFFDA4AF),
        lightGradStart = Color(0xFF541028),
        lightGradMid = Color(0xFF9C1B47),
        lightGradEnd = Color(0xFFD63B6C),
        darkGradStart = Color(0xFF300F1E),
        darkGradMid = Color(0xFF5C1E3A),
        darkGradEnd = Color(0xFF96345E),
        onCardAccentLight = Color(0xFFFFE4E6),
        onCardAccentDark = Color(0xFFFDA4AF)
    ),
    AMBER(
        key = "amber",
        displayName = "Amber",
        accentLight = Color(0xFFB45309),
        accentDark = Color(0xFFFCD34D),
        lightGradStart = Color(0xFF542B08),
        lightGradMid = Color(0xFF99510D),
        lightGradEnd = Color(0xFFD9861A),
        darkGradStart = Color(0xFF2E1E08),
        darkGradMid = Color(0xFF593B10),
        darkGradEnd = Color(0xFF91621A),
        onCardAccentLight = Color(0xFFFEF3C7),
        onCardAccentDark = Color(0xFFFCD34D)
    ),
    SLATE(
        key = "slate",
        displayName = "Frost",
        accentLight = Color(0xFF334155),
        accentDark = Color(0xFFCBD5E1),
        lightGradStart = Color(0xFF161F30),
        lightGradMid = Color(0xFF2E3F5C),
        lightGradEnd = Color(0xFF4D648A),
        darkGradStart = Color(0xFF131926),
        darkGradMid = Color(0xFF26334A),
        darkGradEnd = Color(0xFF405375),
        onCardAccentLight = Color(0xFFE2E8F0),
        onCardAccentDark = Color(0xFFCBD5E1)
    );

    // Pre-cached diagonal gradients (deep bottom-left -> glowing top-right)
    private val cardBrushLight = Brush.linearGradient(
        colors = listOf(lightGradStart, lightGradMid, lightGradEnd),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )
    private val cardBrushDark = Brush.linearGradient(
        colors = listOf(darkGradStart, darkGradMid, darkGradEnd),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )

    private val glassCardBrushLight = cardBrushLight
    private val glassCardBrushDark = cardBrushDark

    private val badgeBrushLight = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.36f)),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )
    private val badgeBrushDark = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.28f)),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )

    fun accent(dark: Boolean): Color = if (dark) accentDark else accentLight

    /** High-contrast eyebrow/icon accent rendered ON TOP of the rich gradient card face. */
    fun onCardAccent(dark: Boolean): Color = if (dark) onCardAccentDark else onCardAccentLight

    /** Crisp white title ink for high legibility on both light & dark jewel gradient cards. */
    fun onCardTitle(dark: Boolean): Color = if (dark) Color(0xFFF8FAFC) else Color.White

    /** Soft luminous subtitle ink for both light & dark jewel gradient cards. */
    fun onCardSubtitle(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.80f else 0.86f)

    fun border(dark: Boolean): Color = if (dark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.30f)

    fun solidFill(dark: Boolean): Color = if (dark) darkGradMid else lightGradMid

    /** Flat smooth diagonal gradient for chapter/deck cards (deep bottom-left -> glowing top-right). */
    fun cardBrush(dark: Boolean): Brush = if (dark) cardBrushDark else cardBrushLight

    /** Luminous gradient fill for hero stat cards. */
    fun glassCardBrush(dark: Boolean): Brush = if (dark) glassCardBrushDark else glassCardBrushLight

    /** Crisp hairline rim for frosted squircle badges. */
    fun glassBorder(dark: Boolean): Color =
        Color.White.copy(alpha = if (dark) 0.26f else 0.38f)

    /** Subtle frosted card border for deck/chapter cards. */
    fun cardBorder(dark: Boolean): Color =
        Color.White.copy(alpha = if (dark) 0.14f else 0.24f)

    /** Translucent frosted fill for chips/pills inside gradient deck cards ("0 Cards", "due", timestamp). */
    fun frostedPillBg(dark: Boolean): Color =
        Color.White.copy(alpha = if (dark) 0.16f else 0.22f)

    /** Hairline specular border for frosted pills inside deck cards. */
    fun frostedPillBorder(dark: Boolean): Color =
        Color.White.copy(alpha = if (dark) 0.26f else 0.38f)

    /** Frosted glass fill for squircle icon badges. */
    fun badgeBrush(dark: Boolean): Brush = if (dark) badgeBrushDark else badgeBrushLight

    companion object {
        fun fromKey(key: String?): CardColorTheme {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MINT
        }
    }
}

/**
 * Unified immutable style for both preset [CardColorTheme] values and user-picked
 * custom `#RRGGBB` hex colors.
 */
@Immutable
data class CardPaletteStyle(
    val key: String,
    val displayName: String,
    val accentLight: Color,
    val accentDark: Color,
    val lightGradStart: Color,
    val lightGradMid: Color,
    val lightGradEnd: Color,
    val darkGradStart: Color,
    val darkGradMid: Color,
    val darkGradEnd: Color,
    val onCardAccentLight: Color,
    val onCardAccentDark: Color,
    val isCustom: Boolean = false
) {
    private val cardBrushLight = Brush.linearGradient(
        colors = listOf(lightGradStart, lightGradMid, lightGradEnd),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )
    private val cardBrushDark = Brush.linearGradient(
        colors = listOf(darkGradStart, darkGradMid, darkGradEnd),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )
    private val badgeBrushLight = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.36f)),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )
    private val badgeBrushDark = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.28f)),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f)
    )

    fun accent(dark: Boolean): Color = if (dark) accentDark else accentLight
    fun onCardAccent(dark: Boolean): Color = if (dark) onCardAccentDark else onCardAccentLight
    fun onCardTitle(dark: Boolean): Color = if (dark) Color(0xFFF8FAFC) else Color.White
    fun onCardSubtitle(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.80f else 0.86f)
    fun border(dark: Boolean): Color = if (dark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.30f)
    fun solidFill(dark: Boolean): Color = if (dark) darkGradMid else lightGradMid
    fun cardBrush(dark: Boolean): Brush = if (dark) cardBrushDark else cardBrushLight
    fun glassCardBrush(dark: Boolean): Brush = if (dark) cardBrushDark else cardBrushLight
    fun glassBorder(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.26f else 0.38f)
    fun cardBorder(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.14f else 0.24f)
    fun frostedPillBg(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.16f else 0.22f)
    fun frostedPillBorder(dark: Boolean): Color = Color.White.copy(alpha = if (dark) 0.26f else 0.38f)
    fun badgeBrush(dark: Boolean): Brush = if (dark) badgeBrushDark else badgeBrushLight
}

private val presetStyleCache: Map<String, CardPaletteStyle> = CardColorTheme.entries.associate { theme ->
    theme.key to CardPaletteStyle(
        key = theme.key,
        displayName = theme.displayName,
        accentLight = theme.accentLight,
        accentDark = theme.accentDark,
        lightGradStart = theme.lightGradStart,
        lightGradMid = theme.lightGradMid,
        lightGradEnd = theme.lightGradEnd,
        darkGradStart = theme.darkGradStart,
        darkGradMid = theme.darkGradMid,
        darkGradEnd = theme.darkGradEnd,
        onCardAccentLight = theme.onCardAccentLight,
        onCardAccentDark = theme.onCardAccentDark,
        isCustom = false
    )
}

private val customStyleCache = java.util.concurrent.ConcurrentHashMap<String, CardPaletteStyle>()

fun CardColorTheme.toStyle(): CardPaletteStyle = presetStyleCache.getValue(this.key)

fun isCustomHexColor(key: String?): Boolean {
    return parseHexColor(key) != null
}

fun parseHexColor(raw: String?): Color? {
    val s = raw?.trim().orEmpty()
    if (!s.startsWith("#")) return null
    val hex = s.substring(1)
    if (hex.length != 6 && hex.length != 8) return null
    val parsed = hex.toLongOrNull(16) ?: return null
    val argb = if (hex.length == 6) (0xFF000000L or parsed) else parsed
    return Color(
        red = ((argb shr 16) and 0xFFL).toInt(),
        green = ((argb shr 8) and 0xFFL).toInt(),
        blue = (argb and 0xFFL).toInt(),
        alpha = ((argb shr 24) and 0xFFL).toInt()
    )
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format(java.util.Locale.US, "#%02X%02X%02X", r, g, b)
}

fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(red = r1 + m, green = g1 + m, blue = b1 + m, alpha = 1f)
}

fun colorToHsv(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return Triple(h, s, max)
}

fun resolveCardPalette(key: String?): CardPaletteStyle {
    val clean = key?.trim().orEmpty()
    val preset = presetStyleCache[clean.lowercase(java.util.Locale.ROOT)]
    if (preset != null) return preset

    val customColor = parseHexColor(clean) ?: return presetStyleCache.getValue(CardColorTheme.MINT.key)
    val normalizedHex = colorToHex(customColor)
    return customStyleCache.getOrPut(normalizedHex) {
        val (h, s, v) = colorToHsv(customColor)
        val lightSat = s.coerceIn(0.32f, 0.92f)
        val clampedVal = v.coerceIn(0.36f, 0.88f)
        val lightStart = hsvToColor(h - 6f, (lightSat + 0.08f).coerceAtMost(1f), (clampedVal * 0.44f).coerceAtLeast(0.14f))
        val lightMid = hsvToColor(h, lightSat, (clampedVal * 0.72f).coerceAtLeast(0.24f))
        val lightEnd = hsvToColor(h + 8f, (lightSat * 0.92f).coerceAtLeast(0.28f), (clampedVal * 1.05f).coerceAtMost(0.92f))
        val darkStart = hsvToColor(h - 8f, (lightSat + 0.06f).coerceAtMost(1f), (clampedVal * 0.28f).coerceAtLeast(0.10f))
        val darkMid = hsvToColor(h, lightSat, (clampedVal * 0.50f).coerceAtLeast(0.18f))
        val darkEnd = hsvToColor(h + 8f, (lightSat * 0.92f).coerceAtLeast(0.28f), (clampedVal * 0.76f).coerceAtMost(0.78f))
        val softLightAccent = hsvToColor(h, (lightSat * 0.28f).coerceAtMost(0.32f), 0.98f)
        val softDarkAccent = hsvToColor(h, (lightSat * 0.45f).coerceAtMost(0.48f), 0.95f)
        CardPaletteStyle(
            key = normalizedHex,
            displayName = "Custom",
            accentLight = lightMid,
            accentDark = softDarkAccent,
            lightGradStart = lightStart,
            lightGradMid = lightMid,
            lightGradEnd = lightEnd,
            darkGradStart = darkStart,
            darkGradMid = darkMid,
            darkGradEnd = darkEnd,
            onCardAccentLight = softLightAccent,
            onCardAccentDark = softDarkAccent,
            isCustom = true
        )
    }
}

