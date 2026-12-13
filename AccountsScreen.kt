package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.ExpenseAppState
import com.example.data.util.Defaults
import com.example.data.util.Formatters
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.ExpenseBottomSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.theme.AccountColorSwatches
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    state: ExpenseAppState,
    busy: Boolean,
    onSaveAccount: (Account, Boolean, () -> Unit) -> Unit,
    onDeleteAccount: (String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val currency = state.settings.currency

    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var isNew by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var openingText by remember { mutableStateOf("") }
    var accType by remember { mutableStateOf("bank") }
    var accColor by remember { mutableStateOf(AccountColorSwatches[1]) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun openSheet(account: Account?) {
        isNew = account == null
        editingAccount = account ?: Account(id = "", name = "", type = "bank", openingBalance = 0.0, color = AccountColorSwatches[1])
        name = account?.name.orEmpty()
        openingText = account?.openingBalance?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty()
        accType = account?.type ?: "bank"
        accColor = account?.color ?: AccountColorSwatches[1]
    }

    if (confirmDelete && editingAccount != null && !isNew) {
        ConfirmDialog(
            title = "Delete account",
            message = "All transactions of this account will also be deleted.",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteAccount(editingAccount!!.id) {
                    editingAccount = null
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    if (editingAccount != null) {
        ExpenseBottomSheet(
            title = if (isNew) "New account" else "Edit account",
            onDismiss = { editingAccount = null },
            footer = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpenseButton(
                        title = "Save account",
                        icon = Icons.Rounded.Check,
                        enabled = name.trim().isNotEmpty() && !busy,
                        loading = busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val acc = editingAccount!!.copy(
                                name = name.trim(),
                                type = accType,
                                color = accColor,
                                openingBalance = openingText.toDoubleOrNull() ?: 0.0
                            )
                            onSaveAccount(acc, !isNew) {
                                editingAccount = null
                            }
                        }
                    )
                    if (!isNew) {
                        ExpenseButton(
                            title = "Delete account",
                            icon = Icons.Rounded.DeleteOutline,
                            kind = ExpenseButtonKind.Danger,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { confirmDelete = true }
                        )
                    }
                }
            }
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                FieldLabel("Name", modifier = Modifier.padding(top = 0.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Savings Bank", color = colors.sub) },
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

                FieldLabel("Opening balance ($currency)")
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { raw ->
                        openingText = raw.filter { it.isDigit() || it == '.' || it == '-' }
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
                    modifier = Modifier.fillMaxWidth()
                )

                FieldLabel("Type")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Defaults.ACCOUNT_TYPES.forEach { t ->
                        ExpenseChip(
                            label = t.label,
                            iconKey = t.icon,
                            selected = accType == t.key,
                            small = true,
                            onClick = { accType = t.key }
                        )
                    }
                }

                FieldLabel("Colour")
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
                                .clickable { accColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (accColor.equals(hex, ignoreCase = true)) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = { Text("Accounts", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { openSheet(null) }) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = "Add account", tint = colors.primary, modifier = Modifier.size(28.dp))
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
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = "Net worth across accounts",
                        color = colors.sub,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = Formatters.formatMoney(state.totalNetWorth, currency),
                        color = colors.text,
                        fontFamily = JetBrainsMono,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            items(state.accounts, key = { it.id }) { acc ->
                val typeMeta = Defaults.ACCOUNT_TYPES.firstOrNull { it.key == acc.type }
                val liveBal = state.balances[acc.id] ?: acc.openingBalance
                ExpenseCard(
                    contentPadding = 14.dp,
                    onClick = { openSheet(acc) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(
                            iconKey = typeMeta?.icon ?: "wallet",
                            color = parseHexColor(acc.color, colors.primary),
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = acc.name,
                                color = colors.text,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                            Text(
                                text = "${typeMeta?.label ?: acc.type} · opening ${Formatters.formatMoney(acc.openingBalance, currency, 0)}",
                                color = colors.sub,
                                fontSize = 12.5.sp
                            )
                        }
                        Text(
                            text = Formatters.formatMoney(liveBal, currency, 0),
                            color = if (liveBal < 0) colors.expense else colors.text,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        )
                    }
                }
            }
        }
    }
}
