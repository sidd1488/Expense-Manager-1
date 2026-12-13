package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Category
import com.example.data.util.Formatters
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = ExpenseTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = colors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.card2)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.text,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            content()
            if (footer != null) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    footer()
                }
            }
        }
    }
}

@Composable
fun DatePickerSheet(
    title: String = "Select date",
    value: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val today = remember { Formatters.todayIso() }
    var visibleMonth by remember(value) {
        mutableStateOf((value.ifBlank { today }).take(7))
    }
    val grid = remember(visibleMonth) { Formatters.calendarGrid(visibleMonth) }

    ExpenseBottomSheet(title = title, onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { visibleMonth = Formatters.shiftMonth(visibleMonth, -1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.text)
                }
                Text(
                    text = Formatters.monthLabel(visibleMonth, full = true),
                    color = colors.text,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                IconButton(onClick = { visibleMonth = Formatters.shiftMonth(visibleMonth, 1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.text)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Formatters.WEEKDAYS_SHORT.forEach { wd ->
                    Text(
                        text = wd.take(1),
                        color = colors.sub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            grid.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val iso = if (day != null) "$visibleMonth-${Formatters.pad2(day)}" else ""
                        val isSelected = day != null && iso == value
                        val isToday = day != null && iso == today
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .then(
                                    if (day != null) Modifier.clickable {
                                        onSelect(iso)
                                        onDismiss()
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day != null) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.primary else Color.Transparent)
                                        .then(
                                            if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.toString(),
                                        color = if (isSelected) colors.onPrimary else colors.text,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            ExpenseButton(
                title = "Today",
                kind = ExpenseButtonKind.Soft,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onSelect(today)
                    onDismiss()
                }
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun SelectSheet(
    title: String,
    options: List<String>,
    selected: String,
    allowNew: Boolean = true,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val filtered = remember(options, trimmed) {
        if (trimmed.isEmpty()) options else options.filter { it.contains(trimmed, ignoreCase = true) }
    }
    val exactMatch = options.any { it.equals(trimmed, ignoreCase = true) }

    ExpenseBottomSheet(title = title, onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (allowNew) "Search or type a new name" else "Search", color = colors.sub) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.sub) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                if (allowNew && trimmed.isNotEmpty() && !exactMatch) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(trimmed)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = colors.primary)
                            Text(
                                text = "Add “$trimmed”",
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
                if (filtered.isEmpty() && (!allowNew || trimmed.isEmpty())) {
                    item {
                        Text(
                            text = "No matches",
                            color = colors.sub,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp)
                        )
                    }
                } else {
                    items(filtered, key = { it }) { option ->
                        val isChosen = option == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(option)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = colors.sub)
                            Text(
                                text = option,
                                color = colors.text,
                                fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (isChosen) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = colors.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

data class MultiSelectOption(val value: String, val label: String, val colorHex: String? = null)

@Composable
fun MultiSelectSheet(
    title: String,
    options: List<MultiSelectOption>,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        val q = query.trim()
        if (q.isEmpty()) options else options.filter { it.label.contains(q, ignoreCase = true) }
    }

    ExpenseBottomSheet(
        title = title,
        onDismiss = onDismiss,
        footer = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpenseButton(
                    title = "Clear",
                    kind = ExpenseButtonKind.Soft,
                    modifier = Modifier.weight(1f),
                    onClick = { onChange(emptyList()) }
                )
                ExpenseButton(
                    title = if (selected.isEmpty()) "Done" else "Done (${selected.size})",
                    modifier = Modifier.weight(2f),
                    onClick = onDismiss
                )
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search", color = colors.sub) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.sub) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(filtered, key = { it.value }) { opt ->
                    val checked = opt.value in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (checked) selected - opt.value else selected + opt.value
                                onChange(next)
                            }
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (checked) colors.primary else colors.sub
                        )
                        if (opt.colorHex != null) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(opt.colorHex, colors.primary))
                            )
                        }
                        Text(
                            text = opt.label,
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryMultiSheet(
    categories: List<Category>,
    types: List<String>,
    selectedCategoryIds: List<String>,
    selectedSubIds: List<String>,
    onChange: (List<String>, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val visibleCats = remember(categories, types) {
        categories.filter { it.type in types }
    }
    val totalCount = selectedCategoryIds.size + selectedSubIds.size

    ExpenseBottomSheet(
        title = "Categories & sub-categories",
        onDismiss = onDismiss,
        footer = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpenseButton(
                    title = "Clear",
                    kind = ExpenseButtonKind.Soft,
                    modifier = Modifier.weight(1f),
                    onClick = { onChange(emptyList(), emptyList()) }
                )
                ExpenseButton(
                    title = if (totalCount == 0) "Done" else "Done ($totalCount)",
                    modifier = Modifier.weight(2f),
                    onClick = onDismiss
                )
            }
        }
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(visibleCats, key = { it.id }) { cat ->
                val catSelected = cat.id in selectedCategoryIds
                val catColor = parseHexColor(cat.color, colors.primary)
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val nextCats = if (catSelected) selectedCategoryIds - cat.id else selectedCategoryIds + cat.id
                                onChange(nextCats, selectedSubIds)
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (catSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (catSelected) colors.primary else colors.sub
                        )
                        IconBadge(iconKey = cat.icon, color = catColor, size = 32.dp)
                        Text(
                            text = cat.name,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (cat.subs.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.padding(start = 38.dp, top = 4.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            cat.subs.forEach { sub ->
                                val subSelected = sub.id in selectedSubIds
                                ExpenseChip(
                                    label = sub.name,
                                    selected = subSelected,
                                    accentColor = catColor,
                                    small = true,
                                    onClick = {
                                        val nextSubs = if (subSelected) selectedSubIds - sub.id else selectedSubIds + sub.id
                                        onChange(selectedCategoryIds, nextSubs)
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.text,
        textContentColor = colors.sub,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(message, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) colors.expense else colors.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.sub, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySplitPickerSheet(
    categories: List<Category>,
    selectedCategoryId: String?,
    selectedSubId: String?,
    onSelect: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(categories, query) {
        val q = query.trim()
        if (q.isEmpty()) categories else categories.filter { cat ->
            cat.name.contains(q, ignoreCase = true) || cat.subs.any { it.name.contains(q, ignoreCase = true) }
        }
    }

    ExpenseBottomSheet(title = "Pick category for split", onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search category…", color = colors.sub) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.sub) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(filtered, key = { it.id }) { cat ->
                    val isSel = cat.id == selectedCategoryId
                    val catColor = parseHexColor(cat.color, colors.primary)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) catColor.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable {
                                    onSelect(cat.id, null)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconBadge(iconKey = cat.icon, color = catColor, size = 36.dp)
                            Text(
                                text = cat.name,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSel && selectedSubId == null) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = catColor)
                            }
                        }
                        if (cat.subs.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.padding(start = 52.dp, top = 4.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cat.subs.forEach { sub ->
                                    val subSel = isSel && selectedSubId == sub.id
                                    ExpenseChip(
                                        label = sub.name,
                                        selected = subSel,
                                        accentColor = catColor,
                                        small = true,
                                        onClick = {
                                            onSelect(cat.id, sub.id)
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalanceExpenseSheet(
    expense: com.example.data.model.Transaction,
    state: com.example.data.model.ExpenseAppState,
    busy: Boolean,
    onSaveIncome: (com.example.data.model.Transaction) -> Unit,
    onOpenFullIncomeForm: (com.example.ui.viewmodel.ActiveTxPrefill) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    val incomeCategories = remember(state.categories) {
        state.categories.filter { it.type == "income" }
    }
    val expenseLabel = remember(expense, state.categories) {
        if (expense.hasCategorySplits()) {
            "${expense.splits.size} split categories"
        } else {
            state.categoryById(expense.categoryId)?.name ?: "Expense"
        }
    }

    var amountText by remember(expense) {
        val rounded = kotlin.math.round(expense.amount * 100.0) / 100.0
        mutableStateOf(if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString())
    }
    var selectedCategoryId by remember(incomeCategories) {
        mutableStateOf(incomeCategories.firstOrNull()?.id.orEmpty())
    }
    var selectedAccountId by remember(expense, state.accounts) {
        mutableStateOf(expense.accountId.ifBlank { state.accounts.firstOrNull()?.id.orEmpty() })
    }
    var payer by remember(expense) {
        mutableStateOf(expense.payee.takeIf { it.isNotBlank() && !it.equals("Me", ignoreCase = true) }.orEmpty())
    }
    var note by remember(expense, expenseLabel) {
        val detail = expense.note.ifBlank { expenseLabel }
        mutableStateOf("Balance for $detail")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

    ExpenseBottomSheet(
        title = "Balance with income?",
        onDismiss = onDismiss,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseButton(
                    title = if (parsedAmount > 0.0) {
                        "Add Income (+${Formatters.formatMoney(parsedAmount, currency, 0)})"
                    } else {
                        "Add Balancing Income"
                    },
                    backgroundColorOverride = colors.income,
                    loading = busy,
                    enabled = !busy && parsedAmount > 0.0 && selectedCategoryId.isNotBlank() && selectedAccountId.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "balance_save_income_button",
                    onClick = {
                        if (parsedAmount <= 0.0) {
                            errorMsg = "Enter an income amount greater than zero."
                            return@ExpenseButton
                        }
                        val incomeTx = com.example.data.model.Transaction(
                            type = "income",
                            amount = parsedAmount,
                            date = expense.date,
                            accountId = selectedAccountId,
                            categoryId = selectedCategoryId,
                            payer = payer.trim(),
                            payee = "Me",
                            note = note.trim()
                        )
                        onSaveIncome(incomeTx)
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseButton(
                        title = "Full form",
                        kind = ExpenseButtonKind.Soft,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        testTag = "balance_full_form_button",
                        onClick = {
                            onOpenFullIncomeForm(
                                com.example.ui.viewmodel.ActiveTxPrefill(
                                    type = "income",
                                    amount = parsedAmount.takeIf { it > 0.0 } ?: expense.amount,
                                    date = expense.date,
                                    accountId = selectedAccountId,
                                    categoryId = selectedCategoryId.takeIf { it.isNotBlank() },
                                    payer = payer.trim(),
                                    payee = "Me",
                                    note = note.trim()
                                )
                            )
                        }
                    )
                    ExpenseButton(
                        title = "Skip",
                        kind = ExpenseButtonKind.Transparent,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        testTag = "balance_skip_button",
                        onClick = onDismiss
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary pill of the expense just logged
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.expense.copy(alpha = 0.10f))
                    .border(1.dp, colors.expense.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Expense recorded · $expenseLabel",
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = "Add a matching income to offset this spend",
                        color = colors.sub,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "-${Formatters.formatMoney(expense.amount, currency, 0)}",
                    color = colors.expense,
                    fontFamily = com.example.ui.theme.JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }

            // Editable balancing income amount
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1) {
                        amountText = cleaned
                        errorMsg = null
                    }
                },
                label = { Text("Income amount ($currency)") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.card,
                    unfocusedContainerColor = colors.card,
                    focusedBorderColor = colors.income,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.income,
                    unfocusedTextColor = colors.income
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Income category selector chips
            if (incomeCategories.isNotEmpty()) {
                Text(
                    text = "INCOME CATEGORY",
                    color = colors.sub,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    incomeCategories.forEach { cat ->
                        ExpenseChip(
                            label = cat.name,
                            iconKey = cat.icon,
                            accentColor = parseHexColor(cat.color, colors.income),
                            selected = selectedCategoryId == cat.id,
                            small = true,
                            onClick = { selectedCategoryId = cat.id }
                        )
                    }
                }
            }

            // Account chips
            if (state.accounts.isNotEmpty()) {
                Text(
                    text = "DEPOSIT INTO ACCOUNT",
                    color = colors.sub,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.accounts.forEach { acc ->
                        ExpenseChip(
                            label = acc.name,
                            iconKey = "wallet-outline",
                            accentColor = parseHexColor(acc.color, colors.primary),
                            selected = selectedAccountId == acc.id,
                            small = true,
                            onClick = { selectedAccountId = acc.id }
                        )
                    }
                }
            }

            // Source / Payer + Note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = payer,
                    onValueChange = { payer = it },
                    label = { Text("From (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.card,
                        unfocusedContainerColor = colors.card,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.text,
                        unfocusedTextColor = colors.text
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.card,
                        unfocusedContainerColor = colors.card,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.text,
                        unfocusedTextColor = colors.text
                    ),
                    modifier = Modifier.weight(1.2f)
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    color = colors.expense,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

