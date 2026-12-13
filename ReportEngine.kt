package com.example.data.util

import com.example.data.model.ExpenseAppState
import com.example.data.model.GroupOption
import com.example.data.model.PeriodOption
import com.example.data.model.ReportConfig
import com.example.data.model.ReportGroup
import com.example.data.model.ReportResult
import com.example.data.model.StandardReportPreset
import com.example.data.model.Transaction
import com.example.ui.theme.ChartPaletteHex
import java.util.Calendar
import kotlin.math.max

object ReportEngine {
    val PERIODS = listOf(
        PeriodOption("today", "Today"),
        PeriodOption("week", "This week"),
        PeriodOption("month", "This month"),
        PeriodOption("lastMonth", "Last month"),
        PeriodOption("last3", "Last 3 months"),
        PeriodOption("year", "This year"),
        PeriodOption("lastYear", "Last year"),
        PeriodOption("all", "All time"),
        PeriodOption("custom", "Custom range")
    )

    val GROUPS = listOf(
        GroupOption("category", "Category", "pricetags-outline"),
        GroupOption("subcategory", "Sub-category", "layers-outline"),
        GroupOption("payer", "Payer", "person-outline"),
        GroupOption("payee", "Payee", "storefront"),
        GroupOption("account", "Account", "wallet-outline"),
        GroupOption("month", "Month", "calendar-outline"),
        GroupOption("day", "Day", "time-outline"),
        GroupOption("weekday", "Weekday", "calendar")
    )

    val STANDARD_REPORTS = listOf(
        StandardReportPreset(
            "Income vs Expense", "Monthly summary of this year", "stats-chart", "#0E8F6E",
            ReportConfig(title = "Income vs Expense", period = "year", groupBy = "month", sort = "date")
        ),
        StandardReportPreset(
            "Expenses by category", "This month", "pie-chart", "#F97316",
            ReportConfig(title = "Expenses by category", types = listOf("expense"), groupBy = "category")
        ),
        StandardReportPreset(
            "Expenses by sub-category", "This month", "layers-outline", "#8B5CF6",
            ReportConfig(title = "Expenses by sub-category", types = listOf("expense"), groupBy = "subcategory")
        ),
        StandardReportPreset(
            "Income by category", "This year", "trending-up", "#16A34A",
            ReportConfig(title = "Income by category", types = listOf("income"), groupBy = "category", period = "year")
        ),
        StandardReportPreset(
            "Income by sub-category", "This year", "layers-outline", "#059669",
            ReportConfig(title = "Income by sub-category", types = listOf("income"), groupBy = "subcategory", period = "year")
        ),
        StandardReportPreset(
            "Payer report", "Who paid / who sent the money", "person-outline", "#3B82F6",
            ReportConfig(title = "Payer report", groupBy = "payer", period = "last3")
        ),
        StandardReportPreset(
            "Payee report", "Where the money went / who received it", "storefront", "#EC4899",
            ReportConfig(title = "Payee report", groupBy = "payee", period = "last3")
        ),
        StandardReportPreset(
            "Expenses by payee", "Top merchants & people paid", "cart", "#EF4444",
            ReportConfig(title = "Expenses by payee", types = listOf("expense"), groupBy = "payee", period = "last3")
        ),
        StandardReportPreset(
            "Income by payer", "Top income sources", "cash", "#22C55E",
            ReportConfig(title = "Income by payer", types = listOf("income"), groupBy = "payer", period = "last3")
        ),
        StandardReportPreset(
            "Account report", "Flow through each account", "wallet-outline", "#06B6D4",
            ReportConfig(title = "Account report", groupBy = "account", period = "month")
        ),
        StandardReportPreset(
            "Daily spending", "Day-by-day this month", "calendar-outline", "#EAB308",
            ReportConfig(title = "Daily spending", types = listOf("expense"), groupBy = "day", sort = "date")
        ),
        StandardReportPreset(
            "Weekday pattern", "Which days you spend most", "calendar", "#6366F1",
            ReportConfig(title = "Weekday pattern", types = listOf("expense"), groupBy = "weekday", period = "last3", sort = "date")
        )
    )

    fun isChronologicalGroup(groupBy: String): Boolean =
        groupBy == "month" || groupBy == "day" || groupBy == "weekday"

