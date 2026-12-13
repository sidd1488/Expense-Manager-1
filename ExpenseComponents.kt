package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountingTags
import com.example.data.model.ExpenseAppState
import com.example.data.model.Transaction
import com.example.data.util.AccountingEngine
import com.example.data.util.Formatters
import com.example.data.util.IconRegistry
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import kotlin.math.max

@Composable
fun ExpenseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ExpenseTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor ?: colors.card,
        border = BorderStroke(
            width = if (colors.isDark) 1.dp else 0.8.dp,
            color = colors.border.copy(alpha = if (colors.isDark) 0.85f else 0.8f)
        ),
        shadowElevation = if (colors.isDark) 0.dp else 4.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun LuminousHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ExpenseTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val glowA = colors.heroGlowA
    val glowB = colors.heroGlowB

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 12.dp else 14.dp,
                shape = shape,
                ambientColor = colors.heroEnd.copy(alpha = 0.45f),
                spotColor = colors.heroStart.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowA.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.14f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowB.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.95f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.08f, size.height * 0.95f)
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

@Composable
fun IconBadge(
    iconKey: String,
    color: Color,
    size: Dp = 40.dp,
    contentDescription: String? = null
) {
    IconBadge(
        icon = IconRegistry.resolve(iconKey),
        color = color,
        size = size,
        contentDescription = contentDescription
    )
}

@Composable
fun IconBadge(
    icon: ImageVector,
    color: Color,
    size: Dp = 40.dp,
    contentDescription: String? = null
) {
    val corner = size * 0.36f
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(color.copy(alpha = 0.24f), color.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, color.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun ExpenseChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconKey: String? = null,
    iconVector: ImageVector? = null,
    accentColor: Color? = null,
    small: Boolean = false
) {
    val colors = ExpenseTheme.colors
    val tint = accentColor ?: colors.primary
    val bgColor = if (selected) tint else colors.card
    val borderColor = if (selected) tint else colors.border
    val textColor = if (selected) Color.White else colors.text
    val shape = RoundedCornerShape(22.dp)
    val resolvedIcon = iconVector ?: iconKey?.let { IconRegistry.resolve(it) }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = if (small) 35.dp else 42.dp)
            .then(
                if (selected) Modifier.shadow(4.dp, shape, ambientColor = tint.copy(alpha = 0.35f), spotColor = tint.copy(alpha = 0.35f))
                else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (small) 12.dp else 15.dp, vertical = if (small) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (resolvedIcon != null) {
            Icon(
                imageVector = resolvedIcon,
                contentDescription = null,
                tint = if (selected) Color.White else tint,
                modifier = Modifier.size(if (small) 14.dp else 16.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = if (small) 12.5.sp else 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class ExpenseButtonKind { Primary, Soft, Danger, Transparent }

@Composable
fun ExpenseButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    kind: ExpenseButtonKind = ExpenseButtonKind.Primary,
    backgroundColorOverride: Color? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String? = null
) {
    val colors = ExpenseTheme.colors
    val solidBg = backgroundColorOverride ?: when (kind) {
        ExpenseButtonKind.Primary -> colors.primary
        ExpenseButtonKind.Soft -> colors.primarySoft
        ExpenseButtonKind.Danger -> colors.expense.copy(alpha = 0.14f)
        ExpenseButtonKind.Transparent -> Color.Transparent
    }
    val fg = when {
        backgroundColorOverride != null -> Color.White
        kind == ExpenseButtonKind.Primary -> colors.onPrimary
        kind == ExpenseButtonKind.Danger -> colors.expense
        else -> colors.primary
    }
    val shape = RoundedCornerShape(16.dp)
    val usePrimaryGradient = backgroundColorOverride == null && kind == ExpenseButtonKind.Primary

    val bgModifier = when {
        usePrimaryGradient -> Modifier.background(
            Brush.horizontalGradient(
                colors = listOf(
                    colors.primary.copy(alpha = if (enabled) 1f else 0.45f),
                    colors.primaryDeep.copy(alpha = if (enabled) 1f else 0.45f)
                )
            )
        )
        else -> Modifier.background(if (enabled) solidBg else solidBg.copy(alpha = 0.45f))
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .then(
                if (enabled && (kind == ExpenseButtonKind.Primary || backgroundColorOverride != null)) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        ambientColor = solidBg.copy(alpha = 0.35f),
                        spotColor = solidBg.copy(alpha = 0.35f)
                    )
                } else Modifier
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .then(bgModifier)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = fg,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            color = fg,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = colors.text,
            fontFamily = OutfitDisplay,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
        if (action != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primarySoft.copy(alpha = if (colors.isDark) 0.7f else 0.75f))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = action,
                    color = colors.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    val colors = ExpenseTheme.colors
    Text(
        text = text.uppercase(),
        color = colors.sub,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp)
    )
}

@Composable
fun EmptyStateBox(
    iconKey: String = "receipt",
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = ExpenseTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.primary.copy(alpha = 0.22f), colors.transfer.copy(alpha = 0.14f))
                    )
                )
                .border(1.dp, colors.primary.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = IconRegistry.resolve(iconKey),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            color = colors.text,
            fontFamily = OutfitDisplay,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = colors.sub,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(6.dp))
            ExpenseButton(
                title = actionLabel,
                onClick = onAction,
                kind = ExpenseButtonKind.Soft
            )
        }
    }
}

