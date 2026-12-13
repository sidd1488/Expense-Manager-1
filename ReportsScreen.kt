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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmployerLedgerSummary
import com.example.data.model.ExpenseAppState
import com.example.data.model.PartyRoles
import com.example.data.model.ReportConfig
import com.example.data.model.SavedReport
import com.example.data.util.AccountingEngine
import com.example.data.util.Formatters
import com.example.data.util.ReportEngine
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.IconBadge
import com.example.ui.components.LuminousHeroCard
import com.example.ui.components.ProgressBar
import com.example.ui.components.SectionTitle
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import kotlin.math.max

@Composable
fun ReportsScreen(
    state: ExpenseAppState,
    onOpenReport: (ReportConfig, String?, Boolean) -> Unit,
    onDeleteSavedReport: (String) -> Unit,
    onOpenParties: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    var deletingReport by remember { mutableStateOf<SavedReport?>(null) }
    var summaryPeriod by remember { mutableStateOf("month") }
    var spendMode by remember { mutableStateOf("payee") } // "payee" | "payer"

    val summaryConfig = remember(summaryPeriod) {
        ReportConfig(
            title = "Income vs Expense",
            period = summaryPeriod,
            types = listOf("expense", "income"),
            groupBy = "category"
        )
    }
    val summaryResult = remember(state, summaryConfig) {
        ReportEngine.runReport(state, summaryConfig)
    }

    val partySpendConfig = remember(summaryPeriod, spendMode) {
        ReportConfig(
            title = if (spendMode == "payee") "Spend by Payee" else "Receipts by Payer",
            period = summaryPeriod,
            types = listOf(if (spendMode == "payee") "expense" else "income"),
            groupBy = spendMode
        )
    }
    val partySpendResult = remember(state, partySpendConfig) {
        ReportEngine.runReport(state, partySpendConfig)
    }

    if (deletingReport != null) {
        ConfirmDialog(
            title = "Delete saved report",
            message = "Remove “${deletingReport!!.name}”?",
            confirmLabel = "Delete",
            onConfirm = { onDeleteSavedReport(deletingReport!!.id) },
            onDismiss = { deletingReport = null }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 115.dp)
    ) {
        item {
            Text(
                text = "Reports",
                color = colors.text,
                fontFamily = OutfitDisplay,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "True earned income, employer advances, Khata balances & party spend",
                color = colors.sub,
                fontSize = 13.5.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(14.dp))

            // Quick Period Selector for Live Accounting Reports
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "month" to "This month",
                    "last_month" to "Last month",
                    "year" to "This year",
                    "all" to "All time"
                ).forEach { (key, label) ->
                    ExpenseChip(
                        label = label,
                        selected = summaryPeriod == key,
                        small = true,
                        onClick = { summaryPeriod = key }
                    )
                }
            }
        }

        // 1. Income vs. Expense Summary (True Earned Income vs Actual Expenses)
        item {
            SectionTitle(
                title = "Income vs. Expense",
                action = "Details",
                onAction = { onOpenReport(summaryConfig, null, false) }
            )
            ExpenseCard(
                modifier = Modifier.testTag("reports_income_expense_card"),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Earned Income",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatMoney(summaryResult.income, currency, 0),
                            color = colors.income,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Expenses",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatMoney(summaryResult.expense, currency, 0),
                            color = colors.expense,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Net Savings",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = Formatters.formatSigned(summaryResult.net, currency, 0),
                            color = if (summaryResult.net >= 0) colors.income else colors.expense,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }

                val barMax = max(summaryResult.income, summaryResult.expense).coerceAtLeast(1.0)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    ProgressBar(value = summaryResult.income, max = barMax, color = colors.income, height = 6.dp)
                    ProgressBar(value = summaryResult.expense, max = barMax, color = colors.expense, height = 6.dp)
                }

                if (summaryResult.excludedEmployerLiability > 0.005) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.warn.copy(alpha = 0.12f))
                            .border(1.dp, colors.warn.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.warn,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Excludes ${Formatters.formatMoney(summaryResult.excludedEmployerLiability, currency, 0)} excess employer debt (tracked as liability, not income)",
                            color = colors.text,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // 2. Employer Advance & Liability Ledger
        item {
            SectionTitle(
                title = "Employer Advance & Liability",
                action = "Manage",
                onAction = onOpenParties
            )
            if (state.employerLedgers.isEmpty()) {
                ExpenseCard(
                    modifier = Modifier.testTag("reports_employer_empty_card"),
                    contentPadding = 14.dp,
                    onClick = onOpenParties
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(icon = Icons.Rounded.Work, color = colors.primary, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No Employer profile configured",
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Tag a payer as Employer with monthly salary to auto-track advances, debt clearance & excess liability.",
                                color = colors.sub,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.sub
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.employerLedgers.forEach { ledger ->
                        EmployerLedgerReportCard(
                            ledger = ledger,
                            currency = currency,
                            onClick = onOpenParties
                        )
                    }
                }
            }
        }

        // 3. Khata / Credit Party Balances (CREDIT_PARTY only)
        item {
            SectionTitle(
                title = "Khata / Credit Balances",
                action = "See all",
                onAction = onOpenParties
            )
            ExpenseCard(
                modifier = Modifier.testTag("reports_khata_card"),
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.income.copy(alpha = 0.11f))
                            .border(1.dp, colors.income.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .padding(11.dp)
                    ) {
                        Text(
                            text = "Receivable",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = Formatters.formatMoney(state.totalReceivable, currency, 0),
                            color = colors.income,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.expense.copy(alpha = 0.11f))
                            .border(1.dp, colors.expense.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .padding(11.dp)
                    ) {
                        Text(
                            text = "Payable",
                            color = colors.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = Formatters.formatMoney(state.totalPayable, currency, 0),
                            color = colors.expense,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                if (state.khataParties.isEmpty()) {
                    Text(
                        text = "Only contacts set to Khata / Credit appear here. Regular shops and payees stay excluded from owed balances.",
                        color = colors.sub,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    state.khataParties.take(5).forEachIndexed { idx, p ->
                        val balColor = when {
                            p.netBalance > 0.005 -> colors.income
                            p.netBalance < -0.005 -> colors.expense
                            else -> colors.sub
                        }
                        val statusLabel = when {
                            p.netBalance > 0.005 -> "Owes you"
                            p.netBalance < -0.005 -> "You owe"
                            else -> "Settled"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconBadge(
                                icon = Icons.Rounded.AccountBalance,
                                color = parseHexColor(p.color, colors.primary),
                                size = 34.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$statusLabel · ${p.txCount} txn${if (p.txCount == 1) "" else "s"}",
                                    color = colors.sub,
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(
                                text = Formatters.formatSigned(p.netBalance, currency, 0),
                                color = balColor,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        if (idx < state.khataParties.take(5).lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }
            }
        }

        // 4. Payee / Payer Spend & Receipts Report (Includes Regular parties with 0 balance)
        item {
            SectionTitle(
                title = "Payee & Payer Spend",
                action = "Full report",
                onAction = { onOpenReport(partySpendConfig, null, false) }
            )
            ExpenseCard(
                modifier = Modifier.testTag("reports_party_spend_card"),
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseChip(
                        label = "Paid to Payees",
                        accentColor = colors.expense,
                        selected = spendMode == "payee",
                        small = true,
                        onClick = { spendMode = "payee" }
                    )
                    ExpenseChip(
                        label = "From Payers",
                        accentColor = colors.income,
                        selected = spendMode == "payer",
                        small = true,
                        onClick = { spendMode = "payer" }
                    )
                }

                Spacer(Modifier.height(10.dp))
                val topGroups = partySpendResult.groups.take(5)
                if (topGroups.isEmpty()) {
                    Text(
                        text = if (spendMode == "payee") {
                            "No payee spending recorded in this period."
                        } else {
                            "No payer receipts recorded in this period."
                        },
                        color = colors.sub,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        topGroups.forEach { g ->
                            val partyRole = state.partyByName(g.label)?.partyRole ?: PartyRoles.REGULAR
                            val roleLabel = AccountingEngine.partyRoleLabel(partyRole)
                            val barColor = if (spendMode == "payee") colors.expense else colors.income
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = g.label,
                                            color = colors.text,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.primarySoft)
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = roleLabel,
                                                color = colors.primary,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = Formatters.formatMoney(g.value, currency, 0),
                                        color = barColor,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                ProgressBar(
                                    value = g.value,
                                    max = partySpendResult.max.coerceAtLeast(1.0),
                                    color = barColor,
                                    height = 6.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom report builder Luminous CTA card
        item {
            Spacer(Modifier.height(18.dp))
            LuminousHeroCard(
                modifier = Modifier.testTag("custom_report_builder_card"),
                contentPadding = 18.dp,
                onClick = {
                    onOpenReport(ReportConfig(title = "Custom report"), null, true)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom report builder",
                            color = Color.White,
                            fontFamily = OutfitDisplay,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Slice by period, categories, payers, payees, accounts, and save custom views.",
                            color = Color.White.copy(alpha = 0.84f),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        }

        if (state.savedReports.isNotEmpty()) {
            item {
                SectionTitle(title = "Saved reports")
                ExpenseCard(contentPadding = 12.dp) {
                    state.savedReports.forEachIndexed { idx, rep ->
                        val cfg = rep.toConfig()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenReport(cfg, rep.id, false) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(icon = Icons.Rounded.Bookmark, color = colors.primary, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rep.name,
                                    color = colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ReportEngine.periodLabel(cfg)} · by ${cfg.groupBy}",
                                    color = colors.sub,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { deletingReport = rep }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete saved report",
                                    tint = colors.sub
                                )
                            }
                        }
                        if (idx < state.savedReports.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(title = "Standard reports")
        }

        items(ReportEngine.STANDARD_REPORTS, key = { it.title }) { preset ->
            ExpenseCard(
                modifier = Modifier.padding(bottom = 10.dp),
                contentPadding = 14.dp,
                onClick = { onOpenReport(preset.config, null, false) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IconBadge(
                        iconKey = preset.icon,
                        color = parseHexColor(preset.color, colors.primary),
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.title,
                            color = colors.text,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = preset.subtitle,
                            color = colors.sub,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.sub
                    )
                }
            }
        }
    }
}

@Composable
private fun EmployerLedgerReportCard(
    ledger: EmployerLedgerSummary,
    currency: String,
    onClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val accent = parseHexColor(ledger.color, colors.primary)
    val hasDebt = ledger.currentNetDebt > 0.005

    ExpenseCard(
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconBadge(icon = Icons.Rounded.Work, color = accent, size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ledger.partyName,
                    color = colors.text,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Salary ${Formatters.formatMoney(ledger.expectedMonthlySalary, currency, 0)}/mo · Cycle day ${ledger.salaryCycleDay}",
                    color = colors.sub,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (hasDebt) colors.expense else colors.income).copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (hasDebt) {
                        "Debt ${Formatters.formatMoney(ledger.currentNetDebt, currency, 0)}"
                    } else {
                        "Due ${Formatters.formatMoney(ledger.remainingSalaryThisCycle, currency, 0)}"
                    },
                    color = if (hasDebt) colors.expense else colors.income,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedgerMetricBox(
                label = "Advances Taken",
                value = Formatters.formatMoney(ledger.totalAdvancesTaken, currency, 0),
                valueColor = colors.warn,
                modifier = Modifier.weight(1f)
            )
            LedgerMetricBox(
                label = "Salary Earned",
                value = Formatters.formatMoney(ledger.totalSalaryEarned, currency, 0),
                valueColor = colors.income,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedgerMetricBox(
                label = "Debt Paid",
                value = Formatters.formatMoney(ledger.totalDebtPaid, currency, 0),
                valueColor = colors.primary,
                modifier = Modifier.weight(1f)
            )
            LedgerMetricBox(
                label = if (hasDebt) "Current Net Debt" else "Cycle Remaining",
                value = Formatters.formatMoney(
                    if (hasDebt) ledger.currentNetDebt else ledger.remainingSalaryThisCycle,
                    currency,
                    0
                ),
                valueColor = if (hasDebt) colors.expense else colors.income,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LedgerMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bg)
            .border(0.5.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = colors.sub,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
