package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.model.Transaction
import com.example.data.model.TransactionSplit
import com.example.data.util.Formatters
import com.example.ui.components.CategorySplitPickerSheet
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DatePickerSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.components.ProgressBar
import com.example.ui.components.SelectSheet
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ActiveTxPrefill
import kotlin.math.abs
import kotlin.math.round

private data class SplitDraftRow(
    val uid: Int,
    val categoryId: String = "",
    val subCategoryId: String? = null,
    val amountText: String = ""
)

private fun formatEditableAmount(value: Double): String {
    val rounded = round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    state: ExpenseAppState,
    editTxId: String?,
    prefill: ActiveTxPrefill? = null,
    busy: Boolean,
    onSave: (Transaction, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onCreateCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    val existing = remember(editTxId, state.transactions) {
        editTxId?.let { id -> state.transactions.firstOrNull { it.id == id } }
    }
    val isEdit = existing != null
    val today = remember { Formatters.todayIso() }
    val yesterday = remember { Formatters.addDays(today, -1) }

    var type by remember(existing?.id, prefill) { mutableStateOf(existing?.type ?: prefill?.type ?: "expense") }
    var amountText by remember(existing?.id, prefill) {
        val initAmt = existing?.amount ?: prefill?.amount
        mutableStateOf(initAmt?.let { formatEditableAmount(it) } ?: "")
    }
    var categoryId by remember(existing?.id, prefill) { mutableStateOf(existing?.categoryId ?: prefill?.categoryId) }
    var subCategoryId by remember(existing?.id) { mutableStateOf(existing?.subCategoryId) }

    // Split categories state
    var isSplitMode by remember(existing?.id, prefill) {
        mutableStateOf((existing?.hasCategorySplits() == true) || (prefill?.startSplit == true && (prefill.type != "transfer")))
    }
    var nextRowUid by remember { mutableStateOf(100) }
    val splitRows = remember(existing?.id, prefill) {
        mutableStateListOf<SplitDraftRow>().apply {
            if (existing?.hasCategorySplits() == true) {
                existing.splits.forEachIndexed { idx, sp ->
                    add(
                        SplitDraftRow(
                            uid = idx + 1,
                            categoryId = sp.categoryId,
                            subCategoryId = sp.subCategoryId,
                            amountText = formatEditableAmount(sp.amount)
                        )
                    )
                }
            } else if (prefill?.startSplit == true) {
                val cats = state.categories.filter { it.type == (prefill.type.ifBlank { "expense" }) }
                add(SplitDraftRow(uid = 1, categoryId = cats.getOrNull(0)?.id.orEmpty()))
                add(SplitDraftRow(uid = 2, categoryId = cats.getOrNull(1)?.id.orEmpty()))
            }
        }
    }
    var pickingSplitRowIndex by remember { mutableStateOf<Int?>(null) }

    var dateIso by remember(existing?.id, prefill) { mutableStateOf(existing?.date ?: prefill?.date ?: today) }
    var accountId by remember(existing?.id, prefill, state.accounts) {
        mutableStateOf(existing?.accountId ?: prefill?.accountId ?: state.accounts.firstOrNull()?.id.orEmpty())
    }
    var toAccountId by remember(existing?.id, state.accounts) {
        mutableStateOf(
            existing?.toAccountId
                ?: state.accounts.firstOrNull { it.id != accountId }?.id
                ?: state.accounts.getOrNull(1)?.id.orEmpty()
        )
    }
    var payer by remember(existing?.id, prefill) { mutableStateOf(existing?.payer ?: prefill?.payer ?: "Me") }
    var payee by remember(existing?.id, prefill) { mutableStateOf(existing?.payee ?: prefill?.payee ?: "") }
    var note by remember(existing?.id, prefill) { mutableStateOf(existing?.note ?: prefill?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showDateSheet by remember { mutableStateOf(false) }
    var showPayerSheet by remember { mutableStateOf(false) }
    var showPayeeSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val accent = when (type) {
        "expense" -> colors.expense
        "income" -> colors.income
        else -> colors.transfer
    }

    val categoriesForType = remember(state.categories, type) {
        state.categories.filter { it.type == type }
    }
    val selectedCategory = state.categoryById(categoryId)
    val frequentForType = remember(state.frequent, type) {
        state.frequent.filter { it.type == type }.take(8)
    }

    fun enableSplitMode() {
        val total = amountText.toDoubleOrNull() ?: 0.0
        val firstCat = categoryId?.takeIf { it.isNotBlank() } ?: categoriesForType.firstOrNull()?.id.orEmpty()
        val secondCat = categoriesForType.firstOrNull { it.id != firstCat }?.id.orEmpty()
        val half1 = if (total > 0.0) round((total / 2.0) * 100.0) / 100.0 else 0.0
        val half2 = if (total > 0.0) round((total - half1) * 100.0) / 100.0 else 0.0
        splitRows.clear()
        splitRows.add(
            SplitDraftRow(
                uid = nextRowUid++,
                categoryId = firstCat,
                subCategoryId = subCategoryId,
                amountText = if (half1 > 0.0) formatEditableAmount(half1) else ""
            )
        )
        splitRows.add(
            SplitDraftRow(
                uid = nextRowUid++,
                categoryId = secondCat,
                subCategoryId = null,
                amountText = if (half2 > 0.0) formatEditableAmount(half2) else ""
            )
        )
        isSplitMode = true
        errorMsg = null
    }

    fun disableSplitMode() {
        val primary = splitRows.firstOrNull { it.categoryId.isNotBlank() }
        if (primary != null) {
            categoryId = primary.categoryId
            subCategoryId = primary.subCategoryId
        }
        isSplitMode = false
        errorMsg = null
    }

    if (pickingSplitRowIndex != null && pickingSplitRowIndex!! in splitRows.indices) {
        val idx = pickingSplitRowIndex!!
        val row = splitRows[idx]
        CategorySplitPickerSheet(
            categories = categoriesForType,
            selectedCategoryId = row.categoryId,
            selectedSubId = row.subCategoryId,
            onSelect = { chosenCatId, chosenSubId ->
                if (idx in splitRows.indices) {
                    splitRows[idx] = splitRows[idx].copy(categoryId = chosenCatId, subCategoryId = chosenSubId)
                    errorMsg = null
                }
            },
            onDismiss = { pickingSplitRowIndex = null }
        )
    }

    if (showDateSheet) {
        DatePickerSheet(
            value = dateIso,
            onSelect = { dateIso = it },
            onDismiss = { showDateSheet = false }
        )
    }
    if (showPayerSheet) {
        SelectSheet(
            title = if (type == "expense") "Who paid? (payer)" else "Received from (payer)",
            options = state.payers,
            selected = payer,
            onSelect = { payer = it },
            onDismiss = { showPayerSheet = false }
        )
    }
    if (showPayeeSheet) {
        SelectSheet(
            title = if (type == "expense") "Paid to (payee)" else "Received by (payee)",
            options = state.payees,
            selected = payee,
            onSelect = { payee = it },
            onDismiss = { showPayeeSheet = false }
        )
    }
    if (showDeleteConfirm && existing != null) {
        ConfirmDialog(
            title = "Delete transaction",
            message = "This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = { onDelete(existing.id) },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "Edit transaction" else "New transaction",
                        fontFamily = OutfitDisplay,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            // Segmented Type Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card2)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple("expense", "Expense", Icons.Rounded.ArrowCircleUp),
                    Triple("income", "Income", Icons.Rounded.ArrowCircleDown),
                    Triple("transfer", "Transfer", Icons.Rounded.SwapHoriz)
                ).forEach { (key, label, icon) ->
                    val selected = type == key
                    val tabTint = when (key) {
                        "expense" -> colors.expense
                        "income" -> colors.income
                        else -> colors.transfer
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (selected) Modifier.shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = tabTint.copy(alpha = 0.28f))
                                else Modifier
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.card else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(1.dp, tabTint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                else Modifier
                            )
                            .clickable {
                                if (type != key) {
                                    type = key
                                    categoryId = null
                                    subCategoryId = null
                                    isSplitMode = false
                                    splitRows.clear()
                                    errorMsg = null
                                    when (key) {
                                        "income" -> { payer = ""; payee = "Me" }
                                        "expense" -> { payer = "Me"; payee = "" }
                                        else -> { payer = "Me"; payee = "Me" }
                                    }
                                }
                            }
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) tabTint else colors.sub,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            text = label,
                            color = if (selected) colors.text else colors.sub,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            // Luminous Color-Tinted Amount Input Hero Card
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                                colors.card
                            )
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isSplitMode) "TOTAL SPLIT AMOUNT" else "ENTER AMOUNT",
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = currency,
                            color = accent,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(Modifier.size(6.dp))
                        BasicTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) {
                                    amountText = cleaned
                                    errorMsg = null
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                color = accent,
                                fontFamily = JetBrainsMono,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(accent),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    if (amountText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            color = accent.copy(alpha = 0.35f),
                                            fontFamily = JetBrainsMono,
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.testTag("tx_amount_input")
                        )
                    }
                }
            }

            // Frequently Used Quick Chips (single-category mode)
            if (type != "transfer" && !isEdit && !isSplitMode && frequentForType.isNotEmpty()) {
                FieldLabel("Frequently used")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    frequentForType.forEach { freq ->
                        val cat = state.categoryById(freq.categoryId) ?: return@forEach
                        val sub = state.subCategoryName(freq.categoryId, freq.subCategoryId)
                        val isSel = categoryId == freq.categoryId && subCategoryId == freq.subCategoryId
                        ExpenseChip(
                            label = if (sub.isNotBlank()) "${cat.name} › $sub" else cat.name,
                            iconKey = cat.icon,
                            accentColor = parseHexColor(cat.color, colors.primary),
                            selected = isSel,
                            small = true,
                            onClick = {
                                categoryId = freq.categoryId
                                subCategoryId = freq.subCategoryId
                                errorMsg = null
                            }
                        )
                    }
                }
            }

            // Category Section Header + Split Toggle
            if (type != "transfer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isSplitMode) "SPLIT CATEGORIES (${splitRows.size})" else "CATEGORY",
                        color = colors.sub,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .testTag("toggle_split_categories_button")
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSplitMode) colors.splitAccent else colors.splitAccent.copy(alpha = 0.13f)
                            )
                            .border(
                                width = 1.dp,
                                color = colors.splitAccent.copy(alpha = if (isSplitMode) 1f else 0.35f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                if (isSplitMode) disableSplitMode() else enableSplitMode()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallSplit,
                            contentDescription = "Split categories",
                            tint = if (isSplitMode) Color.White else colors.splitAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isSplitMode) "Split ON" else "Split categories",
                            color = if (isSplitMode) Color.White else colors.splitAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Multi-Category Split Editor
                AnimatedVisibility(visible = isSplitMode) {
                    val totalTarget = amountText.toDoubleOrNull() ?: 0.0
                    val allocatedSum = round(splitRows.sumOf { it.amountText.toDoubleOrNull() ?: 0.0 } * 100.0) / 100.0
                    val diff = round((totalTarget - allocatedSum) * 100.0) / 100.0
                    val isBalanced = totalTarget > 0.0 && abs(diff) <= 0.01

                    ExpenseCard(
                        contentPadding = 14.dp,
                        modifier = Modifier.testTag("split_categories_card")
                    ) {
                        // Allocation status bar + helper actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Allocated ${Formatters.formatMoney(allocatedSum, currency)}",
                                    color = colors.text,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = when {
                                        totalTarget <= 0.0 && allocatedSum > 0.0 -> "Total will auto-fill to ${Formatters.formatMoney(allocatedSum, currency)}"
                                        totalTarget <= 0.0 -> "Enter total above or type amounts below"
                                        isBalanced -> "All splits balanced"
                                        diff > 0.0 -> "${Formatters.formatMoney(diff, currency)} remaining"
                                        else -> "${Formatters.formatMoney(-diff, currency)} over total"
                                    },
                                    color = when {
                                        isBalanced -> colors.income
                                        diff < -0.01 -> colors.expense
                                        else -> colors.warn
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (totalTarget > 0.0 && splitRows.isNotEmpty()) {
                                    Text(
                                        text = "Even",
                                        color = colors.splitAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.splitAccent.copy(alpha = 0.13f))
                                            .clickable {
                                                val n = splitRows.size
                                                val base = round((totalTarget / n) * 100.0) / 100.0
                                                var running = 0.0
                                                for (i in 0 until n) {
                                                    val part = if (i == n - 1) round((totalTarget - running) * 100.0) / 100.0 else base
                                                    running += part
                                                    splitRows[i] = splitRows[i].copy(amountText = formatEditableAmount(part))
                                                }
                                                errorMsg = null
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                                if (allocatedSum > 0.0 && !isBalanced) {
                                    Text(
                                        text = "Match total",
                                        color = colors.primary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.primarySoft)
                                            .clickable {
                                                amountText = formatEditableAmount(allocatedSum)
                                                errorMsg = null
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (totalTarget > 0.0) {
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(
                                value = allocatedSum,
                                max = totalTarget,
                                color = when {
                                    isBalanced -> colors.income
                                    diff < -0.01 -> colors.expense
                                    else -> colors.splitAccent
                                },
                                height = 7.dp
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            splitRows.forEachIndexed { idx, row ->
                                val rowCat = state.categoryById(row.categoryId)
                                val rowSub = state.subCategoryName(row.categoryId, row.subCategoryId)
                                val rowColor = rowCat?.let { parseHexColor(it.color, colors.splitAccent) } ?: colors.sub

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.bg)
                                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Category picker tap box
                                    Row(
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .testTag("split_category_picker_$idx")
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { pickingSplitRowIndex = idx }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconBadge(
                                            iconKey = rowCat?.icon ?: "pricetags-outline",
                                            color = rowColor,
                                            size = 34.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rowCat?.name ?: "Pick category",
                                                color = if (rowCat != null) colors.text else colors.sub,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (rowSub.isNotBlank()) {
                                                Text(
                                                    text = rowSub,
                                                    color = colors.sub,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Choose category",
                                            tint = colors.sub,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Split amount field
                                    Row(
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.card)
                                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = currency,
                                            color = colors.sub,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        BasicTextField(
                                            value = row.amountText,
                                            onValueChange = { raw ->
                                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                                if (cleaned.count { it == '.' } <= 1) {
                                                    splitRows[idx] = row.copy(amountText = cleaned)
                                                    errorMsg = null
                                                }
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            textStyle = TextStyle(
                                                color = colors.text,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            cursorBrush = SolidColor(colors.splitAccent),
                                            decorationBox = { inner ->
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    if (row.amountText.isEmpty()) {
                                                        Text(
                                                            text = "0",
                                                            color = colors.sub.copy(alpha = 0.45f),
                                                            fontFamily = JetBrainsMono,
                                                            fontSize = 14.sp
                                                        )
                                                    }
                                                    inner()
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("split_amount_input_$idx")
                                        )
                                    }

                                    if (splitRows.size > 2) {
                                        IconButton(
                                            onClick = { splitRows.removeAt(idx) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove split",
                                                tint = colors.sub,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (splitRows.size < 20) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_split_row_button")
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.splitAccent.copy(alpha = 0.11f))
                                    .clickable {
                                        val usedIds = splitRows.map { it.categoryId }.toSet()
                                        val nextCat = categoriesForType.firstOrNull { it.id !in usedIds }?.id.orEmpty()
                                        val rem = if (diff > 0.01) formatEditableAmount(diff) else ""
                                        splitRows.add(
                                            SplitDraftRow(
                                                uid = nextRowUid++,
                                                categoryId = nextCat,
                                                amountText = rem
                                            )
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.splitAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Add another category",
                                    color = colors.splitAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Standard Single-Category Grid (when Split Mode is OFF)
                AnimatedVisibility(visible = !isSplitMode) {
                    Column {
                        val tiles: List<com.example.data.model.Category?> = categoriesForType + listOf(null)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tiles.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        if (cat != null) {
                                            val isSel = categoryId == cat.id
                                            val cColor = parseHexColor(cat.color, colors.primary)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(if (isSel) cColor.copy(alpha = 0.16f) else colors.card)
                                                    .border(
                                                        width = if (isSel) 1.6.dp else 0.8.dp,
                                                        color = if (isSel) cColor else colors.border,
                                                        shape = RoundedCornerShape(18.dp)
                                                    )
                                                    .clickable {
                                                        categoryId = cat.id
                                                        subCategoryId = null
                                                        errorMsg = null
                                                    }
                                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                IconBadge(iconKey = cat.icon, color = cColor, size = 36.dp)
                                                Text(
                                                    text = cat.name,
                                                    color = colors.text,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    lineHeight = 13.sp,
                                                    modifier = Modifier.padding(top = 6.dp)
                                                )
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .border(1.2.dp, colors.border, RoundedCornerShape(18.dp))
                                                    .clickable { onCreateCategory(type) }
                                                    .padding(vertical = 14.dp, horizontal = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "New category", tint = colors.primary, modifier = Modifier.size(26.dp))
                                                Text(
                                                    text = "New",
                                                    color = colors.primary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(top = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (selectedCategory != null) {
                            FieldLabel("Sub-category · ${selectedCategory.name}")
                            if (selectedCategory.subs.isEmpty()) {
                                Text(
                                    text = "No sub-categories yet. Add them in Manage categories.",
                                    color = colors.sub,
                                    fontSize = 13.sp
                                )
                            } else {
                                val cColor = parseHexColor(selectedCategory.color, colors.primary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedCategory.subs.forEach { sub ->
                                        ExpenseChip(
                                            label = sub.name,
                                            accentColor = cColor,
                                            selected = subCategoryId == sub.id,
                                            onClick = {
                                                subCategoryId = if (subCategoryId == sub.id) null else sub.id
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Date selector
            FieldLabel("Date")
            val isCustomDate = dateIso != today && dateIso != yesterday
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseChip(
                    label = "Today",
                    iconKey = "calendar-outline",
                    selected = dateIso == today,
                    onClick = { dateIso = today }
                )
                ExpenseChip(
                    label = "Yesterday",
                    selected = dateIso == yesterday,
                    onClick = { dateIso = yesterday }
                )
                ExpenseChip(
                    label = if (isCustomDate) Formatters.shortDate(dateIso) else "Pick date",
                    selected = isCustomDate,
                    onClick = { showDateSheet = true }
                )
            }

            // Account chips
            FieldLabel(if (type == "transfer") "From account" else "Account")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.accounts.forEach { acc ->
                    ExpenseChip(
                        label = acc.name,
                        iconKey = "wallet-outline",
                        accentColor = parseHexColor(acc.color, colors.primary),
                        selected = accountId == acc.id,
                        onClick = {
                            accountId = acc.id
                            if (toAccountId == acc.id) {
                                toAccountId = state.accounts.firstOrNull { it.id != acc.id }?.id.orEmpty()
                            }
                            errorMsg = null
                        }
                    )
                }
            }

            if (type == "transfer") {
                FieldLabel("To account")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.accounts.filter { it.id != accountId }.forEach { acc ->
                        ExpenseChip(
                            label = acc.name,
                            iconKey = "wallet-outline",
                            accentColor = parseHexColor(acc.color, colors.primary),
                            selected = toAccountId == acc.id,
                            onClick = {
                                toAccountId = acc.id
                                errorMsg = null
                            }
                        )
                    }
                }
            }

            // Payer & Payee
            if (type != "transfer") {
                FieldLabel("Payer & payee")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PersonPickerBox(
                        label = if (type == "expense") "Paid by (payer)" else "Received from",
                        value = payer,
                        icon = Icons.Rounded.PersonOutline,
                        onClick = { showPayerSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    PersonPickerBox(
                        label = if (type == "expense") "Paid to (payee)" else "Received by",
                        value = payee,
                        icon = Icons.Rounded.Storefront,
                        onClick = { showPayeeSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                val activePartySummary = state.partyBalanceByName(if (type == "income") payer else payee)
                    ?: state.partyBalanceByName(if (type == "income") payee else payer)
                if (activePartySummary != null && abs(activePartySummary.netBalance) > 0.005) {
                    val balTint = if (activePartySummary.netBalance > 0) colors.income else colors.expense
                    Text(
                        text = "${activePartySummary.name} current balance: ${Formatters.formatSigned(activePartySummary.netBalance, currency, 0)}",
                        color = balTint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }

            // Note
            FieldLabel("Note")
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Add a note (optional)", color = colors.sub) },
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
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    color = colors.expense,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(20.dp))
            ExpenseButton(
                title = if (isEdit) "Save changes" else "Save $type",
                icon = Icons.Rounded.Check,
                backgroundColorOverride = accent,
                loading = busy,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_transaction_button",
                onClick = {
                    if (accountId.isBlank()) {
                        errorMsg = "Add an account first (More → Accounts)."
                        return@ExpenseButton
                    }
                    if (type == "transfer") {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMsg = "Enter an amount greater than zero."
                            return@ExpenseButton
                        }
                        if (toAccountId.isBlank() || toAccountId == accountId) {
                            errorMsg = "Choose two different accounts."
                            return@ExpenseButton
                        }
                        onSave(
                            Transaction(
                                id = existing?.id.orEmpty(),
                                type = type,
                                amount = amt,
                                date = dateIso,
                                accountId = accountId,
                                toAccountId = toAccountId,
                                payer = payer.trim(),
                                payee = payee.trim(),
                                note = note.trim()
                            ),
                            isEdit
                        )
                        return@ExpenseButton
                    }

                    if (isSplitMode) {
                        if (splitRows.size < 2) {
                            errorMsg = "Add at least 2 categories for a split transaction."
                            return@ExpenseButton
                        }
                        val parsedSplits = mutableListOf<TransactionSplit>()
                        for ((i, r) in splitRows.withIndex()) {
                            if (r.categoryId.isBlank()) {
                                errorMsg = "Pick a category for split #${i + 1}."
                                return@ExpenseButton
                            }
                            val sAmt = r.amountText.toDoubleOrNull()
                            if (sAmt == null || sAmt <= 0.0) {
                                errorMsg = "Enter a valid amount for split #${i + 1}."
                                return@ExpenseButton
                            }
                            parsedSplits.add(
                                TransactionSplit(
                                    categoryId = r.categoryId,
                                    subCategoryId = r.subCategoryId,
                                    amount = round(sAmt * 100.0) / 100.0
                                )
                            )
                        }
                        val splitSum = round(parsedSplits.sumOf { it.amount } * 100.0) / 100.0
                        val typedTotal = amountText.toDoubleOrNull()
                        val resolvedTotal = if (typedTotal == null || typedTotal <= 0.0) splitSum else round(typedTotal * 100.0) / 100.0
                        if (abs(resolvedTotal - splitSum) > 0.01) {
                            errorMsg = "Splits (${Formatters.formatMoney(splitSum, currency)}) must equal total (${Formatters.formatMoney(resolvedTotal, currency)}). Tap 'Match total' above."
                            return@ExpenseButton
                        }
                        val primaryCat = parsedSplits.maxByOrNull { it.amount }?.categoryId
                        onSave(
                            Transaction(
                                id = existing?.id.orEmpty(),
                                type = type,
                                amount = resolvedTotal,
                                date = dateIso,
                                accountId = accountId,
                                categoryId = primaryCat,
                                subCategoryId = null,
                                splits = parsedSplits,
                                payer = payer.trim(),
                                payee = payee.trim(),
                                note = note.trim()
                            ),
                            isEdit
                        )
                    } else {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMsg = "Enter an amount greater than zero."
                            return@ExpenseButton
                        }
                        if (categoryId.isNullOrBlank()) {
                            errorMsg = "Please choose a category."
                            return@ExpenseButton
                        }
                        onSave(
                            Transaction(
                                id = existing?.id.orEmpty(),
                                type = type,
                                amount = amt,
                                date = dateIso,
                                accountId = accountId,
                                categoryId = categoryId,
                                subCategoryId = subCategoryId,
                                splits = emptyList(),
                                payer = payer.trim(),
                                payee = payee.trim(),
                                note = note.trim()
                            ),
                            isEdit
                        )
                    }
                }
            )

            if (isEdit) {
                Spacer(Modifier.height(10.dp))
                ExpenseButton(
                    title = "Delete transaction",
                    icon = Icons.Rounded.DeleteOutline,
                    kind = ExpenseButtonKind.Danger,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "delete_transaction_button",
                    onClick = { showDeleteConfirm = true }
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PersonPickerBox(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = colors.sub,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            Text(
                text = value.ifBlank { "Select" },
                color = if (value.isNotBlank()) colors.text else colors.sub,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