@Composable
fun SettingsRow(
    iconKey: String,
    label: String,
    value: String? = null,
    color: Color? = null,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val colors = ExpenseTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(iconKey = iconKey, color = color ?: colors.primary, size = 38.dp)
            Text(
                text = label,
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!value.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.card2)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = value,
                        color = colors.sub,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.sub,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
        }
    }
}

@Composable
fun ProgressBar(
    value: Double,
    max: Double,
    color: Color,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val targetFraction = if (max > 0.0) (value / max).toFloat().coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 350f),
        label = "progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(colors.card2)
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.82f), color)
                        )
                    )
            )
        }
    }
}

data class SegmentPart(val value: Double, val color: Color)

@Composable
fun SegmentBar(
    parts: List<SegmentPart>,
    height: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val positive = parts.filter { it.value > 0.0 }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(colors.card2),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        positive.forEach { part ->
            Box(
                modifier = Modifier
                    .weight(part.value.toFloat().coerceAtLeast(0.01f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(part.color)
            )
        }
    }
}

data class VBarEntry(
    val label: String,
    val income: Double,
    val expense: Double,
    val single: Double = 0.0,
    val color: Color? = null
)

@Composable
fun VBarChart(
    data: List<VBarEntry>,
    currency: String,
    showIncome: Boolean,
    showExpense: Boolean,
    singleMetric: Boolean,
    height: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val maxVal = max(
        1.0,
        data.maxOfOrNull { entry ->
            if (singleMetric) entry.single
            else max(if (showIncome) entry.income else 0.0, if (showExpense) entry.expense else 0.0)
        } ?: 1.0
    )
    val scrollable = data.size > 7
    val scrollState = rememberScrollState()

    val rowModifier = if (scrollable) {
        modifier.fillMaxWidth().horizontalScroll(scrollState)
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier.padding(top = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = if (scrollable) Arrangement.spacedBy(6.dp) else Arrangement.SpaceEvenly
    ) {
        data.forEach { entry ->
            Column(
                modifier = if (scrollable) Modifier.width(46.dp) else Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.height(height),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (singleMetric) {
                        BarColumn(
                            value = entry.single,
                            maxValue = maxVal,
                            maxHeight = height,
                            barColor = entry.color ?: colors.primary,
                            currency = currency
                        )
                    } else {
                        if (showIncome) {
                            BarColumn(
                                value = entry.income,
                                maxValue = maxVal,
                                maxHeight = height,
                                barColor = colors.income,
                                currency = currency
                            )
                        }
                        if (showExpense) {
                            BarColumn(
                                value = entry.expense,
                                maxValue = maxVal,
                                maxHeight = height,
                                barColor = colors.expense,
                                currency = currency
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.label,
                    color = colors.sub,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BarColumn(
    value: Double,
    maxValue: Double,
    maxHeight: Dp,
    barColor: Color,
    currency: String
) {
    val colors = ExpenseTheme.colors
    val usable = (maxHeight.value - 18f).coerceAtLeast(16f)
    val barHeightDp = if (value > 0.0) {
        ((value / maxValue).toFloat().coerceIn(0f, 1f) * usable).coerceAtLeast(4f).dp
    } else {
        2.dp
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier.width(18.dp)
    ) {
        if (value > 0.0) {
            Text(
                text = Formatters.formatCompact(value, currency),
                color = colors.sub,
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
        }
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(barHeightDp)
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(barColor, barColor.copy(alpha = 0.72f))
                    )
                )
        )
    }
}

@Composable
fun TransactionRow(
    tx: Transaction,
    state: ExpenseAppState,
    showDate: Boolean = false,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    val isTransfer = tx.type == "transfer"
    val isSplit = tx.hasCategorySplits()
    val cat = state.categoryById(tx.categoryId)
    val badgeColor = when {
        isTransfer -> colors.transfer
        isSplit -> colors.splitAccent
        else -> cat?.let { parseHexColor(it.color, colors.sub) } ?: colors.sub
    }

    val subName = state.subCategoryName(tx.categoryId, tx.subCategoryId)
    val title = when {
        isTransfer -> "Transfer"
        isSplit -> {
            val names = tx.splits.map { sp -> state.categoryById(sp.categoryId)?.name ?: "Other" }.distinct()
            when {
                names.size <= 2 -> names.joinToString(" + ")
                else -> "${names[0]} + ${names[1]} +${names.size - 2}"
            }
        }
        cat != null && subName.isNotBlank() -> "${cat.name} › $subName"
        cat != null -> cat.name
        else -> "Uncategorized"
    }

    val accName = state.accountById(tx.accountId)?.name.orEmpty()
    val toAccName = state.accountById(tx.toAccountId)?.name.orEmpty()
    val baseSub = when {
        isTransfer -> "${accName.ifBlank { "?" }} → ${toAccName.ifBlank { "?" }}"
        tx.type == "expense" -> {
            val payerPrefix = if (tx.payer.isNotBlank() && tx.payer != "Me") "${tx.payer} paid · " else ""
            "$payerPrefix${tx.payee.ifBlank { accName }}"
        }
        else -> {
            val fromPart = if (tx.payer.isNotBlank()) "From ${tx.payer}" else accName
            val toPart = if (tx.payee.isNotBlank() && tx.payee != "Me") " → ${tx.payee}" else ""
            "$fromPart$toPart"
        }
    }
    val subtitle = buildString {
        append(baseSub)
        if (tx.note.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(tx.note)
        }
    }

    val amountColor = when (tx.type) {
        "expense" -> colors.expense
        "income" -> colors.income
        else -> colors.transfer
    }
    val amountPrefix = when (tx.type) {
        "expense" -> "-"
        "income" -> "+"
        else -> ""
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 11.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSplit) {
                IconBadge(icon = Icons.Rounded.CallSplit, color = colors.splitAccent, size = 42.dp)
            } else {
                val iconKey = if (isTransfer) "swap-horizontal" else cat?.icon ?: "ellipsis-horizontal"
                IconBadge(iconKey = iconKey, color = badgeColor, size = 42.dp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = colors.text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSplit) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.splitAccent.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            tx.splits.take(3).forEach { sp ->
                                val dotColor = state.categoryById(sp.categoryId)?.let { parseHexColor(it.color, colors.splitAccent) }
                                    ?: colors.splitAccent
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                            Text(
                                text = "${tx.splits.size}",
                                color = colors.splitAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    val tagLabel = AccountingEngine.accountingTagLabel(tx.accountingTag)
                    if (tagLabel != null) {
                        val tagTint = when (tx.accountingTag) {
                            AccountingTags.DEBT_PAID -> colors.warn
                            AccountingTags.SALARY_SETTLEMENT -> colors.income
                            else -> colors.primary
                        }
                        Text(
                            text = tagLabel,
                            color = tagTint,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(tagTint.copy(alpha = 0.13f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (!tx.recurringRuleId.isNullOrBlank()) {
                        Text(
                            text = "Auto",
                            color = colors.transfer,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.transfer.copy(alpha = 0.13f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.sub,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(amountColor.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$amountPrefix${Formatters.formatMoney(tx.amount, currency, 0)}",
                        color = amountColor,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        maxLines = 1
                    )
                }
                if (showDate) {
                    Text(
                        text = Formatters.shortDate(tx.date),
                        color = colors.sub,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.75f))
        }
    }
}
