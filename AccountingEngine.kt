package com.example.data.util

import com.example.data.model.AccountingTags
import com.example.data.model.EmployerLedgerSummary
import com.example.data.model.EmployerTxAllocation
import com.example.data.model.Party
import com.example.data.model.PartyRoles
import com.example.data.model.RecurringFrequencies
import com.example.data.model.Transaction
import java.util.Calendar
import kotlin.math.min
import kotlin.math.round

/**
 * Pure Kotlin Rule-Based Auto-Accounting Engine & Recurring Schedule Calculator.
 *
 * Implements:
 * - Rule A (REGULAR): Track spend & receipts without creating receivable/payable balances.
 * - Rule B (CREDIT_PARTY): Maintain running Khata receivable/payable balance.
 * - Rule C (EMPLOYER): Salary cycle tracking, debt-first allocation (DEBT_PAID),
 *   earned salary cap up to expectedMonthlySalary (SALARY_ADVANCE / SALARY_SETTLEMENT),
 *   and automatic carry-forward of excess over expectedMonthlySalary as Employer Debt (Liability).
 */
object AccountingEngine {

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    data class CycleBounds(
        val cycleKey: String,
        val startIso: String,
        val endIso: String
    )

    /**
     * Resolves the salary cycle containing [isoDate] based on [salaryCycleDay] (clamped to 1..28).
     * Example: salaryCycleDay = 5 -> "2026-12-04" belongs to cycle "2026-11" (Nov 5 .. Dec 4);
     * "2026-12-05" belongs to cycle "2026-12" (Dec 5 .. Jan 4).
     */
    fun cycleBoundsForDate(isoDate: String, salaryCycleDay: Int): CycleBounds {
        val cycleDay = salaryCycleDay.coerceIn(1, 28)
        val cal = Formatters.parseIso(isoDate)
        val y = cal.get(Calendar.YEAR)
        val m1 = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val startCal = Calendar.getInstance().apply {
            clear()
            set(y, m1 - 1, cycleDay)
            if (d < cycleDay) {
                add(Calendar.MONTH, -1)
            }
        }
        val sy = startCal.get(Calendar.YEAR)
        val sm1 = startCal.get(Calendar.MONTH) + 1
        val startIso = Formatters.toIso(sy, sm1, cycleDay)

        val nextStartCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        nextStartCal.add(Calendar.DAY_OF_MONTH, -1)
        val endIso = Formatters.toIso(nextStartCal)

        val key = "$sy-${Formatters.pad2(sm1)}"
        return CycleBounds(cycleKey = key, startIso = startIso, endIso = endIso)
    }

    /** Generates all sequential YYYY-MM cycle keys from [startKey] through [endKey] inclusive. */
    private fun enumerateCycleKeys(startKey: String, endKey: String): List<String> {
        if (startKey > endKey) return listOf(endKey)
        val result = mutableListOf<String>()
        var cur = startKey
        var safety = 0
        while (cur <= endKey && safety < 240) {
            result.add(cur)
            if (cur == endKey) break
            cur = Formatters.shiftMonth(cur, 1)
            safety++
        }
        return result
    }

