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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseAppState
import com.example.data.model.ReportConfig
import com.example.data.util.Formatters
import com.example.data.util.IconRegistry
import com.example.data.util.ReportEngine
import com.example.ui.components.CategoryMultiSheet
import com.example.ui.components.DatePickerSheet
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseBottomSheet
import com.example.ui.components.ExpenseButton
import com.example.ui.components.ExpenseButtonKind
import com.example.ui.components.ExpenseCard
import com.example.ui.components.ExpenseChip
import com.example.ui.components.FieldLabel
import com.example.ui.components.IconBadge
import com.example.ui.components.MultiSelectOption
import com.example.ui.components.MultiSelectSheet
import com.example.ui.components.ProgressBar
import com.example.ui.components.SegmentBar
import com.example.ui.components.SegmentPart
import com.example.ui.components.TransactionRow
import com.example.ui.components.VBarChart
import com.example.ui.components.VBarEntry
import com.example.ui.theme.ExpenseTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.parseHexColor
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportDetailScreen(
    state: ExpenseAppState,
    initialConfig: ReportConfig,
    initialSavedId: String?,
    startBuilderOpen: Boolean,
    busy: Boolean,
    onSaveReport: (String, ReportConfig, String?, (String) -> Unit) -> Unit,
    onEditTransaction: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val context = LocalContext.current
    val currency = state.settings.currency

    var config by remember(initialConfig) { mutableStateOf(initialConfig) }
    var savedId by remember(initialSavedId) { mutableStateOf(initialSavedId) }
    var builderOpen by remember(startBuilderOpen) { mutableStateOf(startBuilderOpen) }
    var activePicker by remember { mutableStateOf<String?>(null) }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var visibleTxLimit by remember { mutableIntStateOf(10) }

    var showSaveSheet by remember { mutableStateOf(false) }
    var saveName by remember(initialConfig) {
        mutableStateOf(if (initialConfig.title == "Custom report") "" else initialConfig.title)
    }
    var minAmtText by remember(initialConfig) { mutableStateOf(initialConfig.minAmount?.toString().orEmpty()) }
    var maxAmtText by remember(initialConfig) { mutableStateOf(initialConfig.maxAmount?.toString().orEmpty()) }

    val result = remember(state, config) { ReportEngine.runReport(state, config) }
    val (fromIso, toIso) = remember(config.period, config.fromDate, config.toDate) {
        ReportEngine.resolvePeriod(config.period, config.fromDate, config.toDate)
    }
    val filterCount = remember(config) { ReportEngine.activeFilterCount(config) }
    val bothTypes = config.types.size == 2
    val totalGroupValue = remember(result) { result.groups.sumOf { it.value } }

    fun exportCsv() {
        val csv = ReportEngine.toCsv(state, result.txs)
        val ok = Formatters.shareCsv(context, config.title.replace(Regex("\\s+"), "_"), csv)
        if (!ok) onToast("Unable to open CSV share sheet")
    }

    // Filter sheets
    when (activePicker) {
        "cats" -> CategoryMultiSheet(
            categories = state.categories,
            types = config.types,
            selectedCategoryIds = config.categoryIds,
            selectedSubIds = config.subIds,
            onChange = { cats, subs -> config = config.copy(categoryIds = cats, subIds = subs) },
            onDismiss = { activePicker = null }
        )
        "accounts" -> MultiSelectSheet(
            title = "Accounts",
            options = state.accounts.map { MultiSelectOption(it.id, it.name, it.color) },
            selected = config.accountIds,
            onChange = { config = config.copy(accountIds = it) },
            onDismiss = { activePicker = null }
        )
        "payers" -> MultiSelectSheet(
            title = "Payers",
            options = state.payers.map { MultiSelectOption(it, it) },
            selected = config.payers,
            onChange = { config = config.copy(payers = it) },
            onDismiss = { activePicker = null }
        )
        "payees" -> MultiSelectSheet(
            title = "Payees",
            options = state.payees.map { MultiSelectOption(it, it) },
            selected = config.payees,
            onChange = { config = config.copy(payees = it) },
            onDismiss = { activePicker = null }
        )
        "from" -> DatePickerSheet(
            title = "From date",
            value = fromIso,
            onSelect = { d ->
                val adjustedTo = if (!config.toDate.isNullOrBlank() && config.toDate!! < d) d else config.toDate
                config = config.copy(fromDate = d, toDate = adjustedTo)
            },
            onDismiss = { activePicker = null }
        )
        "to" -> DatePickerSheet(
            title = "To date",
            value = toIso,
            onSelect = { d ->
                val adjustedFrom = if (!config.fromDate.isNullOrBlank() && config.fromDate!! > d) d else config.fromDate
                config = config.copy(toDate = d, fromDate = adjustedFrom)
            },
            onDismiss = { activePicker = null }
        )
    }

    if (showSaveSheet) {
        ExpenseBottomSheet(
            title = if (savedId != null) "Update saved report" else "Save this report",
            onDismiss = { showSaveSheet = false },
            footer = {
                ExpenseButton(
                    title = if (savedId != null) "Update report" else "Save report",
                    icon = Icons.Rounded.Bookmark,
                    enabled = saveName.trim().isNotEmpty() && !busy,
                    loading = busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val trimmed = saveName.trim()
                        val updatedConfig = config.copy(title = trimmed)
                        onSaveReport(trimmed, updatedConfig, savedId) { newId ->
                            savedId = newId
                            config = updatedConfig
                            showSaveSheet = false
                        }
                    }
                )
            }
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Saved reports appear on the Reports tab with all your filters preserved.",
                    color = colors.sub,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    placeholder = { Text("Report name", color = colors.sub) },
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
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = config.title,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = ::exportCsv) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export CSV", tint = colors.text)
                    }
                    IconButton(onClick = { showSaveSheet = true }) {
                        Icon(
                            imageVector = if (savedId != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save report",
                            tint = colors.primary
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 50.dp)
        ) {
            // Period Chips + Custom Date Range + Customize Builder + Summary Card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportEngine.PERIODS.forEach { p ->
                        ExpenseChip(
                            label = p.label,
                            selected = config.period == p.key,
                            small = true,
                            onClick = {
                                if (p.key == "custom") {
                                    val (baseFrom, baseTo) = ReportEngine.resolvePeriod(
                                        if (config.period == "custom") "month" else config.period,
                                        null, null
                                    )
                                    val today = Formatters.todayIso()
                                    config = config.copy(
                                        period = "custom",
                                        fromDate = config.fromDate ?: baseFrom,
                                        toDate = config.toDate ?: minOf(baseTo, today)
                                    )
                                } else {
                                    config = config.copy(period = p.key)
                                }
                            }
                        )
                    }
                }

                if (config.period == "custom") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DateBox("From", Formatters.shortDate(fromIso), { activePicker = "from" }, Modifier.weight(1f))
                        DateBox("To", Formatters.shortDate(toIso), { activePicker = "to" }, Modifier.weight(1f))
                    }
                }

                // Customize Toggle Header
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.card)
                        .border(0.5.dp, colors.border, RoundedCornerShape(16.dp))
                        .clickable { builderOpen = !builderOpen }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Customize report",
                        color = colors.text,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = buildString {
                            append("by ${config.groupBy}")
                            if (filterCount > 0) append(" · $filterCount filter${if (filterCount > 1) "s" else ""}")
                        },
                        color = colors.sub,
                        fontSize = 12.5.sp
                    )
                    Icon(
                        imageVector = if (builderOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.sub
                    )
                }

                AnimatedVisibility(visible = builderOpen) {
                    ExpenseCard(modifier = Modifier.padding(top = 10.dp)) {
                        FieldLabel("Group by", modifier = Modifier.padding(top = 0.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportEngine.GROUPS.forEach { g ->
                                ExpenseChip(
                                    label = g.label,
                                    iconKey = g.icon,
                                    selected = config.groupBy == g.key,
                                    small = true,
                                    onClick = {
                                        val nextSort = when {
                                            ReportEngine.isChronologicalGroup(g.key) -> "date"
                                            config.sort == "date" -> "value"
                                            else -> config.sort
                                        }
                                        config = config.copy(groupBy = g.key, sort = nextSort)
                                    }
                                )
                            }
                        }

                        FieldLabel("Transaction type")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpenseChip(
                                label = "Expenses",
                                accentColor = colors.expense,
                                selected = "expense" in config.types,
                                small = true,
                                onClick = {
                                    val has = "expense" in config.types
                                    if (!(has && config.types.size == 1)) {
                                        config = config.copy(types = if (has) config.types - "expense" else config.types + "expense")
                                    }
                                }
                            )
                            ExpenseChip(
                                label = "Income",
                                accentColor = colors.income,
                                selected = "income" in config.types,
                                small = true,
                                onClick = {
                                    val has = "income" in config.types
                                    if (!(has && config.types.size == 1)) {
                                        config = config.copy(types = if (has) config.types - "income" else config.types + "income")
                                    }
                                }
                            )
                        }

                        FieldLabel("Measure")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("sum" to "Total", "count" to "Count", "average" to "Average").forEach { (k, lbl) ->
                                ExpenseChip(
                                    label = lbl,
                                    selected = config.metric == k,
                                    small = true,
                                    onClick = { config = config.copy(metric = k) }
                                )
                            }
                        }

                        FieldLabel("Sort")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "value" to "Highest first",
                                "name" to "A → Z",
                                "date" to if (ReportEngine.isChronologicalGroup(config.groupBy)) "Chronological" else "Key order"
                            ).forEach { (k, lbl) ->
                                ExpenseChip(
                                    label = lbl,
                                    selected = config.sort == k,
                                    small = true,
                                    onClick = { config = config.copy(sort = k) }
                                )
                            }
                        }

                        FieldLabel("Filters")
                        val catCount = config.categoryIds.size + config.subIds.size
                        val accNames = config.accountIds.mapNotNull { state.accountById(it)?.name }
                        FilterPickerRow(
                            iconKey = "pricetags-outline",
                            label = "Category",
                            value = if (catCount > 0) "$catCount selected" else "All",
                            active = catCount > 0,
                            onClick = { activePicker = "cats" }
                        )
                        FilterPickerRow(
                            iconKey = "wallet-outline",
                            label = "Account",
                            value = summarizeSelection(accNames, "All"),
                            active = config.accountIds.isNotEmpty(),
                            onClick = { activePicker = "accounts" }
                        )
                        FilterPickerRow(
                            iconKey = "person-outline",
                            label = "Payer",
                            value = summarizeSelection(config.payers, "Anyone"),
                            active = config.payers.isNotEmpty(),
                            onClick = { activePicker = "payers" }
                        )
                        FilterPickerRow(
                            iconKey = "storefront",
                            label = "Payee",
                            value = summarizeSelection(config.payees, "Anyone"),
                            active = config.payees.isNotEmpty(),
                            onClick = { activePicker = "payees" }
                        )

                        FieldLabel("Amount range")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = minAmtText,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' }
                                    minAmtText = clean
                                    config = config.copy(minAmount = clean.toDoubleOrNull())
                                },
                                placeholder = { Text("Min", color = colors.sub) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.bg,
                                    unfocusedContainerColor = colors.bg,
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.border,
                                    focusedTextColor = colors.text,
                                    unfocusedTextColor = colors.text
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxAmtText,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isDigit() || it == '.' }
                                    maxAmtText = clean
                                    config = config.copy(maxAmount = clean.toDoubleOrNull())
                                },
                                placeholder = { Text("Max", color = colors.sub) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.bg,
                                    unfocusedContainerColor = colors.bg,
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.border,
                                    focusedTextColor = colors.text,
                                    unfocusedTextColor = colors.text
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FieldLabel("Keyword (note, payee, payer…)")
                        OutlinedTextField(
                            value = config.keyword,
                            onValueChange = { config = config.copy(keyword = it) },
                            placeholder = { Text("e.g. groceries", color = colors.sub) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.bg,
                                unfocusedContainerColor = colors.bg,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.text,
                                unfocusedTextColor = colors.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExpenseButton(
                                title = "Reset filters",
                                kind = ExpenseButtonKind.Soft,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    minAmtText = ""
                                    maxAmtText = ""
                                    config = config.copy(
                                        types = listOf("expense", "income"),
                                        categoryIds = emptyList(),
                                        subIds = emptyList(),
                                        accountIds = emptyList(),
                                        payers = emptyList(),
                                        payees = emptyList(),
                                        minAmount = null,
                                        maxAmount = null,
                                        keyword = ""
                                    )
                                }
                            )
                            ExpenseButton(
                                title = "Save report",
                                icon = Icons.Rounded.BookmarkBorder,
                                modifier = Modifier.weight(1f),
                                onClick = { showSaveSheet = true }
                            )
                        }
                    }
                }

                // Summary & Chart Card
                Spacer(Modifier.height(14.dp))
                ExpenseCard {
                    Text(
                        text = "${ReportEngine.periodLabel(config)} · ${result.count} transaction${if (result.count == 1) "" else "s"}",
                        color = colors.sub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if ("income" in config.types) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Income", color = colors.sub, fontSize = 12.sp)
                                Text(
                                    text = Formatters.formatMoney(result.income, currency, 0),
                                    color = colors.income,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if ("expense" in config.types) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Expense", color = colors.sub, fontSize = 12.sp)
                                Text(
                                    text = Formatters.formatMoney(result.expense, currency, 0),
                                    color = colors.expense,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (bothTypes) "Net" else "Average", color = colors.sub, fontSize = 12.sp)
                            val valColor = if (bothTypes) {
                                if (result.net >= 0) colors.income else colors.expense
                            } else colors.text
                            Text(
                                text = Formatters.formatMoney(if (bothTypes) result.net else result.average, currency, 0),
                                color = valColor,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (result.excludedEmployerLiability > 0.005 && "income" in config.types) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.warn.copy(alpha = 0.12f))
                                .border(1.dp, colors.warn.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Excludes ${Formatters.formatMoney(result.excludedEmployerLiability, currency, 0)} excess employer debt (liability)",
                                color = colors.text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (result.groups.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        if (ReportEngine.isChronologicalGroup(config.groupBy)) {
                            val chartData = result.groups
                                .sortedBy { it.sortKey }
                                .takeLast(31)
                                .map { g ->
                                    VBarEntry(
                                        label = ReportEngine.shortBarLabel(g, config.groupBy),
                                        income = g.income,
                                        expense = g.expense,
                                        single = g.value,
                                        color = colors.primary
                                    )
                                }
                            VBarChart(
                                data = chartData,
                                currency = currency,
                                showIncome = "income" in config.types,
                                showExpense = "expense" in config.types,
                                singleMetric = config.metric != "sum"
                            )
                        } else {
                            SegmentBar(
                                parts = result.groups.take(12).map { g ->
                                    SegmentPart(g.value, parseHexColor(g.color, colors.primary))
                                }
                            )
                        }
                    }
                }

                // Breakdown Header
                val groupTitle = ReportEngine.GROUPS.firstOrNull { it.key == config.groupBy }?.label ?: "Group"
                Row(
                    modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$groupTitle breakdown",
                        color = colors.text,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "(${result.groups.size})",
                        color = colors.sub,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            if (result.groups.isEmpty()) {
                item {
                    EmptyStateBox(
                        iconKey = "stats-chart",
                        title = "No data for these filters",
                        subtitle = "Try widening the period or clearing some filters."
                    )
                }
            } else {
                items(result.groups, key = { it.key }) { group ->
                    val isExpanded = expandedKey == group.key
                    val groupColor = parseHexColor(group.color, colors.primary)
                    val pct = if (config.metric == "sum" && totalGroupValue > 0.0) {
                        ((group.value / totalGroupValue) * 100.0).roundToInt()
                    } else null
                    val showDual = config.metric == "sum" && bothTypes

                    ExpenseCard(
                        modifier = Modifier.padding(bottom = 10.dp),
                        contentPadding = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedKey = if (isExpanded) null else group.key
                                    visibleTxLimit = 10
                                }
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!group.icon.isNullOrBlank()) {
                                    IconBadge(iconKey = group.icon, color = groupColor, size = 38.dp)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(groupColor.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = group.label.trim().take(1).uppercase(),
                                            color = groupColor,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.label,
                                        color = colors.text,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            if (!group.sublabel.isNullOrBlank()) append("${group.sublabel} · ")
                                            append("${group.count} txn${if (group.count == 1) "" else "s"}")
                                            if (pct != null) append(" · $pct%")
                                        },
                                        color = colors.sub,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (showDual) {
                                        Text(
                                            text = "+${Formatters.formatMoney(group.income, currency, 0)}",
                                            color = colors.income,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = "-${Formatters.formatMoney(group.expense, currency, 0)}",
                                            color = colors.expense,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    } else {
                                        val amtColor = when {
                                            config.metric != "sum" -> colors.text
                                            "expense" in config.types -> colors.expense
                                            else -> colors.income
                                        }
                                        Text(
                                            text = if (config.metric == "count") "${group.count}"
                                            else Formatters.formatMoney(group.value, currency, 0),
                                            color = amtColor,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.sub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            if (showDual) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ProgressBar(value = group.income, max = result.max, color = colors.income, height = 5.dp)
                                    ProgressBar(value = group.expense, max = result.max, color = colors.expense, height = 5.dp)
                                }
                            } else {
                                ProgressBar(
                                    value = if (config.metric == "sum") max(group.income, group.expense) else group.value,
                                    max = result.max,
                                    color = groupColor,
                                    height = 7.dp
                                )
                            }
                        }

                        if (isExpanded) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                val shown = group.txs.take(visibleTxLimit)
                                shown.forEachIndexed { idx, tx ->
                                    TransactionRow(
                                        tx = tx,
                                        state = state,
                                        showDate = true,
                                        showDivider = idx < shown.lastIndex,
                                        onClick = { onEditTransaction(tx.id) }
                                    )
                                }
                                if (group.txs.size > visibleTxLimit) {
                                    Text(
                                        text = "Show more (${group.txs.size - visibleTxLimit})",
                                        color = colors.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { visibleTxLimit += 20 }
                                            .padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (result.count > 0) {
                item {
                    Spacer(Modifier.height(8.dp))
                    ExpenseButton(
                        title = "Export transactions as CSV",
                        icon = Icons.Rounded.Download,
                        kind = ExpenseButtonKind.Soft,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = ::exportCsv
                    )
                }
            }
        }
    }
}

@Composable
private fun DateBox(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ExpenseTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(label.uppercase(), color = colors.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = colors.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun FilterPickerRow(
    iconKey: String,
    label: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = ExpenseTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = IconRegistry.resolve(iconKey),
                contentDescription = null,
                tint = if (active) colors.primary else colors.sub,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = colors.text,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.width(88.dp)
            )
            Text(
                text = value,
                color = if (active) colors.primary else colors.sub,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.sub,
                modifier = Modifier.size(16.dp)
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
    }
}

private fun summarizeSelection(values: List<String>, emptyLabel: String): String = when {
    values.isEmpty() -> emptyLabel
    values.size <= 2 -> values.joinToString(", ")
    else -> "${values.size} selected"
}
