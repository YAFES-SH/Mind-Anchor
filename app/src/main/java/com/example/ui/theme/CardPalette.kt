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
