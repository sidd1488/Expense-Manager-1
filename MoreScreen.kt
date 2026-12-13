package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.util.Formatters
import com.example.data.util.ReportEngine
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.LuminousHeroCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.SettingsRow
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.OutfitDisplay
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: ExpenseAppState,
    userEmail: String?,
    onOpenCategories: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenParties: () -> Unit,
    onOpenRecurring: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAll: () -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit
) {
    val colors = ExpenseTheme.colors
    val context = LocalContext.current

    var confirmLoadSample by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }

    if (confirmLoadSample) {
        ConfirmDialog(
            title = "Load sample data",
            message = "This replaces all your current data with 4 months of demo transactions, accounts, and budgets.",
            confirmLabel = "Load",
            destructive = false,
            onConfirm = onLoadSampleData,
            onDismiss = { confirmLoadSample = false }
        )
    }

    if (confirmClearAll) {
        ConfirmDialog(
            title = "Clear all transactions",
            message = "All transactions, budgets, and saved reports will be removed. Categories and accounts are kept.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = onClearAll,
            onDismiss = { confirmClearAll = false }
        )
    }

    if (confirmSignOut) {
        ConfirmDialog(
            title = "Sign out",
            message = "Sign out of ${userEmail ?: "your Google account"}? Your data remains safely backed up in the cloud.",
            confirmLabel = "Sign out",
            destructive = true,
            onConfirm = onSignOut,
            onDismiss = { confirmSignOut = false }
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
                text = "More",
                color = colors.text,
                fontFamily = OutfitDisplay,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(14.dp))
            LuminousHeroCard(contentPadding = 18.dp) {
                Text(
                    text = "CLOUD SYNCED LEDGER",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = userEmail ?: "Signed in with Google",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontFamily = OutfitDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "${state.transactions.size} transactions · ${state.accounts.size} accounts · ${state.categories.size} categories",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            SectionTitle(title = "Manage")
            ExpenseCard(contentPadding = 14.dp) {
                SettingsRow(
                    iconKey = "pricetags-outline",
                    color = parseHexColor("#F97316"),
                    label = "Categories & sub-categories",
                    value = state.categories.size.toString(),
                    onClick = onOpenCategories,
                    testTag = "more_categories_row"
                )
                SettingsRow(
                    iconKey = "wallet-outline",
                    color = parseHexColor("#3B82F6"),
                    label = "Accounts",
                    value = state.accounts.size.toString(),
                    onClick = onOpenAccounts,
                    testTag = "more_accounts_row"
                )
                SettingsRow(
                    iconKey = "speedometer-outline",
                    color = parseHexColor("#8B5CF6"),
                    label = "Monthly budgets",
                    value = state.budgets.size.toString(),
                    onClick = onOpenBudgets,
                    testTag = "more_budgets_row"
                )
                SettingsRow(
                    iconKey = "refresh-outline",
                    color = parseHexColor("#06B6D4"),
                    label = "Recurring transactions",
                    value = "${state.activeRecurringCount} active",
                    onClick = onOpenRecurring,
                    testTag = "more_recurring_row"
                )
                SettingsRow(
                    iconKey = "people",
                    color = parseHexColor("#14B8A6"),
                    label = "Payers, Payees & Employer",
                    value = state.partyBalances.size.toString(),
                    showDivider = false,
                    onClick = onOpenParties,
                    testTag = "more_parties_row"
                )
            }
        }

        item {
            SectionTitle(title = "Preferences")
            ExpenseCard {
                Text(
                    text = "CURRENCY",
                    color = colors.sub,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Formatters.CURRENCIES.forEach { curr ->
                        ExpenseChip(
                            label = "${curr.symbol}  ${curr.name}",
                            selected = state.settings.currency == curr.symbol,
                            small = true,
                            onClick = { onSelectCurrency(curr.symbol) }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "APPEARANCE",
                    color = colors.sub,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("system", "System", Icons.Rounded.SettingsSuggest),
                        Triple("light", "Light", Icons.Rounded.AutoAwesome),
                        Triple("dark", "Dark", Icons.Rounded.DarkMode)
                    ).forEach { (key, label, icon) ->
                        ExpenseChip(
                            label = label,
                            iconVector = icon,
                            selected = state.settings.theme == key,
                            small = true,
                            onClick = { onSelectTheme(key) }
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(title = "Data")
            ExpenseCard(contentPadding = 14.dp) {
                SettingsRow(
                    iconKey = "download",
                    color = colors.primary,
                    label = "Export all transactions (CSV)",
                    onClick = {
                        val csv = ReportEngine.toCsv(state, state.transactions)
                        val ok = Formatters.shareCsv(context, "expense_manager_all", csv)
                        if (!ok) onToast("Unable to open CSV share sheet")
                    },
                    testTag = "more_export_csv_row"
                )
                SettingsRow(
                    iconKey = "cloud-download-outline",
                    color = parseHexColor("#06B6D4"),
                    label = "Load sample data",
                    onClick = { confirmLoadSample = true },
                    testTag = "more_load_sample_row"
                )
                SettingsRow(
                    iconKey = "trash-outline",
                    color = colors.expense,
                    label = "Clear all transactions",
                    showDivider = false,
                    onClick = { confirmClearAll = true },
                    testTag = "more_clear_all_row"
                )
            }
        }

        item {
            SectionTitle(title = "Cloud account")
            ExpenseCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = userEmail ?: "Signed in with Google",
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    ExpenseButton(
                        title = "Sign out",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        kind = ExpenseButtonKind.Danger,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "sign_out_button",
                        onClick = { confirmSignOut = true }
                    )
                }
            }
        }

        item {
            Text(
                text = "${state.transactions.size} transactions synced privately in the cloud",
                color = colors.sub,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            )
        }
    }
}
