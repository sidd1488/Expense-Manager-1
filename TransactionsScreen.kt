package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.model.Transaction
import com.example.data.util.Formatters
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.TransactionRow
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay

private data class DaySection(
    val date: String,
    val items: List<Transaction>,
    val net: Double
)

@Composable
fun TransactionsScreen(
    state: ExpenseAppState,
    onEditTransaction: (String) -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") }
    var activeMonth by remember { mutableStateOf<String?>(Formatters.currentYearMonth()) }

    val sections = remember(state.transactions, searchQuery, typeFilter, activeMonth, state.categories) {
        val q = searchQuery.trim().lowercase()
        val filtered = state.transactions.filter { tx ->
            if (typeFilter == "split") {
                if (!tx.hasCategorySplits()) return@filter false
            } else if (typeFilter != "all" && tx.type != typeFilter) {
                return@filter false
            }
            if (activeMonth != null && tx.date.take(7) != activeMonth) return@filter false
            if (q.isNotEmpty()) {
                val catText = tx.effectiveSplits().joinToString(" ") { sp ->
                    val cName = state.categoryById(sp.categoryId)?.name.orEmpty()
                    val sName = state.subCategoryName(sp.categoryId, sp.subCategoryId)
                    "$cName $sName"
                }
                val hay = "${tx.note} ${tx.payer} ${tx.payee} $catText ${tx.amount}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
        filtered.groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (date, txs) ->
                val sortedTxs = txs.sortedByDescending { it.sortTimestampMillis }
                val net = sortedTxs.sumOf {
                    when (it.type) {
                        "income" -> it.amount
                        "expense" -> -it.amount
                        else -> 0.0
                    }
                }
                DaySection(date, sortedTxs, net)
            }
    }

    val totals = remember(sections) {
        var inc = 0.0
        var exp = 0.0
        sections.forEach { sec ->
            sec.items.forEach { tx ->
                if (tx.type == "income") inc += tx.amount
                else if (tx.type == "expense") exp += tx.amount
            }
        }
        inc to exp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Activity",
                color = colors.text,
                fontFamily = OutfitDisplay,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search payee, note, category, amount…", color = colors.sub, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Clear search", tint = colors.sub)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.card,
                    unfocusedContainerColor = colors.card,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transactions_search_input")
            )

            // Month navigator pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    enabled = activeMonth != null,
                    onClick = { activeMonth = activeMonth?.let { Formatters.shiftMonth(it, -1) } },
                    modifier = Modifier.alpha(if (activeMonth != null) 1f else 0.3f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.text)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeMonth = if (activeMonth != null) null else Formatters.currentYearMonth()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = activeMonth?.let { Formatters.monthLabel(it, full = true) } ?: "All time",
                        color = colors.text,
                        fontFamily = OutfitDisplay,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (activeMonth != null) "· All" else "· Month",
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    enabled = activeMonth != null,
                    onClick = { activeMonth = activeMonth?.let { Formatters.shiftMonth(it, 1) } },
                    modifier = Modifier.alpha(if (activeMonth != null) 1f else 0.3f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.text)
                }
            }

            // Type filter chips (including Split filter!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("all", "All", colors.primary),
                    Triple("expense", "Expense", colors.expense),
                    Triple("income", "Income", colors.income),
                    Triple("split", "Split", colors.splitAccent),
                    Triple("transfer", "Transfer", colors.transfer)
                ).forEach { (key, label, tint) ->
                    ExpenseChip(
                        label = label,
                        accentColor = tint,
                        selected = typeFilter == key,
                        small = true,
                        onClick = { typeFilter = key }
                    )
                }
            }

            // Summary Pill Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniPill(
                    label = "In",
                    value = Formatters.formatMoney(totals.first, currency, 0),
                    tint = colors.income,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniPill(
                    label = "Out",
                    value = Formatters.formatMoney(totals.second, currency, 0),
                    tint = colors.expense,
                    modifier = Modifier.weight(1f)
                )
                val net = totals.first - totals.second
                SummaryMiniPill(
                    label = "Net",
                    value = Formatters.formatSigned(net, currency, 0),
                    tint = if (net >= 0) colors.primary else colors.expense,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sections.isEmpty()) {
                item {
                    ExpenseCard {
                        EmptyStateBox(
                            iconKey = "search",
                            title = "Nothing found",
                            subtitle = "Try another month, filter, or search term."
                        )
                    }
                }
            } else {
                items(sections, key = { it.date }) { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.dayHeader(section.date),
                                color = colors.sub,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "${if (section.net >= 0) "+" else ""}${Formatters.formatMoney(section.net, currency, 0)}",
                                color = if (section.net < 0) colors.expense else colors.income,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                        }
                        ExpenseCard(contentPadding = 12.dp) {
                            section.items.forEachIndexed { idx, tx ->
                                TransactionRow(
                                    tx = tx,
                                    state = state,
                                    showDate = false,
                                    showDivider = idx < section.items.lastIndex,
                                    onClick = { onEditTransaction(tx.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.11f))
            .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            text = value,
            color = tint,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
