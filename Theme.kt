package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ExpenseColors(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val card2: Color,
    val text: Color,
    val sub: Color,
    val border: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val income: Color,
    val expense: Color,
    val warn: Color,
    val transfer: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroGlowA: Color,
    val heroGlowB: Color,
    val splitAccent: Color
)

private val LightExpenseColors = ExpenseColors(
    isDark = false,
    bg = LightBg,
    card = LightCard,
    card2 = LightCard2,
    text = LightText,
    sub = LightSub,
    border = LightBorder,
    primary = LightPrimary,
    primaryDeep = LightPrimaryDeep,
    primarySoft = LightPrimarySoft,
    onPrimary = LightOnPrimary,
    income = LightIncome,
    expense = LightExpense,
    warn = LightWarn,
    transfer = LightTransfer,
    heroStart = LightHeroStart,
    heroMid = LightHeroMid,
    heroEnd = LightHeroEnd,
    heroGlowA = LightHeroGlowA,
    heroGlowB = LightHeroGlowB,
    splitAccent = LightSplitAccent
)

private val DarkExpenseColors = ExpenseColors(
    isDark = true,
    bg = DarkBg,
    card = DarkCard,
    card2 = DarkCard2,
    text = DarkText,
    sub = DarkSub,
    border = DarkBorder,
    primary = DarkPrimary,
    primaryDeep = DarkPrimaryDeep,
    primarySoft = DarkPrimarySoft,
    onPrimary = DarkOnPrimary,
    income = DarkIncome,
    expense = DarkExpense,
    warn = DarkWarn,
    transfer = DarkTransfer,
    heroStart = DarkHeroStart,
    heroMid = DarkHeroMid,
    heroEnd = DarkHeroEnd,
    heroGlowA = DarkHeroGlowA,
    heroGlowB = DarkHeroGlowB,
    splitAccent = DarkSplitAccent
)

private val LightMaterialColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimarySoft,
    onPrimaryContainer = LightPrimaryDeep,
    secondary = LightTransfer,
    onSecondary = Color.White,
    tertiary = LightSplitAccent,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightText,
    surface = LightCard,
    onSurface = LightText,
    surfaceVariant = LightCard2,
    onSurfaceVariant = LightSub,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightExpense,
    onError = Color.White
)

private val DarkMaterialColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimarySoft,
    onPrimaryContainer = DarkPrimary,
    secondary = DarkTransfer,
    onSecondary = Color.White,
    tertiary = DarkSplitAccent,
    onTertiary = Color.White,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkCard2,
    onSurfaceVariant = DarkSub,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkExpense,
    onError = Color.White
)

private val ExpenseShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val LocalExpenseColors = staticCompositionLocalOf { LightExpenseColors }

object ExpenseTheme {
    val colors: ExpenseColors
        @Composable
        get() = LocalExpenseColors.current
}

@Composable
fun ExpenseManagerTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val expenseColors = if (useDark) DarkExpenseColors else LightExpenseColors
    val colorScheme = if (useDark) DarkMaterialColorScheme else LightMaterialColorScheme

    CompositionLocalProvider(LocalExpenseColors provides expenseColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpenseTypography,
            shapes = ExpenseShapes,
            content = content
        )
    }
}
