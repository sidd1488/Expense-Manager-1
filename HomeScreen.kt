package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.model.ReportConfig
import com.example.data.util.Defaults
import com.example.data.util.Formatters
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseCard
import com.example.ui.components.IconBadge
import com.example.ui.components.LuminousHeroCard
import com.example.ui.components.ProgressBar
import com.example.ui.components.SectionTitle
import com.example.ui.components.SegmentBar
import com.example.ui.components.SegmentPart
import com.example.ui.components.TransactionRow
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ActiveTxPrefill
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: ExpenseAppState,
    onOpenBudgets: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenParties: () -> Unit,
    onOpenTransactions: () -> Unit,
    onQuickAdd: (ActiveTxPrefill) -> Unit,
    onEditTransaction: (String) -> Unit,
    onOpenReport: (ReportConfig) -> Unit,
    onLoadSampleData: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    var activeMonth by remember { mutableStateOf(Formatters.currentYearMonth()) }

    val monthStats = remember(state.transactions, state.trueIncomeByTxId, activeMonth) {
        var income = 0.0
        var expense = 0.0
        val byCat = linkedMapOf<String, Double>()
        for (tx in state.transactions) {
            if (tx.type == "transfer" || tx.date.take(7) != activeMonth) continue
            if (tx.type == "income") {
                income += state.trueIncomeFor(tx)
            } else {
                expense += tx.amount
                val splits = tx.effectiveSplits()
                if (splits.isEmpty()) {
                    byCat["none"] = (byCat["none"] ?: 0.0) + tx.amount
                } else {
                    for (sp in splits) {
                        val k = sp.categoryId.ifBlank { "none" }
                        byCat[k] = (byCat[k] ?: 0.0) + sp.amount
                    }
                }
            }
        }
        val top = byCat.entries.sortedByDescending { it.value }
        Triple(income, expense, top)
    }

    val monthIncome = monthStats.first
    val monthExpense = monthStats.second
    val monthNet = monthIncome - monthExpense
    val topCategories = monthStats.third

    val recentTransactions = remember(state.transactions) {
        state.transactions
            .sortedWith(compareByDescending<com.example.data.model.Transaction> { it.date }.thenByDescending { it.sortTimestampMillis })
            .take(6)
    }

    val topBudgets = remember(state.budgets, state.categories, topCategories) {
        val spentMap = topCategories.associate { it.key to it.value }
        state.budgets
            .mapNotNull { b ->
                val cat = state.categoryById(b.categoryId) ?: return@mapNotNull null
                Triple(b, cat, spentMap[b.categoryId] ?: 0.0)
            }
            .sortedByDescending { (b, _, spent) -> if (b.amount > 0) spent / b.amount else 0.0 }
            .take(3)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.primary.copy(alpha = if (colors.isDark) 0.14f else 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.85f, 0f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.85f, 0f)
                )
            },
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 118.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "FINANCIAL OVERVIEW",
                        color = colors.primary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "Expense Manager",
                        color = colors.text,
                        fontFamily = OutfitDisplay,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = colors.card,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                        modifier = Modifier
                            .size(46.dp)
                            .testTag("home_parties_button")
                            .clip(CircleShape)
                            .clickable(onClick = onOpenParties)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = "Payers & Payees",
                                tint = colors.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.card,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                        modifier = Modifier
                            .size(46.dp)
                            .testTag("home_budgets_button")
                            .clip(CircleShape)
                            .clickable(onClick = onOpenBudgets)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Budgets",
                                tint = colors.transfer,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        // Luminous Glassmorphic Hero Balance Card
        item {
            Spacer(Modifier.height(16.dp))
            LuminousHeroCard(contentPadding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total Net Worth",
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    if (monthIncome > 0.0) {
                        val rate = (((monthIncome - monthExpense) / monthIncome) * 100.0).roundToInt()
                        val badgeColor = if (rate >= 0) Color(0xFF34D399) else Color(0xFFFB7185)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeColor.copy(alpha = 0.22f))
                                .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${if (rate >= 0) "+" else ""}$rate% saved",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Text(
                    text = Formatters.formatMoney(state.totalNetWorth, currency),
                    color = Color.White,
                    fontFamily = JetBrainsMono,
                    fontSize = 33.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Month pill bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { activeMonth = Formatters.shiftMonth(activeMonth, -1) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = Formatters.monthLabel(activeMonth, full = true),
                        color = Color.White,
                        fontFamily = OutfitDisplay,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp
                    )
                    IconButton(
                        onClick = { activeMonth = Formatters.shiftMonth(activeMonth, 1) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMetricTile(
                        label = "Income",
                        amount = Formatters.formatMoney(monthIncome, currency, 0),
                        icon = Icons.Rounded.ArrowDownward,
                        iconTint = Color(0xFF34D399),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricTile(
                        label = "Expense",
                        amount = Formatters.formatMoney(monthExpense, currency, 0),
                        icon = Icons.Rounded.ArrowUpward,
                        iconTint = Color(0xFFFB7185),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricTile(
                        label = "Net",
                        amount = Formatters.formatMoney(monthNet, currency, 0),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconTint = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Expense",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = colors.expense,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_add_expense",
                    onClick = { onQuickAdd(ActiveTxPrefill(type = "expense", payer = "Me", payee = "")) }
                )
                QuickActionTile(
                    label = "Income",
                    icon = Icons.Rounded.ArrowDownward,
                    tint = colors.income,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_add_income",
                    onClick = { onQuickAdd(ActiveTxPrefill(type = "income", payer = "", payee = "Me")) }
                )
                QuickActionTile(
                    label = "Split",
                    icon = Icons.Rounded.CallSplit,
                    tint = colors.splitAccent,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_add_split",
                    onClick = { onQuickAdd(ActiveTxPrefill(type = "expense", payer = "Me", payee = "", startSplit = true)) }
                )
                QuickActionTile(
                    label = "Balances",
                    icon = Icons.Rounded.Group,
                    tint = colors.primary,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_open_parties",
                    onClick = onOpenParties
                )
            }
        }

        // Accounts Horizontal Strip
        item {
            SectionTitle(title = "Accounts", action = "Manage", onAction = onOpenAccounts)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.accounts.forEach { acc ->
                    val bal = state.balances[acc.id] ?: 0.0
                    val accColor = parseHexColor(acc.color, colors.primary)
                    val accIcon = Defaults.ACCOUNT_TYPES.firstOrNull { it.key == acc.type }?.icon ?: "wallet-outline"
                    ExpenseCard(
                        modifier = Modifier.width(162.dp),
                        contentPadding = 14.dp,
                        onClick = onOpenAccounts
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconBadge(iconKey = accIcon, color = accColor, size = 34.dp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = acc.type.replaceFirstChar { it.uppercase() },
                                    color = accColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Text(
                            text = acc.name,
                            color = colors.sub,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        Text(
                            text = Formatters.formatMoney(bal, currency, 0),
                            color = if (bal < 0) colors.expense else colors.text,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // Khata & Employer Balances Card
        item {
            SectionTitle(title = "Khata & Employer", action = "Manage", onAction = onOpenParties)
            ExpenseCard(
                contentPadding = 14.dp,
                onClick = onOpenParties
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.income.copy(alpha = 0.11f))
                            .border(1.dp, colors.income.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Khata Receivable",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatMoney(state.totalReceivable, currency, 0),
                            color = colors.income,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.expense.copy(alpha = 0.11f))
                            .border(1.dp, colors.expense.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Khata Payable",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatMoney(state.totalPayable, currency, 0),
                            color = colors.expense,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }

                if (state.totalEmployerLiability > 0.005) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.warn.copy(alpha = 0.12f))
                            .border(1.dp, colors.warn.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Employer Debt Liability",
                            color = colors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatMoney(state.totalEmployerLiability, currency, 0),
                            color = colors.expense,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                val topKhata = remember(state.partyBalances) {
                    state.khataParties.take(3)
                }
                if (topKhata.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topKhata.forEach { p ->
                            val balColor = when {
                                p.netBalance > 0.005 -> colors.income
                                p.netBalance < -0.005 -> colors.expense
                                else -> colors.sub
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = Formatters.formatSigned(p.netBalance, currency, 0),
                                    color = balColor,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Mark contacts as Khata / Credit to track receivable & payable balances.",
                        color = colors.sub,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        // Where your money went (Split-aware!)
        item {
            SectionTitle(
                title = "Where your money went",
                action = "Full report",
                onAction = {
                    onOpenReport(
                        ReportConfig(
                            title = "Expense by category",
                            types = listOf("expense"),
                            period = "month",
                            groupBy = "category"
                        )
                    )
                }
            )
            ExpenseCard {
                if (topCategories.isEmpty()) {
                    EmptyStateBox(
                        iconKey = "pie-chart",
                        title = "No expenses this month",
                        subtitle = "Add a transaction or load sample data to explore spending breakdowns.",
                        actionLabel = if (state.transactions.isEmpty()) "Load sample data" else null,
                        onAction = if (state.transactions.isEmpty()) onLoadSampleData else null
                    )
                } else {
                    SegmentBar(
                        parts = topCategories.map { (catId, amount) ->
                            val c = state.categoryById(catId)
                            SegmentPart(amount, c?.let { parseHexColor(it.color, colors.sub) } ?: colors.sub)
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topCategories.take(5).forEach { (catId, amount) ->
                            val cat = state.categoryById(catId)
                            val catColor = cat?.let { parseHexColor(it.color, colors.sub) } ?: colors.sub
                            val pct = if (monthExpense > 0.0) ((amount / monthExpense) * 100.0).roundToInt() else 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onOpenReport(
                                            ReportConfig(
                                                title = "${cat?.name ?: "Uncategorized"} breakdown",
                                                types = listOf("expense"),
                                                period = "month",
                                                categoryIds = if (catId == "none") emptyList() else listOf(catId),
                                                groupBy = "subcategory"
                                            )
                                        )
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconBadge(
                                    iconKey = cat?.icon ?: "ellipsis-horizontal",
                                    color = catColor,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = cat?.name ?: "Uncategorized",
                                                color = colors.text,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$pct%",
                                                color = catColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = Formatters.formatMoney(amount, currency, 0),
                                            color = colors.text,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    ProgressBar(value = amount, max = monthExpense, color = catColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Budgets Summary
        if (topBudgets.isNotEmpty()) {
            item {
                SectionTitle(title = "Budgets", action = "See all", onAction = onOpenBudgets)
                ExpenseCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        topBudgets.forEach { (budget, cat, spent) ->
                            val over = spent > budget.amount
                            val barColor = when {
                                over -> colors.expense
                                budget.amount > 0 && spent / budget.amount > 0.8 -> colors.warn
                                else -> colors.primary
                            }
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat.name,
                                        color = colors.text,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${Formatters.formatCompact(spent, currency)} / ${Formatters.formatCompact(budget.amount, currency)}",
                                        color = if (over) colors.expense else colors.sub,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                }
                                ProgressBar(value = spent, max = budget.amount, color = barColor)
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionTitle(title = "Recent activity", action = "View all", onAction = onOpenTransactions)
            ExpenseCard(contentPadding = 12.dp) {
                if (recentTransactions.isEmpty()) {
                    EmptyStateBox(
                        title = "No transactions yet",
                        subtitle = "Tap + below or use Quick Actions above to record your first entry."
                    )
                } else {
                    recentTransactions.forEachIndexed { idx, tx ->
                        TransactionRow(
                            tx = tx,
                            state = state,
                            showDate = true,
                            showDivider = idx < recentTransactions.lastIndex,
                            onClick = { onEditTransaction(tx.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricTile(
    label: String,
    amount: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Text(
            text = amount,
            color = Color.White,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = ExpenseTheme.colors
    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconBadge(icon = icon, color = tint, size = 36.dp)
        Text(
            text = label,
            color = colors.text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