    /**
     * Computes the full chronological Employer Advance & Liability Ledger for [party] up to [asOfIso].
     *
     * Rules:
     * 1. Pre-existing debt (if negative openingBalance was configured) starts as carried-forward debt.
     * 2. Within each salary cycle:
     *    - Incoming money from the Employer first clears any carried-forward debt (tagged DEBT_PAID).
     *    - Remaining incoming money up to the cycle's cash salary allowance counts as earned Salary Income
     *      (SALARY_ADVANCE during the cycle, SALARY_SETTLEMENT when settling the cycle balance).
     *    - Any cumulative amount taken in a cycle above expectedMonthlySalary (including carried-forward debt)
     *      is automatically recorded as Employer Debt (Liability) carried forward to the next cycle,
     *      and excluded from true earned income.
     *    - Direct expense repayments to the Employer reduce carried-forward debt immediately.
     * 3. At cycle boundaries (when advancing from a past cycle to the next), any remaining prior debt
     *    that was offset by unpaid salary of that cycle is automatically reconciled via:
     *      nextCarriedDebt = max(0, debtAtCycleStart + receivedInCycle - repaidInCycle - expectedMonthlySalary).
     */
    fun computeEmployerLedger(
        party: Party,
        allTransactions: List<Transaction>,
        asOfIso: String = Formatters.todayIso()
    ): EmployerLedgerSummary {
        val cleanName = party.name.trim()
        val salaryCap = party.expectedMonthlySalary.coerceAtLeast(0.0)
        val cycleDay = party.salaryCycleDay.coerceIn(1, 28)
        val currentBounds = cycleBoundsForDate(asOfIso, cycleDay)

        val relevantTxs = allTransactions
            .filter { tx ->
                tx.type != "transfer" && (
                    (tx.type == "income" && tx.payer.trim().equals(cleanName, ignoreCase = true)) ||
                        (tx.type == "expense" && tx.payee.trim().equals(cleanName, ignoreCase = true))
                    )
            }
            .sortedWith(
                compareBy<Transaction> { it.date }
                    .thenBy { it.sortTimestampMillis }
                    .thenBy { it.id }
            )

        val byCycle = relevantTxs.groupBy { cycleBoundsForDate(it.date, cycleDay).cycleKey }
        val earliestKey = byCycle.keys.minOrNull() ?: currentBounds.cycleKey
        val latestKey = maxOf(byCycle.keys.maxOrNull() ?: currentBounds.cycleKey, currentBounds.cycleKey)
        val cycleKeys = enumerateCycleKeys(earliestKey, latestKey)

        // Negative opening balance means user started owing the employer
        var carriedDebt = if (party.openingBalance < 0.0) round2(-party.openingBalance) else 0.0

        var totalAdvancesTaken = 0.0
        var totalSalaryEarned = 0.0
        var totalDebtPaid = 0.0

        var curReceived = 0.0
        var curAdvances = 0.0
        var curDebtPaid = 0.0
        var curExcess = 0.0
        var curPriorDebt = carriedDebt
        var curRemainingSalary = (salaryCap - carriedDebt).coerceAtLeast(0.0)

        val allocations = linkedMapOf<String, EmployerTxAllocation>()

        for (cKey in cycleKeys) {
            val isCurrent = cKey == currentBounds.cycleKey
            val debtAtStart = carriedDebt
            val txsInCycle = byCycle[cKey].orEmpty()

            var remDebtToClear = debtAtStart
            var cycleReceived = 0.0
            var cycleRepaidOut = 0.0
            var cycleDebtPaid = 0.0
            var cycleEarnedCash = 0.0
            var cycleExcess = 0.0

            // Remaining cash capacity for this cycle before going into excess debt
            var remainingCashCap = if (salaryCap > 0.0) {
                round2((salaryCap - debtAtStart).coerceAtLeast(0.0))
            } else {
                Double.MAX_VALUE
            }

            for (tx in txsInCycle) {
                if (tx.type == "expense") {
                    // Explicit repayment paid back to Employer reduces carried debt
                    val repay = round2(tx.amount)
                    cycleRepaidOut = round2(cycleRepaidOut + repay)
                    val cleared = min(repay, remDebtToClear)
                    remDebtToClear = round2((remDebtToClear - cleared).coerceAtLeast(0.0))
                    cycleDebtPaid = round2(cycleDebtPaid + cleared)
                    totalDebtPaid = round2(totalDebtPaid + cleared)
                    if (salaryCap > 0.0) {
                        remainingCashCap = round2(remainingCashCap + cleared)
                    }
                    allocations[tx.id] = EmployerTxAllocation(
                        txId = tx.id,
                        cycleKey = cKey,
                        debtPaidAmount = cleared,
                        earnedSalaryAmount = 0.0,
                        excessDebtAmount = 0.0,
                        computedTag = if (cleared > 0.005) AccountingTags.DEBT_PAID else AccountingTags.NORMAL
                    )
                    continue
                }

                // Incoming money from Employer (type == "income")
                val amt = round2(tx.amount)
                cycleReceived = round2(cycleReceived + amt)
                totalAdvancesTaken = round2(totalAdvancesTaken + amt)

                // Step 1: Allocate incoming amount first to clear any carried-forward Employer debt
                val debtPortion = if (remDebtToClear > 0.005) min(amt, remDebtToClear) else 0.0
                if (debtPortion > 0.005) {
                    remDebtToClear = round2((remDebtToClear - debtPortion).coerceAtLeast(0.0))
                    cycleDebtPaid = round2(cycleDebtPaid + debtPortion)
                    totalDebtPaid = round2(totalDebtPaid + debtPortion)
                }

                // Step 2 & 3: Cap earned income within salaryCap; excess becomes Employer Debt (Liability)
                val earnedFromTx: Double
                val excessFromTx: Double
                if (salaryCap > 0.0) {
                    earnedFromTx = round2(min(amt, remainingCashCap))
                    excessFromTx = round2((amt - earnedFromTx).coerceAtLeast(0.0))
                    remainingCashCap = round2((remainingCashCap - earnedFromTx).coerceAtLeast(0.0))
                } else {
                    earnedFromTx = amt
                    excessFromTx = 0.0
                }

                cycleEarnedCash = round2(cycleEarnedCash + earnedFromTx)
                cycleExcess = round2(cycleExcess + excessFromTx)

                val autoTag = when {
                    debtPortion > 0.005 && debtPortion >= amt - 0.005 -> AccountingTags.DEBT_PAID
                    tx.accountingTag == AccountingTags.SALARY_SETTLEMENT -> AccountingTags.SALARY_SETTLEMENT
                    salaryCap > 0.0 && remainingCashCap <= 0.005 && excessFromTx <= 0.005 && tx.recurringRuleId != null ->
                        AccountingTags.SALARY_SETTLEMENT
                    debtPortion > 0.005 -> AccountingTags.DEBT_PAID
                    else -> AccountingTags.SALARY_ADVANCE
                }

                allocations[tx.id] = EmployerTxAllocation(
                    txId = tx.id,
                    cycleKey = cKey,
                    debtPaidAmount = debtPortion,
                    earnedSalaryAmount = earnedFromTx,
                    excessDebtAmount = excessFromTx,
                    computedTag = autoTag
                )
            }

            // Lifetime earned salary for this cycle: earned cash + debt offset by this cycle's salary
            val cycleSalaryEarnedTotal = if (salaryCap > 0.0) {
                val offsetDebt = if (cKey < currentBounds.cycleKey) {
                    min(debtAtStart, salaryCap)
                } else {
                    cycleDebtPaid
                }
                min(salaryCap, round2(cycleEarnedCash + offsetDebt))
            } else {
                cycleEarnedCash
            }
            totalSalaryEarned = round2(totalSalaryEarned + cycleSalaryEarnedTotal)

            if (isCurrent) {
                curReceived = cycleReceived
                curAdvances = cycleEarnedCash
                curDebtPaid = cycleDebtPaid
                curExcess = cycleExcess
                curPriorDebt = debtAtStart
                curRemainingSalary = if (salaryCap > 0.0) {
                    round2((salaryCap - cycleReceived - debtAtStart + cycleRepaidOut).coerceAtLeast(0.0))
                } else {
                    0.0
                }
                // Live current net debt: remaining un-cleared prior debt + any excess taken this cycle
                carriedDebt = round2(remDebtToClear + cycleExcess)
            } else if (cKey < currentBounds.cycleKey) {
                // Past cycle closes: reconcile debt against expected monthly salary
                carriedDebt = if (salaryCap > 0.0) {
                    round2((debtAtStart + cycleReceived - cycleRepaidOut - salaryCap).coerceAtLeast(0.0))
                } else {
                    0.0
                }
            }
        }

        val sortedDisplayTxs = relevantTxs.sortedWith(
            compareByDescending<Transaction> { it.date }.thenByDescending { it.sortTimestampMillis }
        )

        return EmployerLedgerSummary(
            partyId = party.id,
            partyName = cleanName,
            color = party.color,
            expectedMonthlySalary = salaryCap,
            salaryCycleDay = cycleDay,
            currentCycleKey = currentBounds.cycleKey,
            currentCycleStartIso = currentBounds.startIso,
            currentCycleEndIso = currentBounds.endIso,
            currentCycleReceived = curReceived,
            currentCycleAdvances = curAdvances,
            currentCycleDebtPaid = curDebtPaid,
            currentCycleExcessDebt = curExcess,
            priorDebtEnteringCurrentCycle = curPriorDebt,
            remainingSalaryThisCycle = curRemainingSalary,
            totalAdvancesTaken = totalAdvancesTaken,
            totalSalaryEarned = totalSalaryEarned,
            totalDebtPaid = totalDebtPaid,
            currentNetDebt = carriedDebt,
            txs = sortedDisplayTxs,
            txAllocations = allocations
        )
    }

