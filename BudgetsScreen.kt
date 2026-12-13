package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.ExpenseAppState
import com.example.data.util.Formatters
import com.example.ui.components.ExpenseBottomSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.components.LuminousHeroCard
import com.example.ui.components.ProgressBar
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor

private data class BudgetRowItem(
    val category: Category,
    val budget: Budget?,
    val spent: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    state: ExpenseAppState,
    busy: Boolean,
    onSaveBudget: (String, Double, () -> Unit) -> Unit,
    onRemoveBudget: (String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    val currentMonth = remember { Formatters.currentYearMonth() }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var limitText by remember { mutableStateOf("") }

    val spentByCategory = remember(state.transactions, currentMonth) {
        val map = mutableMapOf<String, Double>()
        state.transactions.forEach { tx ->
            if (tx.type == "expense" && tx.date.take(7) == currentMonth) {
                for (sp in tx.effectiveSplits()) {
                    if (sp.categoryId.isNotBlank()) {
                        map[sp.categoryId] = (map[sp.categoryId] ?: 0.0) + sp.amount
                    }
                }
            }
        }
        map
    }

    val rows = remember(state.categories, state.budgets, spentByCategory) {
        state.categories
            .filter { it.type == "expense" }
            .map { cat ->
                BudgetRowItem(
                    category = cat,
                    budget = state.budgets.firstOrNull { it.categoryId == cat.id },
                    spent = spentByCategory[cat.id] ?: 0.0
                )
            }
            .sortedWith(compareByDescending<BudgetRowItem> { it.budget != null }.thenByDescending { it.spent })
    }

    val totalBudgeted = remember(state.budgets) { state.budgets.sumOf { it.amount } }
    val totalSpentOnBudgeted = remember(rows) { rows.filter { it.budget != null }.sumOf { it.spent } }

    if (editingCategory != null) {
        val cat = editingCategory!!
        val hasBudget = state.budgets.any { it.categoryId == cat.id }
        val parsed = limitText.toDoubleOrNull() ?: 0.0

        ExpenseBottomSheet(
            title = "Budget · ${cat.name}",
            onDismiss = { editingCategory = null },
            footer = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpenseButton(
                        title = "Save budget",
                        icon = Icons.Rounded.Check,
                        enabled = parsed > 0.0 && !busy,
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onSaveBudget(cat.id, parsed) {
                                editingCategory = null
                            }
                        }
                    )
                    if (hasBudget) {
                        ExpenseButton(
                            title = "Remove budget",
                            kind = ExpenseButtonKind.Danger,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onRemoveBudget(cat.id) {
                                    editingCategory = null
                                }
                            }
                        )
                    }
                }
            }
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                FieldLabel("Monthly limit ($currency)", modifier = Modifier.padding(top = 0.dp))
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) limitText = cleaned
                    },
                    placeholder = { Text("e.g. 5000", color = colors.sub) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        color = colors.text,
                        fontFamily = JetBrainsMono,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.card,
                        unfocusedContainerColor = colors.card,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border
                    ),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                )
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("Budgets", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bg,
                    titleContentColor = colors.text,
                    navigationIconContentColor = colors.text
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 50.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LuminousHeroCard(modifier = Modifier.padding(bottom = 6.dp), contentPadding = 20.dp) {
                    Text(
                        text = "${Formatters.monthLabel(currentMonth, full = true)} · budgeted categories",
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = Formatters.formatMoney(totalSpentOnBudgeted, currency, 0),
                            color = androidx.compose.ui.graphics.Color.White,
                            fontFamily = JetBrainsMono,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "of ${Formatters.formatMoney(totalBudgeted, currency, 0)}",
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressBar(
                        value = totalSpentOnBudgeted,
                        max = totalBudgeted,
                        color = if (totalSpentOnBudgeted > totalBudgeted) androidx.compose.ui.graphics.Color(0xFFFB7185) else androidx.compose.ui.graphics.Color(0xFF34D399),
                        height = 10.dp
                    )
                }
            }

            items(rows, key = { it.category.id }) { row ->
                val cat = row.category
                val budget = row.budget
                val spent = row.spent
                val over = budget != null && spent > budget.amount
                val catColor = parseHexColor(cat.color, colors.primary)

                ExpenseCard(
                    contentPadding = 14.dp,
                    onClick = {
                        editingCategory = cat
                        limitText = budget?.amount?.let {
                            if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
                        }.orEmpty()
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(iconKey = cat.icon, color = catColor, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = when {
                                    budget == null -> "Spent ${Formatters.formatMoney(spent, currency, 0)} · tap to set a budget"
                                    over -> "Over by ${Formatters.formatMoney(spent - budget.amount, currency, 0)}"
                                    else -> "${Formatters.formatMoney(budget.amount - spent, currency, 0)} left"
                                },
                                color = if (over) colors.expense else colors.sub,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                        if (budget != null) {
                            Text(
                                text = "${Formatters.formatMoney(spent, currency, 0)} / ${Formatters.formatMoney(budget.amount, currency, 0)}",
                                color = colors.text,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                    if (budget != null) {
                        Spacer(Modifier.height(10.dp))
                        val barColor = when {
                            over -> colors.expense
                            budget.amount > 0 && spent / budget.amount > 0.8 -> colors.warn
                            else -> catColor
                        }
                        ProgressBar(value = spent, max = budget.amount, color = barColor)
                    }
                }
            }
        }
    }
}
