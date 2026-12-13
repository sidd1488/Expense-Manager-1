package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ExpenseRepository
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.ExpenseAppState
import com.example.data.model.FrequentCategory
import com.example.data.model.Party
import com.example.data.model.PartyBalanceSummary
import com.example.data.model.PartyRoles
import com.example.data.model.RecurringRule
import com.example.data.model.ReportConfig
import com.example.data.model.SavedReport
import com.example.data.model.Transaction
import com.example.data.model.UserSettings
import com.example.data.util.AccountingEngine
import com.example.ui.theme.AccountColorSwatches
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveReportNav(
    val config: ReportConfig = ReportConfig(),
    val savedId: String? = null,
    val startBuilderOpen: Boolean = false
)

data class ActiveTxPrefill(
    val type: String = "expense",
    val amount: Double? = null,
    val date: String? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
    val payer: String = "Me",
    val payee: String = "",
    val note: String = "",
    val startSplit: Boolean = false
)

class ExpenseViewModel(
    private val repository: ExpenseRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _activeReport = MutableStateFlow(ActiveReportNav())
    val activeReport: StateFlow<ActiveReportNav> = _activeReport.asStateFlow()

    private val _txPrefill = MutableStateFlow<ActiveTxPrefill?>(null)
    val txPrefill: StateFlow<ActiveTxPrefill?> = _txPrefill.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureStarterData(currentUserId)
            res.onFailure { e ->
                Log.w(TAG, "Failed to initialize starter data", e)
            }
            // Process any due recurring rules on app start
            repository.processDueRecurringRules(currentUserId)
                .onSuccess { posted ->
                    if (posted > 0) {
                        emitToast("Posted $posted due recurring transaction${if (posted == 1) "" else "s"}")
                    }
                }
                .onFailure { e ->
                    Log.w(TAG, "Failed to process due recurring rules on startup", e)
                }
        }
    }

    private data class CoreStreams(
        val settings: UserSettings?,
        val accounts: List<Account>,
        val categories: List<Category>,
        val transactions: List<Transaction>,
        val budgets: List<Budget>
    )

    val uiState: StateFlow<UiState<ExpenseAppState>> = combine(
        combine(
            repository.observeSettings(currentUserId),
            repository.observeAccounts(currentUserId),
            repository.observeCategories(currentUserId),
            repository.observeTransactions(currentUserId),
            repository.observeBudgets(currentUserId)
        ) { settings, accounts, categories, transactions, budgets ->
            CoreStreams(settings, accounts, categories, transactions, budgets)
        },
        repository.observeSavedReports(currentUserId),
        repository.observeParties(currentUserId),
        repository.observeRecurringRules(currentUserId)
    ) { core, savedReports, parties, recurringRules ->
        UiState.Success(buildDerivedState(core, savedReports, parties, recurringRules)) as UiState<ExpenseAppState>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing Expense Manager streams", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync data from cloud"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    private data class PartyAccumulator(
        var displayName: String,
        var party: Party? = null,
        var paidOut: Double = 0.0,
        var receivedIn: Double = 0.0,
        var seenAsPayer: Boolean = false,
        var seenAsPayee: Boolean = false,
        val txs: MutableList<Transaction> = mutableListOf()
    )

    private fun buildDerivedState(
        core: CoreStreams,
        savedReports: List<SavedReport>,
        parties: List<Party>,
        recurringRules: List<RecurringRule>
    ): ExpenseAppState {
        val balances = linkedMapOf<String, Double>()
        core.accounts.forEach { acc -> balances[acc.id] = acc.openingBalance }

        val freqMap = linkedMapOf<String, FrequentCategory>()
        val payerCounts = linkedMapOf<String, Int>()
        val payeeCounts = linkedMapOf<String, Int>()
        val partyAcc = linkedMapOf<String, PartyAccumulator>()

        fun getOrCreateParty(rawName: String): PartyAccumulator? {
            val clean = rawName.trim()
            if (clean.isEmpty() || clean.equals("Me", ignoreCase = true)) return null
            val key = clean.lowercase()
            return partyAcc.getOrPut(key) { PartyAccumulator(displayName = clean) }
        }

        // Register explicitly saved parties first so their canonical display name & profile take precedence
        for (p in parties) {
            val clean = p.name.trim()
            if (clean.isEmpty() || clean.equals("Me", ignoreCase = true)) continue
            val key = clean.lowercase()
            partyAcc[key] = PartyAccumulator(displayName = clean, party = p)
            if (p.role == "payer" || p.role == "both" || p.partyRole == PartyRoles.EMPLOYER) {
                payerCounts[clean] = (payerCounts[clean] ?: 0) + 1
            }
            if (p.role == "payee" || p.role == "both") {
                payeeCounts[clean] = (payeeCounts[clean] ?: 0) + 1
            }
        }

        for (tx in core.transactions) {
            when (tx.type) {
                "expense" -> balances[tx.accountId] = (balances[tx.accountId] ?: 0.0) - tx.amount
                "income" -> balances[tx.accountId] = (balances[tx.accountId] ?: 0.0) + tx.amount
                "transfer" -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0.0) - tx.amount
                    val dest = tx.toAccountId
                    if (!dest.isNullOrBlank()) {
                        balances[dest] = (balances[dest] ?: 0.0) + tx.amount
                    }
                }
            }
            if (tx.type != "transfer") {
                for (sp in tx.effectiveSplits()) {
                    if (sp.categoryId.isBlank()) continue
                    val key = "${tx.type}|${sp.categoryId}|${sp.subCategoryId.orEmpty()}"
                    val existing = freqMap[key]
                    freqMap[key] = if (existing == null) {
                        FrequentCategory(key, tx.type, sp.categoryId, sp.subCategoryId, 1)
                    } else {
                        existing.copy(count = existing.count + 1)
                    }
                }
            }
            if (tx.payer.isNotBlank()) payerCounts[tx.payer] = (payerCounts[tx.payer] ?: 0) + 1
            if (tx.payee.isNotBlank()) payeeCounts[tx.payee] = (payeeCounts[tx.payee] ?: 0) + 1

            if (tx.type != "transfer") {
                val payerAcc = getOrCreateParty(tx.payer)
                val payeeAcc = getOrCreateParty(tx.payee)
                if (payerAcc != null) {
                    payerAcc.seenAsPayer = true
                    payerAcc.receivedIn += tx.amount
                    payerAcc.txs.add(tx)
                }
                if (payeeAcc != null) {
                    payeeAcc.seenAsPayee = true
                    payeeAcc.paidOut += tx.amount
                    if (payeeAcc !== payerAcc) {
                        payeeAcc.txs.add(tx)
                    }
                }
            }
        }
        payerCounts["Me"] = (payerCounts["Me"] ?: 0) + 1
        payeeCounts["Me"] = (payeeCounts["Me"] ?: 0) + 1

        val sortedPayers = payerCounts.entries.sortedByDescending { it.value }.map { it.key }
        val sortedPayees = payeeCounts.entries.sortedByDescending { it.value }.map { it.key }
        val sortedFrequent = freqMap.values.sortedByDescending { it.count }

        // Rule C: Compute Employer Ledgers & per-tx true earned income (excluding excess Employer liability)
        val employerLedgers = parties
            .filter { it.partyRole == PartyRoles.EMPLOYER }
            .map { emp -> AccountingEngine.computeEmployerLedger(emp, core.transactions) }
            .sortedBy { it.partyName.lowercase() }

        val employerByName = employerLedgers.associateBy { it.partyName.lowercase() }
        val trueIncomeByTxId = linkedMapOf<String, Double>()
        val employerExcessByTxId = linkedMapOf<String, Double>()
        for (ledger in employerLedgers) {
            for ((txId, alloc) in ledger.txAllocations) {
                trueIncomeByTxId[txId] = alloc.earnedSalaryAmount
                if (alloc.excessDebtAmount > 0.005) {
                    employerExcessByTxId[txId] = alloc.excessDebtAmount
                }
            }
        }

        // Rule A (REGULAR -> 0 owed balance, spend/receipts tracked), Rule B (CREDIT_PARTY -> Khata balance), Rule C (EMPLOYER -> ledger)
        val partySummaries = partyAcc.values.map { acc ->
            val saved = acc.party
            val resolvedPartyRole = saved?.partyRole?.takeIf { it in PartyRoles.ALL } ?: PartyRoles.REGULAR
            val opening = if (resolvedPartyRole == PartyRoles.REGULAR) 0.0 else (saved?.openingBalance ?: 0.0)
            val net = when (resolvedPartyRole) {
                PartyRoles.CREDIT_PARTY -> opening + acc.paidOut - acc.receivedIn
                PartyRoles.EMPLOYER -> -(employerByName[acc.displayName.lowercase()]?.currentNetDebt ?: 0.0)
                else -> 0.0 // REGULAR parties never accumulate receivable/payable balances
            }
            val resolvedRole = saved?.role ?: when {
                acc.seenAsPayer && acc.seenAsPayee -> "both"
                acc.seenAsPayer -> "payer"
                else -> "payee"
            }
            val colorHex = saved?.color ?: AccountColorSwatches[abs(acc.displayName.lowercase().hashCode()) % AccountColorSwatches.size]
            val sortedTxs = acc.txs.sortedWith(
                compareByDescending<Transaction> { it.date }.thenByDescending { it.sortTimestampMillis }
            )
            PartyBalanceSummary(
                name = acc.displayName,
                party = saved,
                role = resolvedRole,
                partyRole = resolvedPartyRole,
                expectedMonthlySalary = saved?.expectedMonthlySalary ?: 0.0,
                salaryCycleDay = saved?.salaryCycleDay ?: 1,
                color = colorHex,
                note = saved?.note.orEmpty(),
                openingBalance = opening,
                paidOut = acc.paidOut,
                receivedIn = acc.receivedIn,
                netBalance = net,
                txCount = sortedTxs.size,
                lastDate = sortedTxs.firstOrNull()?.date.orEmpty(),
                txs = sortedTxs
            )
        }.sortedWith(
            compareByDescending<PartyBalanceSummary> { it.isEmployer }
                .thenByDescending { it.isCreditParty && abs(it.netBalance) > 0.005 }
                .thenByDescending { abs(it.netBalance) }
                .thenByDescending { it.paidOut + it.receivedIn }
                .thenBy { it.name.lowercase() }
        )

        val sortedRecurring = recurringRules.sortedWith(
            compareByDescending<RecurringRule> { it.active }
                .thenBy { it.nextRunDate }
                .thenBy { it.title.lowercase() }
        )

        return ExpenseAppState(
            settings = core.settings ?: UserSettings(userId = currentUserId),
            accounts = core.accounts.sortedBy { it.createdAt?.seconds ?: 0L },
            categories = core.categories.sortedBy { it.name.lowercase() },
            transactions = core.transactions,
            budgets = core.budgets,
            savedReports = savedReports.sortedByDescending { it.updatedAt?.seconds ?: 0L },
            parties = parties.sortedBy { it.name.lowercase() },
            recurringRules = sortedRecurring,
            partyBalances = partySummaries,
            employerLedgers = employerLedgers,
            trueIncomeByTxId = trueIncomeByTxId,
            employerExcessByTxId = employerExcessByTxId,
            balances = balances,
            frequent = sortedFrequent,
            payers = sortedPayers,
            payees = sortedPayees
        )
    }

    fun openReport(config: ReportConfig, savedId: String? = null, builder: Boolean = false) {
        _activeReport.value = ActiveReportNav(config = config, savedId = savedId, startBuilderOpen = builder)
    }

    fun setTransactionPrefill(prefill: ActiveTxPrefill?) {
        _txPrefill.value = prefill
    }

    fun updateCurrency(currency: String) {
        viewModelScope.launch {
            repository.updateSettings(currentUserId, currency = currency)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update currency") }
        }
    }

    fun updateTheme(theme: String) {
        viewModelScope.launch {
            repository.updateSettings(currentUserId, theme = theme)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update theme") }
        }
    }

    fun saveTransaction(tx: Transaction, isEdit: Boolean, onDone: () -> Unit) {
        val snapshot = (uiState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _busy.value = true
            val res = repository.saveTransaction(
                userId = currentUserId,
                tx = tx,
                isEdit = isEdit,
                preloadedParties = snapshot?.parties,
                preloadedTransactions = snapshot?.transactions
            )
            _busy.value = false
            res.onSuccess {
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save transaction")
            }
        }
    }

    fun deleteTransaction(txId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteTransaction(currentUserId, txId)
            _busy.value = false
            res.onSuccess {
                emitToast("Transaction deleted")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not delete transaction")
            }
        }
    }

    fun saveAccount(account: Account, isEdit: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.upsertAccount(currentUserId, account, isEdit)
            _busy.value = false
            res.onSuccess {
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save account")
            }
        }
    }

    fun deleteAccount(accountId: String, onDone: () -> Unit) {
        val currentTxs = (uiState.value as? UiState.Success)?.data?.transactions.orEmpty()
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteAccount(currentUserId, accountId, currentTxs)
            _busy.value = false
            res.onSuccess {
                emitToast("Account deleted")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not delete account")
            }
        }
    }

    fun saveCategory(category: Category, isEdit: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.upsertCategory(currentUserId, category, isEdit)
            _busy.value = false
            res.onSuccess {
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save category")
            }
        }
    }

    fun deleteCategory(categoryId: String, onDone: () -> Unit) {
        val currentTxs = (uiState.value as? UiState.Success)?.data?.transactions.orEmpty()
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteCategory(currentUserId, categoryId, currentTxs)
            _busy.value = false
            res.onSuccess {
                emitToast("Category deleted")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not delete category")
            }
        }
    }

    fun saveBudget(categoryId: String, amount: Double, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.setBudget(currentUserId, categoryId, amount)
            _busy.value = false
            res.onSuccess {
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save budget")
            }
        }
    }

    fun removeBudget(categoryId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.removeBudget(currentUserId, categoryId)
            _busy.value = false
            res.onSuccess {
                emitToast("Budget removed")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not remove budget")
            }
        }
    }

    fun saveReport(name: String, config: ReportConfig, existingId: String?, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.saveReport(currentUserId, name, config, existingId)
            _busy.value = false
            res.onSuccess { id ->
                emitToast("Report saved")
                onSaved(id)
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save report")
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            repository.deleteReport(currentUserId, reportId)
                .onSuccess { emitToast("Report removed") }
                .onFailure { emitToast(it.localizedMessage ?: "Could not delete report") }
        }
    }

    fun saveParty(party: Party, isEdit: Boolean, previousName: String? = null, onDone: () -> Unit) {
        val currentTxs = (uiState.value as? UiState.Success)?.data?.transactions.orEmpty()
        viewModelScope.launch {
            _busy.value = true
            val res = repository.upsertParty(currentUserId, party, isEdit, previousName, currentTxs)
            _busy.value = false
            res.onSuccess {
                emitToast(if (isEdit) "Payer/Payee updated" else "Payer/Payee saved")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save payer/payee")
            }
        }
    }

    fun deleteParty(partyId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteParty(currentUserId, partyId)
            _busy.value = false
            res.onSuccess {
                emitToast("Profile removed")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not remove profile")
            }
        }
    }

    fun saveRecurringRule(rule: RecurringRule, isEdit: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.upsertRecurringRule(currentUserId, rule, isEdit)
            _busy.value = false
            res.onSuccess {
                emitToast(if (isEdit) "Schedule updated" else "Recurring schedule created")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not save recurring schedule")
            }
        }
    }

    fun toggleRecurringRule(ruleId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleRecurringRuleActive(currentUserId, ruleId, active)
                .onSuccess {
                    emitToast(if (active) "Schedule resumed" else "Schedule paused")
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Could not update schedule")
                }
        }
    }

    fun deleteRecurringRule(ruleId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteRecurringRule(currentUserId, ruleId)
            _busy.value = false
            res.onSuccess {
                emitToast("Schedule deleted")
                onDone()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not delete schedule")
            }
        }
    }

    fun processDueRecurringNow() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.processDueRecurringRules(currentUserId)
            _busy.value = false
            res.onSuccess { posted ->
                if (posted > 0) {
                    emitToast("Posted $posted due transaction${if (posted == 1) "" else "s"}")
                } else {
                    emitToast("All recurring schedules are up to date")
                }
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not run due schedules")
            }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.loadSampleData(currentUserId)
            _busy.value = false
            res.onSuccess {
                emitToast("Sample data loaded")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not load sample data")
            }
        }
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.clearAllTransactionsAndBudgets(currentUserId)
            _busy.value = false
            res.onSuccess {
                emitToast("All transactions cleared")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Could not clear transactions")
            }
        }
    }

    fun emitToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    private companion object {
        const val TAG = "ExpenseViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