    /**
     * Determines the automatic [Transaction.accountingTag] when saving a transaction in the Repository.
     * Keeps single-entry UX simple: users just pick Income or Expense, and the tag is assigned automatically.
     */
    fun resolveAccountingTagForSave(
        tx: Transaction,
        parties: List<Party>,
        existingTransactions: List<Transaction>,
        isRecurringSettlement: Boolean = false
    ): String {
        if (tx.type == "transfer") return AccountingTags.NORMAL

        if (tx.type == "income") {
            val employer = parties.firstOrNull {
                it.partyRole == PartyRoles.EMPLOYER &&
                    it.name.trim().equals(tx.payer.trim(), ignoreCase = true)
            } ?: return AccountingTags.NORMAL

            val priorTxs = existingTransactions.filter { it.id != tx.id }
            val ledgerBefore = computeEmployerLedger(employer, priorTxs, asOfIso = tx.date)

            return when {
                isRecurringSettlement -> AccountingTags.SALARY_SETTLEMENT
                ledgerBefore.currentNetDebt > 0.005 -> AccountingTags.DEBT_PAID
                employer.expectedMonthlySalary > 0.0 &&
                    ledgerBefore.remainingSalaryThisCycle > 0.005 &&
                    tx.amount >= ledgerBefore.remainingSalaryThisCycle - 0.005 &&
                    tx.amount <= ledgerBefore.remainingSalaryThisCycle + 0.005 &&
                    ledgerBefore.currentCycleReceived > 0.005 ->
                    AccountingTags.SALARY_SETTLEMENT
                else -> AccountingTags.SALARY_ADVANCE
            }
        }

        if (tx.type == "expense") {
            val employer = parties.firstOrNull {
                it.partyRole == PartyRoles.EMPLOYER &&
                    it.name.trim().equals(tx.payee.trim(), ignoreCase = true)
            } ?: return AccountingTags.NORMAL
            val priorTxs = existingTransactions.filter { it.id != tx.id }
            val ledgerBefore = computeEmployerLedger(employer, priorTxs, asOfIso = tx.date)
            return if (ledgerBefore.currentNetDebt > 0.005) AccountingTags.DEBT_PAID else AccountingTags.NORMAL
        }

        return AccountingTags.NORMAL
    }

