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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.model.Party
import com.example.data.model.PartyRoles
import com.example.data.model.RecurringFrequencies
import com.example.data.model.RecurringRule
import com.example.data.util.AccountingEngine
import com.example.data.util.Formatters
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DatePickerSheet
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseBottomSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.components.LuminousHeroCard
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import kotlin.math.round

private enum class RecurringFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    EMPLOYER("Employer Salary")
}

private fun formatCleanAmount(value: Double): String {
    val r = round(value * 100.0) / 100.0
    return if (r == 0.0) "" else if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecurringTransactionsScreen(
    state: ExpenseAppState,
    busy: Boolean,
    onSaveRule: (RecurringRule, Boolean, () -> Unit) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onDeleteRule: (String, () -> Unit) -> Unit,
    onRunDueNow: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    var activeFilter by remember { mutableStateOf(RecurringFilter.ALL) }

    // Create / Edit Bottom Sheet state
    var showEditor by remember { mutableStateOf(false) }
    var editingRuleId by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("expense") }
    var amountText by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf<String?>(null) }
    var accountId by remember { mutableStateOf(state.accounts.firstOrNull()?.id.orEmpty()) }
    var linkedPartyId by remember { mutableStateOf<String?>(null) }
    var partyNameInput by remember { mutableStateOf("") }
    var frequencyInput by remember { mutableStateOf(RecurringFrequencies.MONTHLY) }
    var dayOfMonthInput by remember { mutableIntStateOf(1) }
    var nextRunIso by remember { mutableStateOf(Formatters.todayIso()) }
    var activeInput by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun openEditor(existing: RecurringRule?) {
        isEditing = existing != null
        editingRuleId = existing?.id.orEmpty()
        titleInput = existing?.title.orEmpty()
        typeInput = existing?.type ?: "expense"
        amountText = existing?.let { formatCleanAmount(it.amount) } ?: ""
        categoryId = existing?.categoryId ?: state.categories.firstOrNull { it.type == (existing?.type ?: "expense") }?.id
        accountId = existing?.accountId?.takeIf { it.isNotBlank() } ?: state.accounts.firstOrNull()?.id.orEmpty()
        linkedPartyId = existing?.partyId
        partyNameInput = existing?.partyName.orEmpty()
        frequencyInput = existing?.frequency ?: RecurringFrequencies.MONTHLY
        dayOfMonthInput = existing?.dayOfMonth?.coerceIn(1, 28) ?: 1
        nextRunIso = if (existing != null && existing.nextRunDate > 0L) {
            AccountingEngine.millisToIsoDate(existing.nextRunDate)
        } else {
            AccountingEngine.millisToIsoDate(
                AccountingEngine.computeInitialNextRunDate(RecurringFrequencies.MONTHLY, 1)
            )
        }
        activeInput = existing?.active ?: true
        showEditor = true
    }

    val filteredRules = remember(state.recurringRules, state.parties, activeFilter) {
        state.recurringRules.filter { rule ->
            val linkedParty = state.partyById(rule.partyId) ?: state.partyByName(rule.partyName)
            when (activeFilter) {
                RecurringFilter.ALL -> true
                RecurringFilter.ACTIVE -> rule.active
                RecurringFilter.PAUSED -> !rule.active
                RecurringFilter.EMPLOYER -> linkedParty?.partyRole == PartyRoles.EMPLOYER
            }
        }
    }

    val activeMonthlyIncome = remember(state.recurringRules) {
        state.recurringRules.filter { it.active && it.type == "income" }.sumOf { rule ->
            when (rule.frequency) {
                RecurringFrequencies.DAILY -> rule.amount * 30.0
                RecurringFrequencies.WEEKLY -> rule.amount * 4.33
                RecurringFrequencies.YEARLY -> rule.amount / 12.0
                else -> rule.amount
            }
        }
    }
    val activeMonthlyExpense = remember(state.recurringRules) {
        state.recurringRules.filter { it.active && it.type == "expense" }.sumOf { rule ->
            when (rule.frequency) {
                RecurringFrequencies.DAILY -> rule.amount * 30.0
                RecurringFrequencies.WEEKLY -> rule.amount * 4.33
                RecurringFrequencies.YEARLY -> rule.amount / 12.0
                else -> rule.amount
            }
        }
    }

    if (showDatePicker) {
        DatePickerSheet(
            title = "Next scheduled run date",
            value = nextRunIso,
            onSelect = { chosen ->
                nextRunIso = chosen
                val dayPart = chosen.takeLast(2).toIntOrNull()
                if (dayPart != null) {
                    dayOfMonthInput = dayPart.coerceIn(1, 28)
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (confirmDelete && isEditing && editingRuleId.isNotBlank()) {
        ConfirmDialog(
            title = "Delete recurring schedule",
            message = "Stop and delete “${titleInput.trim()}”? Previously posted transactions remain untouched.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onDeleteRule(editingRuleId) {
                    showEditor = false
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    if (showEditor) {
        val selectedParty: Party? = linkedPartyId?.let { state.partyById(it) }
            ?: state.partyByName(partyNameInput)
        val isEmployerSalary = typeInput == "income" && selectedParty?.partyRole == PartyRoles.EMPLOYER
        val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
        val effectiveAmount = if (isEmployerSalary && parsedAmount <= 0.0 && (selectedParty?.expectedMonthlySalary ?: 0.0) > 0.0) {
            selectedParty!!.expectedMonthlySalary
        } else {
            parsedAmount
        }
        val canSave = titleInput.trim().isNotEmpty() &&
            accountId.isNotBlank() &&
            (effectiveAmount > 0.0 || isEmployerSalary) &&
            !busy

        val categoriesForType = remember(state.categories, typeInput) {
            state.categories.filter { it.type == typeInput }
        }

        ExpenseBottomSheet(
            title = if (isEditing) "Edit recurring schedule" else "New recurring schedule",
            onDismiss = { showEditor = false },
            footer = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpenseButton(
                        title = if (isEditing) "Save schedule" else "Create schedule",
                        icon = Icons.Rounded.Check,
                        enabled = canSave,
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_recurring_rule_button",
                        onClick = {
                            val runMillis = AccountingEngine.isoDateToRunMillis(nextRunIso)
                            val rule = RecurringRule(
                                id = editingRuleId,
                                title = titleInput.trim(),
                                type = typeInput,
                                amount = effectiveAmount,
                                categoryId = categoryId,
                                accountId = accountId,
                                partyId = selectedParty?.id,
                                partyName = selectedParty?.name ?: partyNameInput.trim(),
                                frequency = frequencyInput,
                                dayOfMonth = dayOfMonthInput.coerceIn(1, 28),
                                nextRunDate = runMillis,
                                active = activeInput
                            )
                            onSaveRule(rule, isEditing) {
                                showEditor = false
                            }
                        }
                    )
                    if (isEditing) {
                        ExpenseButton(
                            title = "Delete schedule",
                            icon = Icons.Rounded.DeleteOutline,
                            kind = ExpenseButtonKind.Danger,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "delete_recurring_rule_button",
                            onClick = { confirmDelete = true }
                        )
                    }
                }
            }
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                // Expense / Income switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.card2)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("expense", "Expense", Icons.Rounded.ArrowCircleUp),
                        Triple("income", "Income", Icons.Rounded.ArrowCircleDown)
                    ).forEach { (key, label, icon) ->
                        val selected = typeInput == key
                        val tint = if (key == "expense") colors.expense else colors.income
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.card else Color.Transparent)
                                .then(
                                    if (selected) Modifier.border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable {
                                    if (typeInput != key) {
                                        typeInput = key
                                        categoryId = state.categories.firstOrNull { it.type == key }?.id
                                    }
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) tint else colors.sub, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = label,
                                color = if (selected) colors.text else colors.sub,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }

                FieldLabel("Title")
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = { Text("e.g. Monthly Salary, House Rent, EMI", color = colors.sub) },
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
                        .testTag("recurring_title_input")
                )

                FieldLabel(if (isEmployerSalary) "Base monthly salary ($currency)" else "Amount ($currency)")
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) amountText = clean
                    },
                    placeholder = {
                        Text(
                            if (isEmployerSalary && (selectedParty?.expectedMonthlySalary ?: 0.0) > 0.0) {
                                formatCleanAmount(selectedParty!!.expectedMonthlySalary)
                            } else "0",
                            color = colors.sub
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                        .testTag("recurring_amount_input")
                )

                // Link to Payer / Payee / Employer
                FieldLabel("Linked Party (Employer / Payee / Payer)")
                if (state.parties.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        ExpenseChip(
                            label = "None",
                            selected = linkedPartyId == null && partyNameInput.isBlank(),
                            small = true,
                            onClick = {
                                linkedPartyId = null
                                partyNameInput = ""
                            }
                        )
                        state.parties.forEach { p ->
                            val badge = when (p.partyRole) {
                                PartyRoles.EMPLOYER -> "${p.name} · Employer"
                                PartyRoles.CREDIT_PARTY -> "${p.name} · Khata"
                                else -> p.name
                            }
                            ExpenseChip(
                                label = badge,
                                selected = linkedPartyId == p.id || partyNameInput.equals(p.name, ignoreCase = true),
                                accentColor = if (p.partyRole == PartyRoles.EMPLOYER) colors.income else colors.primary,
                                small = true,
                                onClick = {
                                    linkedPartyId = p.id
                                    partyNameInput = p.name
                                    if (p.partyRole == PartyRoles.EMPLOYER) {
                                        typeInput = "income"
                                        if (titleInput.isBlank()) titleInput = "${p.name} Salary"
                                        if (p.expectedMonthlySalary > 0.0) {
                                            amountText = formatCleanAmount(p.expectedMonthlySalary)
                                        }
                                        dayOfMonthInput = p.salaryCycleDay.coerceIn(1, 28)
                                        categoryId = state.categories.firstOrNull { it.type == "income" && it.name.contains("Salary", true) }?.id
                                            ?: state.categories.firstOrNull { it.type == "income" }?.id
                                    }
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = partyNameInput,
                    onValueChange = {
                        partyNameInput = it
                        linkedPartyId = state.partyByName(it)?.id
                    },
                    placeholder = { Text("Optional merchant, landlord, or employer name", color = colors.sub) },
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
                    modifier = Modifier.fillMaxWidth()
                )

                // Employer Auto-Settlement Smart Banner
                AnimatedVisibility(visible = isEmployerSalary && selectedParty != null) {
                    val emp = selectedParty!!
                    val liveRemaining = remember(emp, state.transactions) {
                        AccountingEngine.computeRemainingEmployerSalary(emp, state.transactions)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.income.copy(alpha = 0.12f))
                            .border(1.dp, colors.income.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.income, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Employer Auto-Settlement Active",
                                color = colors.income,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "When due, automatically posts only unpaid balance (Expected − Advances − Prior Debt). Current cycle remaining: ${Formatters.formatMoney(liveRemaining, currency, 0)}.",
                                color = colors.text,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                FieldLabel("Frequency")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        RecurringFrequencies.DAILY to "Daily",
                        RecurringFrequencies.WEEKLY to "Weekly",
                        RecurringFrequencies.MONTHLY to "Monthly",
                        RecurringFrequencies.YEARLY to "Yearly"
                    ).forEach { (key, lbl) ->
                        ExpenseChip(
                            label = lbl,
                            selected = frequencyInput == key,
                            small = true,
                            onClick = { frequencyInput = key }
                        )
                    }
                }

                if (frequencyInput == RecurringFrequencies.MONTHLY || frequencyInput == RecurringFrequencies.YEARLY) {
                    FieldLabel("Day of month (1 – 28)")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 5, 7, 10, 15, 20, 25, 28).forEach { d ->
                            ExpenseChip(
                                label = "Day $d",
                                selected = dayOfMonthInput == d,
                                small = true,
                                onClick = { dayOfMonthInput = d }
                            )
                        }
                    }
                }

                FieldLabel("Next run date")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = Formatters.dayHeader(nextRunIso),
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(text = "Change", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }

                FieldLabel("Category")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoriesForType.forEach { cat ->
                        ExpenseChip(
                            label = cat.name,
                            iconKey = cat.icon,
                            accentColor = parseHexColor(cat.color, colors.primary),
                            selected = categoryId == cat.id,
                            small = true,
                            onClick = { categoryId = cat.id }
                        )
                    }
                }

                FieldLabel("Account")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    state.accounts.forEach { acc ->
                        ExpenseChip(
                            label = acc.name,
                            accentColor = parseHexColor(acc.color, colors.primary),
                            selected = accountId == acc.id,
                            small = true,
                            onClick = { accountId = acc.id }
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Recurring Transactions",
                        fontFamily = OutfitDisplay,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRunDueNow,
                        enabled = !busy,
                        modifier = Modifier.testTag("run_due_recurring_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Process due recurring rules now",
                            tint = colors.primary
                        )
                    }
                    IconButton(
                        onClick = { openEditor(null) },
                        modifier = Modifier.testTag("add_recurring_rule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = "Add recurring schedule",
                            tint = colors.primary,
                            modifier = Modifier.size(28.dp)
                        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Summary Banner
            item {
                LuminousHeroCard(contentPadding = 18.dp) {
                    Text(
                        text = "AUTO-SCHEDULED CASHFLOW",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${state.activeRecurringCount} active schedule${if (state.activeRecurringCount == 1) "" else "s"}",
                        color = Color.White,
                        fontFamily = OutfitDisplay,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(12.dp)
                        ) {
                            Text("Est. Monthly Income", color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = Formatters.formatMoney(activeMonthlyIncome, currency, 0),
                                color = Color(0xFF6EE7B7),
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
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(12.dp)
                        ) {
                            Text("Est. Monthly Bills", color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = Formatters.formatMoney(activeMonthlyExpense, currency, 0),
                                color = Color(0xFFFDA4AF),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Checked automatically daily & on app start. Employer salary rules deduct advances and prior debt automatically.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurringFilter.entries.forEach { f ->
                        ExpenseChip(
                            label = f.label,
                            selected = activeFilter == f,
                            small = true,
                            onClick = { activeFilter = f }
                        )
                    }
                }
            }

            if (filteredRules.isEmpty()) {
                item {
                    ExpenseCard {
                        EmptyStateBox(
                            iconKey = "refresh-outline",
                            title = if (state.recurringRules.isEmpty()) "No recurring schedules yet" else "No matching schedules",
                            subtitle = if (state.recurringRules.isEmpty()) {
                                "Automate Monthly Salary, House Rent, Loan EMIs, or Subscriptions. Linked Employer rules auto-calculate unpaid salary balances."
                            } else {
                                "Switch the filter above to see your other schedules."
                            },
                            actionLabel = if (state.recurringRules.isEmpty()) "Add recurring rule" else null,
                            onAction = if (state.recurringRules.isEmpty()) { { openEditor(null) } } else null
                        )
                    }
                }
            } else {
                items(filteredRules, key = { it.id }) { rule ->
                    RecurringRuleCard(
                        rule = rule,
                        state = state,
                        onToggle = { nextActive -> onToggleRule(rule.id, nextActive) },
                        onClick = { openEditor(rule) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecurringRuleCard(
    rule: RecurringRule,
    state: ExpenseAppState,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency
    val cat = state.categoryById(rule.categoryId)
    val acc = state.accountById(rule.accountId)
    val linkedParty = state.partyById(rule.partyId) ?: state.partyByName(rule.partyName)
    val isEmployer = rule.type == "income" && linkedParty?.partyRole == PartyRoles.EMPLOYER
    val employerRemaining = remember(linkedParty, state.transactions, isEmployer) {
        if (isEmployer && linkedParty != null) {
            AccountingEngine.computeRemainingEmployerSalary(linkedParty, state.transactions)
        } else null
    }

    val amountColor = if (rule.type == "income") colors.income else colors.expense
    val badgeColor = cat?.let { parseHexColor(it.color, amountColor) } ?: amountColor
    val nextRunIso = if (rule.nextRunDate > 0L) AccountingEngine.millisToIsoDate(rule.nextRunDate) else ""

    ExpenseCard(
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(
                iconKey = cat?.icon ?: if (isEmployer) "briefcase" else "refresh-outline",
                color = if (rule.active) badgeColor else colors.sub,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = rule.title,
                        color = if (rule.active) colors.text else colors.sub,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!rule.active) {
                        Text(
                            text = "Paused",
                            color = colors.warn,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.warn.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = buildString {
                        append(AccountingEngine.frequencyLabel(rule.frequency, rule.dayOfMonth))
                        if (acc != null) append(" · ${acc.name}")
                        if (rule.partyName.isNotBlank()) append(" · ${rule.partyName}")
                    },
                    color = colors.sub,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (nextRunIso.isNotBlank()) {
                    Text(
                        text = "Next run: ${Formatters.shortDate(nextRunIso)} ${nextRunIso.take(4)}",
                        color = colors.primary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (rule.type == "income") "+" else "-"}${Formatters.formatMoney(rule.amount, currency, 0)}",
                    color = if (rule.active) amountColor else colors.sub,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
                Switch(
                    checked = rule.active,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.primary
                    ),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (isEmployer && employerRemaining != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.income.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Work, contentDescription = null, tint = colors.income, modifier = Modifier.size(14.dp))
                Text(
                    text = "Employer Auto-Balance · Next unpaid payout: ${Formatters.formatMoney(employerRemaining, currency, 0)}",
                    color = colors.income,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