    fun resolvePeriod(period: String, fromDate: String?, toDate: String?): Pair<String, String> {
        val now = Calendar.getInstance()
        val today = Formatters.todayIso()
        val y = now.get(Calendar.YEAR)
        val m0 = now.get(Calendar.MONTH)
        return when (period) {
            "today" -> today to today
            "week" -> {
                val start = Formatters.addDays(today, -Formatters.weekdayIndex(today))
                start to Formatters.addDays(start, 6)
            }
            "month" -> {
                val endDay = Formatters.daysInMonth(y, m0 + 1)
                Formatters.toIso(y, m0 + 1, 1) to Formatters.toIso(y, m0 + 1, endDay)
            }
            "lastMonth" -> {
                val startCal = Calendar.getInstance().apply { clear(); set(y, m0 - 1, 1) }
                val sy = startCal.get(Calendar.YEAR)
                val sm1 = startCal.get(Calendar.MONTH) + 1
                Formatters.toIso(sy, sm1, 1) to Formatters.toIso(sy, sm1, Formatters.daysInMonth(sy, sm1))
            }
            "last3" -> {
                val startCal = Calendar.getInstance().apply { clear(); set(y, m0 - 2, 1) }
                val endDay = Formatters.daysInMonth(y, m0 + 1)
                Formatters.toIso(startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH) + 1, 1) to Formatters.toIso(y, m0 + 1, endDay)
            }
            "year" -> "$y-01-01" to "$y-12-31"
            "lastYear" -> "${y - 1}-01-01" to "${y - 1}-12-31"
            "custom" -> (fromDate ?: "0000-01-01") to (toDate ?: "9999-12-31")
            else -> "0000-01-01" to "9999-12-31"
        }
    }

    fun periodLabel(config: ReportConfig): String {
        if (config.period == "custom") {
            return if (!config.fromDate.isNullOrBlank() && !config.toDate.isNullOrBlank()) {
                "${Formatters.shortDate(config.fromDate)} – ${Formatters.shortDate(config.toDate)}"
            } else {
                "Custom range"
            }
        }
        return PERIODS.firstOrNull { it.key == config.period }?.label ?: ""
    }

    fun activeFilterCount(config: ReportConfig): Int {
        var count = 0
        if (config.types.size < 2) count++
        if (config.categoryIds.isNotEmpty() || config.subIds.isNotEmpty()) count++
        if (config.accountIds.isNotEmpty()) count++
        if (config.payers.isNotEmpty()) count++
        if (config.payees.isNotEmpty()) count++
        if (config.minAmount != null || config.maxAmount != null) count++
        if (config.keyword.isNotBlank()) count++
        return count
    }

    fun filterTransactions(state: ExpenseAppState, config: ReportConfig): List<Transaction> {
        val (from, to) = resolvePeriod(config.period, config.fromDate, config.toDate)
        val kw = config.keyword.trim().lowercase()
        val hasCatFilter = config.categoryIds.isNotEmpty() || config.subIds.isNotEmpty()
        return state.transactions.filter { tx ->
            if (tx.type == "transfer") return@filter false
            if (tx.type !in config.types) return@filter false
            if (tx.date < from || tx.date > to) return@filter false
            if (hasCatFilter) {
                val splits = tx.effectiveSplits()
                val catHit = splits.any { it.categoryId in config.categoryIds }
                val subHit = splits.any { it.subCategoryId != null && it.subCategoryId in config.subIds }
                if (!catHit && !subHit) return@filter false
            }
            if (config.accountIds.isNotEmpty() && tx.accountId !in config.accountIds) return@filter false
            if (config.payers.isNotEmpty() && tx.payer !in config.payers) return@filter false
            if (config.payees.isNotEmpty() && tx.payee !in config.payees) return@filter false
            if (config.minAmount != null && tx.amount < config.minAmount) return@filter false
            if (config.maxAmount != null && tx.amount > config.maxAmount) return@filter false
            if (kw.isNotEmpty()) {
                val catText = tx.effectiveSplits().joinToString(" ") { sp ->
                    val cat = state.categoryById(sp.categoryId)
                    val sub = state.subCategoryName(sp.categoryId, sp.subCategoryId)
                    "${cat?.name.orEmpty()} $sub"
                }
                val haystack = "${tx.note} ${tx.payer} ${tx.payee} $catText".lowercase()
                if (!haystack.contains(kw)) return@filter false
            }
            true
        }
    }

    private data class GroupMeta(
        val key: String,
        val label: String,
        val sublabel: String? = null,
        val color: String? = null,
        val icon: String? = null
    )

    private fun resolveGroupMeta(tx: Transaction, groupBy: String, state: ExpenseAppState): GroupMeta {
        val cat = state.categoryById(tx.categoryId)
        val acc = state.accountById(tx.accountId)
        return when (groupBy) {
            "category" -> GroupMeta(
                key = cat?.id ?: "none",
                label = cat?.name ?: "Uncategorized",
                color = cat?.color,
                icon = cat?.icon
            )
            "subcategory" -> {
                val sub = cat?.subs?.firstOrNull { it.id == tx.subCategoryId }
                GroupMeta(
                    key = "${cat?.id ?: "none"}|${sub?.id.orEmpty()}",
                    label = sub?.name ?: "(No sub-category)",
                    sublabel = cat?.name ?: "Uncategorized",
                    color = cat?.color,
                    icon = cat?.icon
                )
            }
            "payer" -> GroupMeta(
                key = tx.payer.ifBlank { "—" },
                label = tx.payer.ifBlank { "Unspecified" }
            )
            "payee" -> GroupMeta(
                key = tx.payee.ifBlank { "—" },
                label = tx.payee.ifBlank { "Unspecified" }
            )
            "account" -> GroupMeta(
                key = acc?.id ?: "none",
                label = acc?.name ?: "Unknown",
                color = acc?.color
            )
            "month" -> {
                val ym = tx.date.take(7)
                GroupMeta(key = ym, label = Formatters.monthLabel(ym))
            }
            "day" -> GroupMeta(key = tx.date, label = Formatters.shortDate(tx.date))
            "weekday" -> {
                val idx = Formatters.weekdayIndex(tx.date)
                GroupMeta(key = idx.toString(), label = Formatters.WEEKDAYS_LONG[idx])
            }
            else -> GroupMeta(key = "other", label = "Other")
        }
    }

    private class MutableGroup(
        val key: String,
        val label: String,
        val sublabel: String?,
        var color: String,
        val icon: String?,
        var income: Double = 0.0,
        var expense: Double = 0.0,
        var count: Int = 0,
        val txs: MutableList<Transaction> = mutableListOf()
    )

    fun runReport(state: ExpenseAppState, config: ReportConfig): ReportResult {
        val filtered = filterTransactions(state, config)
        val map = linkedMapOf<String, MutableGroup>()
        var totalIncome = 0.0
        var totalExpense = 0.0
        var totalExcludedLiability = 0.0

        val hasCatFilter = config.categoryIds.isNotEmpty() || config.subIds.isNotEmpty()

        for (tx in filtered) {
            // For income transactions, exclude any excess Employer debt/liability so true earned income is accurate
            val incomeRatio = if (tx.type == "income" && tx.amount > 0.0) {
                (state.trueIncomeFor(tx) / tx.amount).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            if (tx.type == "income") {
                totalExcludedLiability += state.employerLiabilityFor(tx)
            }

            if (tx.hasCategorySplits() && (config.groupBy == "category" || config.groupBy == "subcategory")) {
                val matchingSplits = if (hasCatFilter) {
                    tx.effectiveSplits().filter { sp ->
                        (sp.categoryId in config.categoryIds) ||
                            (sp.subCategoryId != null && sp.subCategoryId in config.subIds)
                    }
                } else {
                    tx.effectiveSplits()
                }
                val txSum = matchingSplits.sumOf { sp ->
                    if (tx.type == "income") sp.amount * incomeRatio else sp.amount
                }
                if (tx.type == "income") totalIncome += txSum else totalExpense += txSum

                for (sp in matchingSplits) {
                    val splitVal = if (tx.type == "income") sp.amount * incomeRatio else sp.amount
                    val cat = state.categoryById(sp.categoryId)
                    val meta = if (config.groupBy == "category") {
                        GroupMeta(
                            key = cat?.id ?: "none",
                            label = cat?.name ?: "Uncategorized",
                            color = cat?.color,
                            icon = cat?.icon
                        )
                    } else {
                        val sub = cat?.subs?.firstOrNull { it.id == sp.subCategoryId }
                        GroupMeta(
                            key = "${cat?.id ?: "none"}|${sub?.id.orEmpty()}",
                            label = sub?.name ?: "(No sub-category)",
                            sublabel = cat?.name ?: "Uncategorized",
                            color = cat?.color,
                            icon = cat?.icon
                        )
                    }
                    val bucket = map.getOrPut(meta.key) {
                        MutableGroup(
                            key = meta.key,
                            label = meta.label,
                            sublabel = meta.sublabel,
                            color = meta.color.orEmpty(),
                            icon = meta.icon
                        )
                    }
                    if (tx.type == "income") bucket.income += splitVal else bucket.expense += splitVal
                    bucket.count++
                    if (bucket.txs.none { it.id == tx.id }) {
                        bucket.txs.add(tx)
                    }
                }
            } else {
                val rawAmount = if (tx.hasCategorySplits() && hasCatFilter) {
                    tx.effectiveSplits()
                        .filter { sp ->
                            (sp.categoryId in config.categoryIds) ||
                                (sp.subCategoryId != null && sp.subCategoryId in config.subIds)
                        }
                        .sumOf { it.amount }
                } else {
                    tx.amount
                }
                val effectiveAmount = if (tx.type == "income") rawAmount * incomeRatio else rawAmount
                if (tx.type == "income") totalIncome += effectiveAmount else totalExpense += effectiveAmount
                val meta = resolveGroupMeta(tx, config.groupBy, state)
                val bucket = map.getOrPut(meta.key) {
                    MutableGroup(
                        key = meta.key,
                        label = meta.label,
                        sublabel = meta.sublabel,
                        color = meta.color.orEmpty(),
                        icon = meta.icon
                    )
                }
                if (tx.type == "income") bucket.income += effectiveAmount else bucket.expense += effectiveAmount
                bucket.count++
                bucket.txs.add(tx)
            }
        }

        val groups = map.values.map { b ->
            b.txs.sortWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.sortTimestampMillis })
            val combined = b.income + b.expense
            val value = when (config.metric) {
                "count" -> b.count.toDouble()
                "average" -> combined / max(1, b.count)
                else -> combined
            }
            ReportGroup(
                key = b.key,
                label = b.label,
                sublabel = b.sublabel,
                color = b.color,
                icon = b.icon,
                income = b.income,
                expense = b.expense,
                count = b.count,
                value = value,
                sortKey = b.key,
                txs = b.txs.toList()
            )
        }.toMutableList()

        val effectiveSort = if (config.sort == "date" && !isChronologicalGroup(config.groupBy)) "value" else config.sort
        when (effectiveSort) {
            "value" -> groups.sortByDescending { it.value }
            "name" -> groups.sortBy { it.label.lowercase() }
            else -> groups.sortBy { it.sortKey }
        }

        val colored = groups.mapIndexed { idx, g ->
            if (g.color.isBlank()) g.copy(color = ChartPaletteHex[idx % ChartPaletteHex.size]) else g
        }

        val maxVal = max(
            1.0,
            colored.maxOfOrNull { g ->
                if (config.metric == "sum") max(g.income, g.expense) else g.value
            } ?: 1.0
        )

        val avg = if (filtered.isNotEmpty()) (totalIncome + totalExpense) / filtered.size else 0.0
        return ReportResult(
            groups = colored,
            income = totalIncome,
            expense = totalExpense,
            net = totalIncome - totalExpense,
            count = filtered.size,
            average = avg,
            txs = filtered,
            max = maxVal,
            excludedEmployerLiability = totalExcludedLiability
        )
    }

    fun toCsv(state: ExpenseAppState, transactions: List<Transaction>): String {
        fun escape(v: String): String {
            return if (v.contains(',') || v.contains('"') || v.contains('\n')) {
                "\"${v.replace("\"", "\"\"")}\""
            } else {
                v
            }
        }
        val rows = mutableListOf(
            listOf("Date", "Type", "Amount", "Category", "Sub-category", "Account", "Payer", "Payee", "Note")
        )
        val sorted = transactions.sortedByDescending { it.date }
        for (tx in sorted) {
            val catLabel = if (tx.hasCategorySplits()) {
                tx.splits.joinToString(" + ") { sp ->
                    val cName = state.categoryById(sp.categoryId)?.name ?: "Uncategorized"
                    "$cName (${sp.amount})"
                }
            } else {
                state.categoryById(tx.categoryId)?.name.orEmpty()
            }
            val subName = if (tx.hasCategorySplits()) {
                tx.splits.mapNotNull { sp ->
                    state.subCategoryName(sp.categoryId, sp.subCategoryId).takeIf { it.isNotBlank() }
                }.joinToString(" + ")
            } else {
                state.subCategoryName(tx.categoryId, tx.subCategoryId)
            }
            val acc = state.accountById(tx.accountId)
            val toAcc = state.accountById(tx.toAccountId)
            val accountStr = if (tx.type == "transfer") {
                "${acc?.name.orEmpty()} -> ${toAcc?.name.orEmpty()}"
            } else {
                acc?.name.orEmpty()
            }
            rows.add(
                listOf(
                    tx.date,
                    tx.type,
                    tx.amount.toString(),
                    catLabel,
                    subName,
                    accountStr,
                    tx.payer,
                    tx.payee,
                    tx.note
                )
            )
        }
        return rows.joinToString("\n") { row -> row.joinToString(",") { escape(it) } }
    }

    fun shortBarLabel(group: ReportGroup, groupBy: String): String = when (groupBy) {
        "day" -> group.key.takeLast(2)
        "weekday" -> group.label.take(3)
        "month" -> {
            val yr = group.key.take(4).takeLast(2)
            "${group.label.take(3)}\n'$yr"
        }
        else -> group.label.take(5)
    }
}
