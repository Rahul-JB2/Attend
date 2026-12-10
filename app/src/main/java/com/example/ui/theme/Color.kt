package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Educational Brand Palette
val SlateBackground = Color(0xFFF8FAFC)
val SurfaceWhite = Color(0xFFFFFFFF)
val SlateBorder = Color(0xFFE2E8F0)
val SlateSurfaceVariant = Color(0xFFF1F5F9)

val RoyalIndigo = Color(0xFF4F46E5)
val RoyalIndigoDark = Color(0xFF312E81)
val RoyalIndigoContainer = Color(0xFFEEF2FF)
val OnRoyalIndigoContainer = Color(0xFF312E81)

val EmeraldTeal = Color(0xFF0D9488)
val EmeraldTealDark = Color(0xFF115E59)
val EmeraldTealContainer = Color(0xFFCCFBF1)
val OnEmeraldTealContainer = Color(0xFF115E59)

val WarmAmber = Color(0xFFF59E0B)
val WarmAmberDark = Color(0xFFB45309)
val WarmAmberContainer = Color(0xFFFEF3C7)
val OnWarmAmberContainer = Color(0xFF92400E)

val InkPrimary = Color(0xFF0F172A)
val InkSecondary = Color(0xFF475569)
val InkMuted = Color(0xFF64748B)

val DangerRed = Color(0xFFDC2626)
val DangerRedContainer = Color(0xFFFEE2E2)

// Dark mode complementary tokens
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceVariant = Color(0xFF334155)
val DarkBorder = Color(0xFF334155)
val IndigoLight = Color(0xFF818CF8)
val TealLight = Color(0xFF2DD4BF)
val AmberLight = Color(0xFFFBBF24)

// Curated distinct class color tags for student seats
data class ClassTagColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
    val border: Color,
    val hexInt: Int
)

val ClassColorPalette: List<ClassTagColors> = listOf(
    ClassTagColors(
        accent = Color(0xFF0D9488),
        container = Color(0xFFF0FDFA),
        onContainer = Color(0xFF115E59),
        border = Color(0xFF99F6E4),
        hexInt = 0xFF0D9488.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFF4F46E5),
        container = Color(0xFFEEF2FF),
        onContainer = Color(0xFF312E81),
        border = Color(0xFFC7D2FE),
        hexInt = 0xFF4F46E5.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFFD97706),
        container = Color(0xFFFFFBEB),
        onContainer = Color(0xFF92400E),
        border = Color(0xFFFDE68A),
        hexInt = 0xFFD97706.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFFE11D48),
        container = Color(0xFFFFF1F2),
        onContainer = Color(0xFF9F1239),
        border = Color(0xFFFECDD3),
        hexInt = 0xFFE11D48.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFF0284C7),
        container = Color(0xFFF0F9FF),
        onContainer = Color(0xFF075985),
        border = Color(0xFFBAE6FD),
        hexInt = 0xFF0284C7.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFF7C3AED),
        container = Color(0xFFF5F3FF),
        onContainer = Color(0xFF5B21B6),
        border = Color(0xFFDDD6FE),
        hexInt = 0xFF7C3AED.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFF059669),
        container = Color(0xFFECFDF5),
        onContainer = Color(0xFF065F46),
        border = Color(0xFFA7F3D0),
        hexInt = 0xFF059669.toInt()
    ),
    ClassTagColors(
        accent = Color(0xFF0891B2),
        container = Color(0xFFECFEFF),
        onContainer = Color(0xFF155E75),
        border = Color(0xFFA5F3FC),
        hexInt = 0xFF0891B2.toInt()
    )
)

fun classTagColorFor(index: Int): ClassTagColors {
    return ClassColorPalette[Math.floorMod(index, ClassColorPalette.size)]
}

// Notice Designer Color Swatches
val HeadingColorSwatches: List<Pair<String, Long>> = listOf(
    "Royal Indigo" to 0xFF312E81,
    "Deep Slate" to 0xFF0F172A,
    "Emerald" to 0xFF0F766E,
    "Crimson" to 0xFF9F1239,
    "Warm Amber" to 0xFFB45309,
    "Navy Blue" to 0xFF1E3A8A
)

val BodyColorSwatches: List<Pair<String, Long>> = listOf(
    "Charcoal" to 0xFF1E293B,
    "Slate" to 0xFF334155,
    "Pure Ink" to 0xFF0F172A,
    "Muted Gray" to 0xFF475569,
    "Deep Brown" to 0xFF3F2E21
)

val BannerColorSwatches: List<Pair<String, Long>> = listOf(
    "Royal Indigo" to 0xFF4F46E5,
    "Midnight Navy" to 0xFF1E293B,
    "Emerald Teal" to 0xFF0D9488,
    "Festive Amber" to 0xFFD97706,
    "Academic Burgundy" to 0xFF881337,
    "Soft Slate" to 0xFFF1F5F9
)
