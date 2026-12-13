package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EmployerLedgerSummary
import com.example.data.model.ExpenseAppState
import com.example.data.model.Party
import com.example.data.model.PartyBalanceSummary
import com.example.data.model.PartyRoles
import com.example.data.util.AccountingEngine
import com.example.data.util.Formatters
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseBottomSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.TransactionRow
import com.example.ui.theme.AccountColorSwatches
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ActiveTxPrefill
import kotlin.math.abs

private enum class PartyFilter(val label: String) {
    ALL("All"),
    CREDIT("Khata / Credit"),
    EMPLOYER("Employers"),
    REGULAR("Regular"),
    RECEIVABLE("To receive (+)"),
    PAYABLE("To pay (−)")
}

private fun formatEditableNumber(v: Double): String {
    val absVal = abs(v)
    return if (absVal == 0.0) "" else if (absVal % 1.0 == 0.0) absVal.toLong().toString() else absVal.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreen(
    state: ExpenseAppState,
    busy: Boolean,
    onSaveParty: (Party, Boolean, String?, () -> Unit) -> Unit,
    onDeleteParty: (String, () -> Unit) -> Unit,
    onRecordTransaction: (ActiveTxPrefill) -> Unit,
    onEditTransaction: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(PartyFilter.ALL) }
    var selectedPartyName by remember { mutableStateOf<String?>(null) }

    // Add / Edit Party sheet state
    var showEditSheet by remember { mutableStateOf(false) }
    var editingPartyId by remember { mutableStateOf("") }
    var editingPreviousName by remember { mutableStateOf<String?>(null) }
    var isEditingExistingDoc by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var roleInput by remember { mutableStateOf("both") }
    var partyRoleInput by remember { mutableStateOf(PartyRoles.REGULAR) }
    var expectedSalaryText by remember { mutableStateOf("") }
    var salaryCycleDayInput by remember { mutableIntStateOf(1) }
    var openingDirPositive by remember { mutableStateOf(true) }
    var openingAmountText by remember { mutableStateOf("") }
    var colorInput by remember { mutableStateOf(AccountColorSwatches[0]) }
    var noteInput by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    fun openAddEditSheet(summary: PartyBalanceSummary?) {
        val existingDoc = summary?.party
        isEditingExistingDoc = existingDoc != null
        editingPartyId = existingDoc?.id.orEmpty()
        editingPreviousName = summary?.name
        nameInput = summary?.name.orEmpty()
        roleInput = summary?.role ?: "both"
        partyRoleInput = summary?.partyRole ?: PartyRoles.REGULAR
        expectedSalaryText = formatEditableNumber(summary?.expectedMonthlySalary ?: 0.0)
        salaryCycleDayInput = (summary?.salaryCycleDay ?: 1).coerceIn(1, 28)
        val opening = summary?.openingBalance ?: 0.0
        openingDirPositive = opening >= 0.0
        openingAmountText = formatEditableNumber(opening)
        colorInput = summary?.color ?: AccountColorSwatches[0]
        noteInput = summary?.note.orEmpty()
        showEditSheet = true
    }

    val selectedSummary = remember(selectedPartyName, state.partyBalances) {
        selectedPartyName?.let { n -> state.partyBalances.firstOrNull { it.name.equals(n, ignoreCase = true) } }
    }

    val filteredParties = remember(state.partyBalances, searchQuery, activeFilter) {
        val q = searchQuery.trim()
        state.partyBalances.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.note.contains(q, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                PartyFilter.ALL -> true
                PartyFilter.CREDIT -> item.isCreditParty
                PartyFilter.EMPLOYER -> item.isEmployer
                PartyFilter.REGULAR -> item.isRegular
                PartyFilter.RECEIVABLE -> item.isCreditParty && item.netBalance > 0.005
                PartyFilter.PAYABLE -> item.isCreditParty && item.netBalance < -0.005
            }
            matchesQuery && matchesFilter
        }
    }

    val receivableCount = remember(state.khataParties) { state.khataParties.count { it.netBalance > 0.005 } }
    val payableCount = remember(state.khataParties) { state.khataParties.count { it.netBalance < -0.005 } }

    if (confirmDelete && isEditingExistingDoc && editingPartyId.isNotBlank()) {
        ConfirmDialog(
            title = "Remove saved profile",
            message = "This removes the saved accounting role and settings for ${nameInput.trim()}. Existing transactions are kept.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                onDeleteParty(editingPartyId) {
                    showEditSheet = false
                    selectedPartyName = null
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    // Add / Edit Party Bottom Sheet
    if (showEditSheet) {
        val cleanName = nameInput.trim()
        val canSave = cleanName.isNotEmpty() && !cleanName.equals("Me", ignoreCase = true) && !busy
        ExpenseBottomSheet(
            title = if (isEditingExistingDoc) "Edit payer / payee" else "Add payer / payee",
            onDismiss = { showEditSheet = false },
            footer = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpenseButton(
                        title = if (isEditingExistingDoc) "Save changes" else "Save profile",
                        icon = Icons.Rounded.Check,
                        enabled = canSave,
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_party_button",
                        onClick = {
                            val rawAmt = openingAmountText.toDoubleOrNull() ?: 0.0
                            val signedOpening = when (partyRoleInput) {
                                PartyRoles.REGULAR -> 0.0
                                PartyRoles.EMPLOYER -> -abs(rawAmt) // Optional prior employer debt
                                else -> if (openingDirPositive) abs(rawAmt) else -abs(rawAmt)
                            }
                            val salary = if (partyRoleInput == PartyRoles.EMPLOYER) {
                                expectedSalaryText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            } else {
                                0.0
                            }
                            val party = Party(
                                id = editingPartyId,
                                name = cleanName,
                                role = if (partyRoleInput == PartyRoles.EMPLOYER) "payer" else roleInput,
                                partyRole = partyRoleInput,
                                expectedMonthlySalary = salary,
                                salaryCycleDay = salaryCycleDayInput.coerceIn(1, 28),
                                openingBalance = signedOpening,
                                color = colorInput,
                                note = noteInput.trim()
                            )
                            onSaveParty(party, isEditingExistingDoc, editingPreviousName) {
                                showEditSheet = false
                                if (selectedPartyName != null) {
                                    selectedPartyName = cleanName
                                }
                            }
                        }
                    )
                    if (isEditingExistingDoc) {
                        ExpenseButton(
                            title = "Remove saved profile",
                            icon = Icons.Rounded.DeleteOutline,
                            kind = ExpenseButtonKind.Danger,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "delete_party_button",
                            onClick = { confirmDelete = true }
                        )
                    }
                }
            }
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                FieldLabel("Name", modifier = Modifier.padding(top = 0.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text("e.g. Acme Corp, Alex, Grocery Store", color = colors.sub) },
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
                        .testTag("party_name_input")
                )

                // Accounting Rule Selector (Rule A / B / C)
                FieldLabel("Accounting Rule")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(PartyRoles.REGULAR, "Regular", colors.sub),
                        Triple(PartyRoles.CREDIT_PARTY, "Khata", colors.transfer),
                        Triple(PartyRoles.EMPLOYER, "Employer", colors.income)
                    ).forEach { (key, label, tint) ->
                        val selected = partyRoleInput == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("party_role_${key.lowercase()}")
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) tint.copy(alpha = 0.16f) else colors.card)
                                .border(1.5.dp, if (selected) tint else colors.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    partyRoleInput = key
                                    if (key == PartyRoles.EMPLOYER) roleInput = "payer"
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) tint else colors.sub,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Helpful explanation of selected accounting rule
                val ruleHelp = when (partyRoleInput) {
                    PartyRoles.EMPLOYER ->
                        "Rule C: Incoming payments auto-track salary advances, clear prior debt first, and carry any excess above monthly salary as Employer Debt."
                    PartyRoles.CREDIT_PARTY ->
                        "Rule B: Maintains a running Khata receivable/payable balance between you and this person."
                    else ->
                        "Rule A: Tracks total spend & receipts for reporting without creating an owed balance."
                }
                Text(
                    text = ruleHelp,
                    color = colors.sub,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.card2)
                        .padding(10.dp)
                )

                // Employer-specific configuration
                AnimatedVisibility(visible = partyRoleInput == PartyRoles.EMPLOYER) {
                    Column {
                        FieldLabel("Expected Monthly Salary ($currency)")
                        OutlinedTextField(
                            value = expectedSalaryText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                if (clean.count { it == '.' } <= 1) expectedSalaryText = clean
                            },
                            placeholder = { Text("e.g. 50000", color = colors.sub) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.card,
                                unfocusedContainerColor = colors.card,
                                focusedBorderColor = colors.income,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.text,
                                unfocusedTextColor = colors.text
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("employer_salary_input")
                        )

                        FieldLabel("Salary Cycle Start Day (1 – 28)")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 5, 7, 10, 15, 20, 25, 28).forEach { day ->
                                ExpenseChip(
                                    label = "Day $day",
                                    selected = salaryCycleDayInput == day,
                                    accentColor = colors.income,
                                    small = true,
                                    onClick = { salaryCycleDayInput = day }
                                )
                            }
                        }

                        FieldLabel("Prior Carried-Forward Employer Debt ($currency, optional)")
                        OutlinedTextField(
                            value = openingAmountText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) openingAmountText = cleaned
                            },
                            placeholder = { Text("0", color = colors.sub) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.card,
                                unfocusedContainerColor = colors.card,
                                focusedBorderColor = colors.expense,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.text,
                                unfocusedTextColor = colors.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Contact direction (for Regular / Credit Party)
                if (partyRoleInput != PartyRoles.EMPLOYER) {
                    FieldLabel("Typical Direction")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("both" to "Both", "payer" to "Payer", "payee" to "Payee").forEach { (key, label) ->
                            ExpenseChip(
                                label = label,
                                selected = roleInput == key,
                                small = true,
                                onClick = { roleInput = key }
                            )
                        }
                    }
                }

                // Opening Balance (Khata / Credit Party only)
                AnimatedVisibility(visible = partyRoleInput == PartyRoles.CREDIT_PARTY) {
                    Column {
                        FieldLabel("Opening Khata Balance ($currency)")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DirectionToggleTile(
                                label = "They owe me (+)",
                                selected = openingDirPositive,
                                accent = colors.income,
                                onClick = { openingDirPositive = true },
                                modifier = Modifier.weight(1f)
                            )
                            DirectionToggleTile(
                                label = "I owe them (−)",
                                selected = !openingDirPositive,
                                accent = colors.expense,
                                onClick = { openingDirPositive = false },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = openingAmountText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) openingAmountText = cleaned
                            },
                            placeholder = { Text("0", color = colors.sub) },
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
                                .testTag("party_opening_input")
                        )
                    }
                }

                FieldLabel("Note (optional)")
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = { Text("e.g. Roommate, Company, Rent", color = colors.sub) },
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

                FieldLabel("Badge colour")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    AccountColorSwatches.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .clickable { colorInput = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorInput.equals(hex, ignoreCase = true)) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Party Ledger Detail Sheet
    if (selectedSummary != null && !showEditSheet) {
        val item = selectedSummary
        val employerLedger: EmployerLedgerSummary? = if (item.isEmployer) {
            state.employerLedgerByName(item.name)
        } else null
        val isPositive = item.isCreditParty && item.netBalance > 0.005
        val isNegative = item.isCreditParty && item.netBalance < -0.005

        ExpenseBottomSheet(
            title = item.name,
            onDismiss = { selectedPartyName = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                if (item.isEmployer && employerLedger != null) {
                    // Employer Advance & Liability Ledger Detail Card
                    ExpenseCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "EMPLOYER · CYCLE DAY ${employerLedger.salaryCycleDay}",
                                    color = colors.income,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = if (employerLedger.currentNetDebt > 0.005) {
                                        "Debt: ${Formatters.formatMoney(employerLedger.currentNetDebt, currency, 0)}"
                                    } else {
                                        "Unpaid: ${Formatters.formatMoney(employerLedger.remainingSalaryThisCycle, currency, 0)}"
                                    },
                                    color = if (employerLedger.currentNetDebt > 0.005) colors.expense else colors.income,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Text(
                                    text = "Monthly salary: ${Formatters.formatMoney(employerLedger.expectedMonthlySalary, currency, 0)}",
                                    color = colors.sub,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            PartyInitialsAvatar(name = item.name, colorHex = item.color, size = 48.dp)
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.card2)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LedgerMiniStat(
                                label = "Advances",
                                value = Formatters.formatMoney(employerLedger.totalAdvancesTaken, currency, 0),
                                valueColor = colors.text,
                                modifier = Modifier.weight(1f)
                            )
                            LedgerMiniStat(
                                label = "Earned",
                                value = Formatters.formatMoney(employerLedger.totalSalaryEarned, currency, 0),
                                valueColor = colors.income,
                                modifier = Modifier.weight(1f)
                            )
                            LedgerMiniStat(
                                label = "Debt Paid",
                                value = Formatters.formatMoney(employerLedger.totalDebtPaid, currency, 0),
                                valueColor = colors.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    val balanceColor = when {
                        item.isRegular -> colors.sub
                        isPositive -> colors.income
                        isNegative -> colors.expense
                        else -> colors.sub
                    }
                    val statusText = when {
                        item.isRegular -> "Regular party · Spend & receipts only (no balance owed)"
                        isPositive -> "Khata Receivable · Owes you"
                        isNegative -> "Khata Payable · You owe"
                        else -> "Khata · All settled"
                    }

                    ExpenseCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusText,
                                    color = colors.sub,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (item.isRegular) {
                                        Formatters.formatMoney(item.paidOut + item.receivedIn, currency, 0)
                                    } else {
                                        Formatters.formatSigned(item.netBalance, currency)
                                    },
                                    color = if (item.isRegular) colors.text else balanceColor,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                if (item.note.isNotBlank()) {
                                    Text(
                                        text = item.note,
                                        color = colors.sub,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                            PartyInitialsAvatar(name = item.name, colorHex = item.color, size = 48.dp)
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.card2)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (item.isCreditParty) {
                                LedgerMiniStat(
                                    label = "Opening",
                                    value = Formatters.formatSigned(item.openingBalance, currency, 0),
                                    valueColor = colors.text,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            LedgerMiniStat(
                                label = "Paid out",
                                value = Formatters.formatMoney(item.paidOut, currency, 0),
                                valueColor = colors.expense,
                                modifier = Modifier.weight(1f)
                            )
                            LedgerMiniStat(
                                label = "Received",
                                value = Formatters.formatMoney(item.receivedIn, currency, 0),
                                valueColor = colors.income,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isPositive || isNegative) {
                        ExpenseButton(
                            title = "Settle up",
                            icon = Icons.Rounded.CheckCircle,
                            backgroundColorOverride = colors.primary,
                            modifier = Modifier.weight(1f),
                            testTag = "party_settle_up_button",
                            onClick = {
                                val prefill = if (isPositive) {
                                    ActiveTxPrefill(
                                        type = "income",
                                        amount = abs(item.netBalance),
                                        payer = item.name,
                                        payee = "Me",
                                        note = "Settlement from ${item.name}"
                                    )
                                } else {
                                    ActiveTxPrefill(
                                        type = "expense",
                                        amount = abs(item.netBalance),
                                        payer = "Me",
                                        payee = item.name,
                                        note = "Settlement to ${item.name}"
                                    )
                                }
                                selectedPartyName = null
                                onRecordTransaction(prefill)
                            }
                        )
                    }
                    ExpenseButton(
                        title = if (item.isEmployer) "Record payout" else "Add entry",
                        icon = Icons.Rounded.Add,
                        kind = ExpenseButtonKind.Soft,
                        modifier = Modifier.weight(1f),
                        testTag = "party_add_entry_button",
                        onClick = {
                            val prefill = if (item.isEmployer || item.role == "payer") {
                                ActiveTxPrefill(type = "income", payer = item.name, payee = "Me")
                            } else {
                                ActiveTxPrefill(type = "expense", payer = "Me", payee = item.name)
                            }
                            selectedPartyName = null
                            onRecordTransaction(prefill)
                        }
                    )
                    IconButton(
                        onClick = { openAddEditSheet(item) },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .testTag("party_edit_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit profile and accounting role",
                            tint = colors.primary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "TRANSACTIONS (${item.txCount})",
                    color = colors.sub,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (item.txs.isEmpty()) {
                    ExpenseCard(contentPadding = 16.dp) {
                        Text(
                            text = "No transactions recorded with ${item.name} yet.",
                            color = colors.sub,
                            fontSize = 13.5.sp
                        )
                    }
                } else {
                    ExpenseCard(contentPadding = 10.dp) {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(item.txs, key = { it.id }) { tx ->
                                TransactionRow(
                                    tx = tx,
                                    state = state,
                                    showDate = true,
                                    showDivider = tx.id != item.txs.last().id,
                                    onClick = {
                                        selectedPartyName = null
                                        onEditTransaction(tx.id)
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("Payers & Payees", fontFamily = OutfitDisplay, fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { openAddEditSheet(null) },
                        modifier = Modifier.testTag("add_party_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircle,
                            contentDescription = "Add payer or payee",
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hero Balance Overview Banner (Khata Credit Parties + Employer Debt Indicator)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.primary, colors.primaryDeep)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Khata (Credit Party) Balances",
                                color = colors.onPrimary.copy(alpha = 0.86f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (state.totalEmployerLiability > 0.005) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF43F5E).copy(alpha = 0.28f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Emp. Debt ${Formatters.formatCompact(state.totalEmployerLiability, currency)}",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "To Receive",
                                        color = colors.onPrimary.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = Formatters.formatMoney(state.totalReceivable, currency, 0),
                                    color = colors.onPrimary,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Text(
                                    text = "$receivableCount credit ${if (receivableCount == 1) "party" else "parties"}",
                                    color = colors.onPrimary.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "To Pay",
                                        color = colors.onPrimary.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = Formatters.formatMoney(state.totalPayable, currency, 0),
                                    color = colors.onPrimary,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Text(
                                    text = "$payableCount credit ${if (payableCount == 1) "party" else "parties"}",
                                    color = colors.onPrimary.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Assign Regular, Khata/Credit, or Employer roles. Regular merchants track spend only without owed balances.",
                            color = colors.onPrimary.copy(alpha = 0.82f),
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            // Search + Filter bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search employers, khata & regular contacts", color = colors.sub) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.sub) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.sub)
                                }
                            }
                        } else null,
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
                            .testTag("parties_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PartyFilter.entries.forEach { filter ->
                            ExpenseChip(
                                label = filter.label,
                                selected = activeFilter == filter,
                                small = true,
                                onClick = { activeFilter = filter }
                            )
                        }
                    }
                }
            }

            if (filteredParties.isEmpty()) {
                item {
                    ExpenseCard {
                        EmptyStateBox(
                            iconKey = "people",
                            title = if (state.partyBalances.isEmpty()) "No payers or payees yet" else "No matching contacts",
                            subtitle = if (state.partyBalances.isEmpty()) {
                                "Add an Employer for auto salary-advance tracking, a Khata party for credit balances, or record transactions with Regular shops."
                            } else {
                                "Try clearing your search or switching the role filter."
                            },
                            actionLabel = if (state.partyBalances.isEmpty()) "Add payer / payee" else null,
                            onAction = if (state.partyBalances.isEmpty()) { { openAddEditSheet(null) } } else null
                        )
                    }
                }
            } else {
                items(filteredParties, key = { it.name.lowercase() }) { item ->
                    PartyBalanceRowCard(
                        item = item,
                        employerLedger = if (item.isEmployer) state.employerLedgerByName(item.name) else null,
                        currency = currency,
                        onClick = { selectedPartyName = item.name }
                    )
                }
            }
        }
    }
}

@Composable
private fun PartyBalanceRowCard(
    item: PartyBalanceSummary,
    employerLedger: EmployerLedgerSummary?,
    currency: String,
    onClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val roleBadgeColor = when (item.partyRole) {
        PartyRoles.EMPLOYER -> colors.income
        PartyRoles.CREDIT_PARTY -> colors.transfer
        else -> colors.sub
    }
    val roleBadgeText = AccountingEngine.partyRoleLabel(item.partyRole)

    ExpenseCard(
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PartyInitialsAvatar(name = item.name, colorHex = item.color, size = 44.dp)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = roleBadgeText,
                        color = roleBadgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(roleBadgeColor.copy(alpha = 0.13f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                val summaryLine = when {
                    item.isEmployer && employerLedger != null ->
                        "Salary ${Formatters.formatCompact(employerLedger.expectedMonthlySalary, currency)}/mo · Cycle Day ${employerLedger.salaryCycleDay}"
                    else -> {
                        val parts = buildList {
                            if (item.paidOut > 0.0) add("Paid ${Formatters.formatCompact(item.paidOut, currency)}")
                            if (item.receivedIn > 0.0) add("Recv ${Formatters.formatCompact(item.receivedIn, currency)}")
                            if (item.isCreditParty && abs(item.openingBalance) > 0.005) {
                                add("Open ${Formatters.formatSigned(item.openingBalance, currency, 0)}")
                            }
                            if (isEmpty()) add("${item.txCount} transactions")
                        }
                        parts.joinToString(" · ")
                    }
                }
                Text(
                    text = summaryLine,
                    color = colors.sub,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                when {
                    item.isEmployer && employerLedger != null -> {
                        val hasDebt = employerLedger.currentNetDebt > 0.005
                        val amtColor = if (hasDebt) colors.expense else colors.income
                        Text(
                            text = if (hasDebt) {
                                "-${Formatters.formatMoney(employerLedger.currentNetDebt, currency, 0)}"
                            } else {
                                Formatters.formatMoney(employerLedger.remainingSalaryThisCycle, currency, 0)
                            },
                            color = amtColor,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            maxLines = 1
                        )
                        Text(
                            text = if (hasDebt) "Emp. Debt" else "Unpaid Cycle",
                            color = amtColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(amtColor.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    item.isCreditParty -> {
                        val isPos = item.netBalance > 0.005
                        val isNeg = item.netBalance < -0.005
                        val balColor = when {
                            isPos -> colors.income
                            isNeg -> colors.expense
                            else -> colors.sub
                        }
                        Text(
                            text = Formatters.formatSigned(item.netBalance, currency, 0),
                            color = balColor,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.5.sp,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                isPos -> "Receivable"
                                isNeg -> "Payable"
                                else -> "Settled"
                            },
                            color = balColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(balColor.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    else -> {
                        val totalFlow = item.paidOut + item.receivedIn
                        Text(
                            text = Formatters.formatMoney(totalFlow, currency, 0),
                            color = colors.text,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "No balance",
                            color = colors.sub,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.card2)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyInitialsAvatar(
    name: String,
    colorHex: String,
    size: androidx.compose.ui.unit.Dp
) {
    val colors = ExpenseTheme.colors
    val tint = parseHexColor(colorHex, colors.primary)
    val initials = remember(name) {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words[0].first()}${words[1].first()}".uppercase()
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = tint,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp
        )
    }
}

@Composable
private fun LedgerMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = colors.sub,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMono,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun DirectionToggleTile(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.15f) else colors.card)
            .border(1.5.dp, if (selected) accent else colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.sub,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
