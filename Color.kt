package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Luminous modern fintech Light palette (Pearl canvas, Sapphire-Teal hero, Rose/Emerald/Indigo accents)
val LightBg = Color(0xFFF4F6FB)
val LightCard = Color(0xFFFFFFFF)
val LightCard2 = Color(0xFFECEFF7)
val LightText = Color(0xFF0F172A)
val LightSub = Color(0xFF64748B)
val LightBorder = Color(0xFFE2E8F4)
val LightPrimary = Color(0xFF0D9488)
val LightPrimaryDeep = Color(0xFF0F766E)
val LightPrimarySoft = Color(0xFFCCFBF1)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightIncome = Color(0xFF059669)
val LightExpense = Color(0xFFE11D48)
val LightWarn = Color(0xFFD97706)
val LightTransfer = Color(0xFF4F46E5)
val LightHeroStart = Color(0xFF0F172A)
val LightHeroMid = Color(0xFF134E4A)
val LightHeroEnd = Color(0xFF0D9488)
val LightHeroGlowA = Color(0xFF2DD4BF)
val LightHeroGlowB = Color(0xFF6366F1)
val LightSplitAccent = Color(0xFF7C3AED)

// Deep Obsidian-Sapphire Dark palette with glowing teal, coral & violet accents
val DarkBg = Color(0xFF090E1A)
val DarkCard = Color(0xFF121A2C)
val DarkCard2 = Color(0xFF1B263F)
val DarkText = Color(0xFFF1F5F9)
val DarkSub = Color(0xFF94A3B8)
val DarkBorder = Color(0xFF253352)
val DarkPrimary = Color(0xFF2DD4BF)
val DarkPrimaryDeep = Color(0xFF0D9488)
val DarkPrimarySoft = Color(0xFF12373A)
val DarkOnPrimary = Color(0xFF04201E)
val DarkIncome = Color(0xFF34D399)
val DarkExpense = Color(0xFFFB7185)
val DarkWarn = Color(0xFFFBBF24)
val DarkTransfer = Color(0xFF818CF8)
val DarkHeroStart = Color(0xFF111C33)
val DarkHeroMid = Color(0xFF133B46)
val DarkHeroEnd = Color(0xFF0F6B64)
val DarkHeroGlowA = Color(0xFF2DD4BF)
val DarkHeroGlowB = Color(0xFF818CF8)
val DarkSplitAccent = Color(0xFFA78BFA)

val ChartPaletteHex = listOf(
    "#0D9488", "#4F46E5", "#F97316", "#8B5CF6", "#EC4899", "#EAB308",
    "#14B8A6", "#E11D48", "#6366F1", "#10B981", "#06B6D4", "#D946EF"
)

val CategoryColorSwatches = listOf(
    "#E11D48", "#F97316", "#EAB308", "#84CC16", "#10B981", "#0D9488",
    "#06B6D4", "#3B82F6", "#4F46E5", "#7C3AED", "#D946EF", "#EC4899",
    "#64748B", "#0F766E", "#B45309", "#BE123C"
)

val AccountColorSwatches = listOf(
    "#10B981", "#3B82F6", "#E11D48", "#7C3AED",
    "#F97316", "#06B6D4", "#EC4899", "#EAB308"
)

fun parseHexColor(hex: String, fallback: Color = LightPrimary): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