    /**
     * Computes remaining unpaid salary balance for an EMPLOYER party in the cycle containing [asOfIso]:
     * `(expectedMonthlySalary - advancesAlreadyTaken - priorDebt).coerceAtLeast(0.0)`
     */
    fun computeRemainingEmployerSalary(
        party: Party,
        existingTransactions: List<Transaction>,
        asOfIso: String = Formatters.todayIso()
    ): Double {
        if (party.partyRole != PartyRoles.EMPLOYER || party.expectedMonthlySalary <= 0.0) return 0.0
        val ledger = computeEmployerLedger(party, existingTransactions, asOfIso = asOfIso)
        return ledger.remainingSalaryThisCycle
    }

    /** Converts epoch millis to local ISO date `YYYY-MM-DD`. */
    fun millisToIsoDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return Formatters.toIso(cal)
    }

    /** Converts local ISO date `YYYY-MM-DD` to start-of-day (00:05 local time) epoch millis. */
    fun isoDateToRunMillis(iso: String): Long {
        val cal = Formatters.parseIso(iso)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 5)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Advances [currentRunMillis] by one period according to [frequency] and [dayOfMonth].
     */
    fun advanceNextRunDate(frequency: String, dayOfMonth: Int, currentRunMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = if (currentRunMillis > 0L) currentRunMillis else System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val clampedDay = dayOfMonth.coerceIn(1, 28)
        when (frequency) {
            RecurringFrequencies.DAILY -> cal.add(Calendar.DAY_OF_MONTH, 1)
            RecurringFrequencies.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, 7)
            RecurringFrequencies.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, min(clampedDay, maxDay))
            }
            RecurringFrequencies.YEARLY -> {
                cal.add(Calendar.YEAR, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, min(clampedDay, maxDay))
            }
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    /** Computes a sensible initial `nextRunDate` when creating a new recurring rule. */
    fun computeInitialNextRunDate(
        frequency: String,
        dayOfMonth: Int,
        startIso: String? = null
    ): Long {
        if (!startIso.isNullOrBlank() && startIso.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
            return isoDateToRunMillis(startIso)
        }
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val clampedDay = dayOfMonth.coerceIn(1, 28)
        when (frequency) {
            RecurringFrequencies.MONTHLY -> {
                val curDay = today.get(Calendar.DAY_OF_MONTH)
                today.set(Calendar.DAY_OF_MONTH, clampedDay)
                if (curDay > clampedDay) {
                    today.add(Calendar.MONTH, 1)
                }
            }
            RecurringFrequencies.WEEKLY -> today.add(Calendar.DAY_OF_MONTH, 7)
            RecurringFrequencies.DAILY -> today.add(Calendar.DAY_OF_MONTH, 1)
            RecurringFrequencies.YEARLY -> {
                val curDay = today.get(Calendar.DAY_OF_MONTH)
                today.set(Calendar.DAY_OF_MONTH, clampedDay)
                if (curDay > clampedDay) {
                    today.add(Calendar.YEAR, 1)
                }
            }
        }
        return today.timeInMillis
    }

    fun frequencyLabel(frequency: String, dayOfMonth: Int): String = when (frequency) {
        RecurringFrequencies.DAILY -> "Daily"
        RecurringFrequencies.WEEKLY -> "Weekly"
        RecurringFrequencies.MONTHLY -> "Monthly · Day ${dayOfMonth.coerceIn(1, 28)}"
        RecurringFrequencies.YEARLY -> "Yearly · Day ${dayOfMonth.coerceIn(1, 28)}"
        else -> frequency.lowercase().replaceFirstChar { it.uppercase() }
    }

    fun accountingTagLabel(tag: String): String? = when (tag) {
        AccountingTags.SALARY_ADVANCE -> "Salary Advance"
        AccountingTags.SALARY_SETTLEMENT -> "Salary Settled"
        AccountingTags.DEBT_PAID -> "Debt Paid"
        else -> null
    }

    fun partyRoleLabel(partyRole: String): String = when (partyRole) {
        PartyRoles.EMPLOYER -> "Employer"
        PartyRoles.CREDIT_PARTY -> "Khata / Credit"
        else -> "Regular"
    }
}
