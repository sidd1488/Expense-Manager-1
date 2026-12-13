package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object PartyRoles {
    const val REGULAR = "REGULAR"
    const val EMPLOYER = "EMPLOYER"
    const val CREDIT_PARTY = "CREDIT_PARTY"

    val ALL = listOf(REGULAR, CREDIT_PARTY, EMPLOYER)
}

object AccountingTags {
    const val NORMAL = "NORMAL"
    const val SALARY_ADVANCE = "SALARY_ADVANCE"
    const val SALARY_SETTLEMENT = "SALARY_SETTLEMENT"
    const val DEBT_PAID = "DEBT_PAID"

    val ALL = listOf(NORMAL, SALARY_ADVANCE, SALARY_SETTLEMENT, DEBT_PAID)
}

object RecurringFrequencies {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"

    val ALL = listOf(DAILY, WEEKLY, MONTHLY, YEARLY)
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currency: String = "₹",
    val theme: String = "system",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Account(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = "bank",
    val openingBalance: Double = 0.0,
    val color: String = "#3B82F6",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubCategory(
    val id: String = "",
    val name: String = ""
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = "expense",
    val icon: String = "pricetag",
    val color: String = "#0E8F6E",
    val subs: List<SubCategory> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionSplit(
    val categoryId: String = "",
    val subCategoryId: String? = null,
    val amount: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class Transaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "expense",
    val amount: Double = 0.0,
    val date: String = "",
    val accountId: String = "",
    val toAccountId: String? = null,
    val categoryId: String? = null,
    val subCategoryId: String? = null,
    val splits: List<TransactionSplit> = emptyList(),
    val payer: String = "",
    val payee: String = "",
    val note: String = "",
    val accountingTag: String = AccountingTags.NORMAL,
    val recurringRuleId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sortTimestampMillis: Long
        get() = createdAt?.toDate()?.time ?: 0L

    fun hasCategorySplits(): Boolean = type != "transfer" && splits.size >= 2

    fun effectiveSplits(): List<TransactionSplit> = when {
        type == "transfer" -> emptyList()
        splits.size >= 2 -> splits
        !categoryId.isNullOrBlank() -> listOf(TransactionSplit(categoryId, subCategoryId, amount))
        else -> emptyList()
    }
}

@Keep
@IgnoreExtraProperties
data class Budget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val amount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val title: String = "Custom report",
    val period: String = "month",
    val fromDate: String? = null,
    val toDate: String? = null,
    val types: List<String> = listOf("expense", "income"),
    val categoryIds: List<String> = emptyList(),
    val subIds: List<String> = emptyList(),
    val accountIds: List<String> = emptyList(),
    val payers: List<String> = emptyList(),
    val payees: List<String> = emptyList(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val keyword: String = "",
    val groupBy: String = "category",
    val metric: String = "sum",
    val sort: String = "value",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toConfig(): ReportConfig = ReportConfig(
        title = title.ifBlank { name },
        period = period,
        fromDate = fromDate,
        toDate = toDate,
        types = types.ifEmpty { listOf("expense", "income") },
        categoryIds = categoryIds,
        subIds = subIds,
        accountIds = accountIds,
        payers = payers,
        payees = payees,
        minAmount = minAmount,
        maxAmount = maxAmount,
        keyword = keyword,
        groupBy = groupBy,
        metric = metric,
        sort = sort
    )
}

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val role: String = "both",
    val partyRole: String = PartyRoles.REGULAR,
    val expectedMonthlySalary: Double = 0.0,
    val salaryCycleDay: Int = 1,
    val openingBalance: Double = 0.0,
    val color: String = "#0E8F6E",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecurringRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = "expense",
    val amount: Double = 0.0,
    val categoryId: String? = null,
    val accountId: String = "",
    val partyId: String? = null,
    val partyName: String = "",
    val frequency: String = RecurringFrequencies.MONTHLY,
    val dayOfMonth: Int = 1,
    val nextRunDate: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class EmployerTxAllocation(
    val txId: String,
    val cycleKey: String,
    val debtPaidAmount: Double,
    val earnedSalaryAmount: Double,
    val excessDebtAmount: Double,
    val computedTag: String
)

data class EmployerLedgerSummary(
    val partyId: String,
    val partyName: String,
    val color: String,
    val expectedMonthlySalary: Double,
    val salaryCycleDay: Int,
    val currentCycleKey: String,
    val currentCycleStartIso: String,
    val currentCycleEndIso: String,
    val currentCycleReceived: Double,
    val currentCycleAdvances: Double,
    val currentCycleDebtPaid: Double,
    val currentCycleExcessDebt: Double,
    val priorDebtEnteringCurrentCycle: Double,
    val remainingSalaryThisCycle: Double,
    val totalAdvancesTaken: Double,
    val totalSalaryEarned: Double,
    val totalDebtPaid: Double,
    val currentNetDebt: Double,
    val txs: List<Transaction> = emptyList(),
    val txAllocations: Map<String, EmployerTxAllocation> = emptyMap()
)

data class PartyBalanceSummary(
    val name: String,
    val party: Party? = null,
    val role: String = "both",
    val partyRole: String = PartyRoles.REGULAR,
    val expectedMonthlySalary: Double = 0.0,
    val salaryCycleDay: Int = 1,
    val color: String = "#0E8F6E",
    val note: String = "",
    val openingBalance: Double = 0.0,
    val paidOut: Double = 0.0,
    val receivedIn: Double = 0.0,
    val netBalance: Double = 0.0,
    val txCount: Int = 0,
    val lastDate: String = "",
    val txs: List<Transaction> = emptyList()
) {
    val isSaved: Boolean get() = party != null
    val isCreditParty: Boolean get() = partyRole == PartyRoles.CREDIT_PARTY
    val isEmployer: Boolean get() = partyRole == PartyRoles.EMPLOYER
    val isRegular: Boolean get() = partyRole == PartyRoles.REGULAR
}

data class ReportConfig(
    val title: String = "Custom report",
    val period: String = "month",
    val fromDate: String? = null,
    val toDate: String? = null,
    val types: List<String> = listOf("expense", "income"),
    val categoryIds: List<String> = emptyList(),
    val subIds: List<String> = emptyList(),
    val accountIds: List<String> = emptyList(),
    val payers: List<String> = emptyList(),
    val payees: List<String> = emptyList(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val keyword: String = "",
    val groupBy: String = "category",
    val metric: String = "sum",
    val sort: String = "value"
)

data class FrequentCategory(
    val key: String,
    val type: String,
    val categoryId: String,
    val subCategoryId: String?,
    val count: Int
)

data class CurrencyInfo(
    val symbol: String,
    val name: String,
    val languageTag: String
)

data class AccountTypeOption(
    val key: String,
    val label: String,
    val icon: String
)

data class PeriodOption(
    val key: String,
    val label: String
)

data class GroupOption(
    val key: String,
    val label: String,
    val icon: String
)

data class StandardReportPreset(
    val title: String,
    val subtitle: String,
    val icon: String,
    val color: String,
    val config: ReportConfig
)

data class ReportGroup(
    val key: String,
    val label: String,
    val sublabel: String? = null,
    val color: String,
    val icon: String? = null,
    val income: Double,
    val expense: Double,
    val count: Int,
    val value: Double,
    val sortKey: String,
    val txs: List<Transaction>
)

data class ReportResult(
    val groups: List<ReportGroup>,
    val income: Double,
    val expense: Double,
    val net: Double,
    val count: Int,
    val average: Double,
    val txs: List<Transaction>,
    val max: Double,
    val excludedEmployerLiability: Double = 0.0
)

data class ExpenseAppState(
    val settings: UserSettings = UserSettings(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val savedReports: List<SavedReport> = emptyList(),
    val parties: List<Party> = emptyList(),
    val recurringRules: List<RecurringRule> = emptyList(),
    val partyBalances: List<PartyBalanceSummary> = emptyList(),
    val employerLedgers: List<EmployerLedgerSummary> = emptyList(),
    val trueIncomeByTxId: Map<String, Double> = emptyMap(),
    val employerExcessByTxId: Map<String, Double> = emptyMap(),
    val balances: Map<String, Double> = emptyMap(),
    val frequent: List<FrequentCategory> = emptyList(),
    val payers: List<String> = listOf("Me"),
    val payees: List<String> = listOf("Me")
) {
    fun categoryById(id: String?): Category? = id?.let { cid -> categories.firstOrNull { it.id == cid } }
    fun subCategoryName(catId: String?, subId: String?): String {
        if (catId.isNullOrBlank() || subId.isNullOrBlank()) return ""
        return categoryById(catId)?.subs?.firstOrNull { it.id == subId }?.name.orEmpty()
    }
    fun accountById(id: String?): Account? = id?.let { aid -> accounts.firstOrNull { it.id == aid } }
    fun partyById(id: String?): Party? = id?.let { pid -> parties.firstOrNull { it.id == pid } }
    fun partyByName(name: String?): Party? {
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("Me", ignoreCase = true)) return null
        return parties.firstOrNull { it.name.equals(clean, ignoreCase = true) }
    }
    fun partyBalanceByName(name: String?): PartyBalanceSummary? {
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("Me", ignoreCase = true)) return null
        return partyBalances.firstOrNull { it.name.equals(clean, ignoreCase = true) }
    }
    fun employerLedgerByName(name: String?): EmployerLedgerSummary? {
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return employerLedgers.firstOrNull { it.partyName.equals(clean, ignoreCase = true) }
    }

    /** True earned income for a transaction (excludes excess Employer debt/liability over expectedMonthlySalary). */
    fun trueIncomeFor(tx: Transaction): Double {
        if (tx.type != "income") return 0.0
        return trueIncomeByTxId[tx.id] ?: tx.amount
    }

    /** Excess liability portion of an Employer income transaction. */
    fun employerLiabilityFor(tx: Transaction): Double {
        if (tx.type != "income") return 0.0
        return employerExcessByTxId[tx.id] ?: 0.0
    }

    val totalNetWorth: Double
        get() = balances.values.sum()

    /** Khata / Credit Party contacts only (Rule B). */
    val khataParties: List<PartyBalanceSummary>
        get() = partyBalances.filter { it.isCreditParty }

    val totalReceivable: Double
        get() = khataParties.filter { it.netBalance > 0.005 }.sumOf { it.netBalance }

    val totalPayable: Double
        get() = khataParties.filter { it.netBalance < -0.005 }.sumOf { -it.netBalance }

    val totalEmployerLiability: Double
        get() = employerLedgers.sumOf { it.currentNetDebt }

    val activeRecurringCount: Int
        get() = recurringRules.count { it.active }
}
