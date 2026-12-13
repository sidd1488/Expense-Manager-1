package com.example

import com.example.data.model.AccountingTags
import com.example.data.model.Party
import com.example.data.model.PartyRoles
import com.example.data.model.RecurringFrequencies
import com.example.data.model.Transaction
import com.example.data.util.AccountingEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountingEngineTest {

    private val employer = Party(
        id = "emp_1",
        name = "Acme Corp",
        role = "payer",
        partyRole = PartyRoles.EMPLOYER,
        expectedMonthlySalary = 50000.0,
        salaryCycleDay = 1
    )

    @Test
    fun employerAdvancesWithinSalaryAndSettlement() {
        val txs = listOf(
            Transaction(id = "t1", type = "income", amount = 15000.0, date = "2026-03-10", payer = "Acme Corp", payee = "Me"),
            Transaction(id = "t2", type = "income", amount = 10000.0, date = "2026-03-20", payer = "Acme Corp", payee = "Me")
        )

        val remaining = AccountingEngine.computeRemainingEmployerSalary(employer, txs, "2026-03-28")
        assertEquals(25000.0, remaining, 0.01)

        val ledger = AccountingEngine.computeEmployerLedger(employer, txs, "2026-03-28")
        assertEquals(25000.0, ledger.totalSalaryEarned, 0.01)
        assertEquals(0.0, ledger.currentNetDebt, 0.01)
        assertEquals(25000.0, ledger.remainingSalaryThisCycle, 0.01)
        assertEquals(AccountingTags.SALARY_ADVANCE, ledger.txAllocations["t1"]?.computedTag)
    }

    @Test
    fun employerExcessCreatesDebtClearedInNextCycle() {
        val txs = listOf(
            // Cycle 2026-02: Took 65,000 against 50,000 salary -> 50,000 earned, 15,000 carried-forward debt
            Transaction(id = "feb1", type = "income", amount = 30000.0, date = "2026-02-10", payer = "Acme Corp", payee = "Me"),
            Transaction(id = "feb2", type = "income", amount = 35000.0, date = "2026-02-22", payer = "Acme Corp", payee = "Me"),
            // Cycle 2026-03: Incoming 20,000 -> first 15,000 clears prior debt (DEBT_PAID), 5,000 earned salary
            Transaction(id = "mar1", type = "income", amount = 20000.0, date = "2026-03-05", payer = "Acme Corp", payee = "Me")
        )

        val ledger = AccountingEngine.computeEmployerLedger(employer, txs, "2026-03-15")
        val feb2Alloc = ledger.txAllocations["feb2"]!!
        assertEquals(20000.0, feb2Alloc.earnedSalaryAmount, 0.01)
        assertEquals(15000.0, feb2Alloc.excessDebtAmount, 0.01)

        val mar1Alloc = ledger.txAllocations["mar1"]!!
        assertEquals(15000.0, mar1Alloc.debtPaidAmount, 0.01)
        assertEquals(20000.0, mar1Alloc.earnedSalaryAmount, 0.01)
        assertEquals(0.0, mar1Alloc.excessDebtAmount, 0.01)
        assertEquals(AccountingTags.DEBT_PAID, mar1Alloc.computedTag)

        assertEquals(0.0, ledger.currentNetDebt, 0.01)
        assertEquals(15000.0, ledger.totalDebtPaid, 0.01)
        // March expected salary 50k - 15k prior debt - 20k taken = 15k remaining
        assertEquals(15000.0, ledger.remainingSalaryThisCycle, 0.01)
        // Total earned across Feb (50k) + Mar so far (20k cash + 15k debt offset = 35k) = 85k
        assertEquals(85000.0, ledger.totalSalaryEarned, 0.01)

        // Now post March recurring salary settlement for the remaining 15,000
        val settledTxs = txs + Transaction(
            id = "mar2",
            type = "income",
            amount = ledger.remainingSalaryThisCycle,
            date = "2026-03-31",
            payer = "Acme Corp",
            payee = "Me",
            accountingTag = AccountingTags.SALARY_SETTLEMENT,
            recurringRuleId = "rule_sal"
        )
        val settledLedger = AccountingEngine.computeEmployerLedger(employer, settledTxs, "2026-03-31")
        assertEquals(0.0, settledLedger.remainingSalaryThisCycle, 0.01)
        assertEquals(0.0, settledLedger.currentNetDebt, 0.01)
        assertEquals(100000.0, settledLedger.totalSalaryEarned, 0.01)
    }

    @Test
    fun recurringMonthlyDateAdvancesCorrectly() {
        val jan28 = AccountingEngine.isoDateToRunMillis("2026-01-28")
        val next = AccountingEngine.advanceNextRunDate(RecurringFrequencies.MONTHLY, 28, jan28)
        assertEquals("2026-02-28", AccountingEngine.millisToIsoDate(next))
        val march = AccountingEngine.advanceNextRunDate(RecurringFrequencies.MONTHLY, 28, next)
        assertEquals("2026-03-28", AccountingEngine.millisToIsoDate(march))
    }
}
