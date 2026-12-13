package com.example.data.util

import com.example.data.model.Account
import com.example.data.model.AccountTypeOption
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.SubCategory
import com.example.data.model.Transaction
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Defaults {
    val ACCOUNT_TYPES = listOf(
        AccountTypeOption("cash", "Cash", "cash"),
        AccountTypeOption("bank", "Bank", "business"),
        AccountTypeOption("card", "Credit card", "card"),
        AccountTypeOption("wallet", "Wallet", "wallet"),
        AccountTypeOption("savings", "Savings", "diamond")
    )

    private fun cat(
        id: String,
        name: String,
        icon: String,
        color: String,
        type: String,
        subNames: List<String>
    ): Category = Category(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = type,
        subs = subNames.map { s ->
            SubCategory(
                id = "${id}_${s.lowercase().replace(Regex("[^a-z0-9]+"), "")}",
                name = s
            )
        }
    )

    val DEFAULT_CATEGORIES: List<Category> = listOf(
        cat("food", "Food & Dining", "restaurant", "#F97316", "expense", listOf("Groceries", "Restaurants", "Coffee & Snacks", "Delivery", "Alcohol")),
        cat("transport", "Transport", "car", "#3B82F6", "expense", listOf("Fuel", "Public Transport", "Taxi & Cab", "Parking", "Vehicle Service")),
        cat("housing", "Housing", "home", "#8B5CF6", "expense", listOf("Rent", "Maintenance", "Furnishing", "Property Tax")),
        cat("utilities", "Utilities", "bulb", "#EAB308", "expense", listOf("Electricity", "Water", "Internet", "Mobile", "Cooking Gas")),
        cat("shopping", "Shopping", "bag-handle", "#EC4899", "expense", listOf("Clothing", "Electronics", "Home Goods", "Accessories")),
        cat("health", "Health", "medkit", "#EF4444", "expense", listOf("Doctor", "Medicines", "Health Insurance", "Fitness")),
        cat("fun", "Entertainment", "film", "#14B8A6", "expense", listOf("Movies", "Subscriptions", "Games", "Events")),
        cat("edu", "Education", "school", "#6366F1", "expense", listOf("Tuition", "Books", "Courses")),
        cat("travel", "Travel", "airplane", "#06B6D4", "expense", listOf("Flights", "Hotels", "Sightseeing")),
        cat("care", "Personal Care", "cut", "#F472B6", "expense", listOf("Salon", "Spa", "Cosmetics")),
        cat("family", "Family & Kids", "people", "#84CC16", "expense", listOf("School Fees", "Toys", "Childcare")),
        cat("gifts", "Gifts & Donations", "gift", "#D946EF", "expense", listOf("Gifts", "Charity")),
        cat("fees", "Bills & Fees", "receipt", "#64748B", "expense", listOf("Bank Charges", "Taxes", "Insurance")),
        cat("otherx", "Other Expense", "ellipsis-horizontal", "#94A3B8", "expense", listOf("Miscellaneous")),
        cat("salary", "Salary", "briefcase", "#16A34A", "income", listOf("Base Pay", "Bonus", "Overtime")),
        cat("business", "Business", "storefront", "#059669", "income", listOf("Sales", "Services", "Freelance")),
        cat("invest", "Investments", "trending-up", "#0D9488", "income", listOf("Dividends", "Interest", "Capital Gains")),
        cat("rental", "Rental Income", "key", "#65A30D", "income", listOf("House Rent", "Equipment")),
        cat("refund", "Refunds", "refresh-outline", "#0EA5E9", "income", listOf("Purchase Refund", "Tax Refund")),
        cat("otheri", "Other Income", "cash", "#22C55E", "income", listOf("Gift Received", "Miscellaneous"))
    )

    val STARTER_ACCOUNTS: List<Account> = listOf(
        Account(id = "a_cash", name = "Cash", type = "cash", openingBalance = 0.0, color = "#16A34A"),
        Account(id = "a_bank", name = "Bank Account", type = "bank", openingBalance = 0.0, color = "#3B82F6"),
        Account(id = "a_card", name = "Credit Card", type = "card", openingBalance = 0.0, color = "#EF4444"),
        Account(id = "a_wallet", name = "Digital Wallet", type = "wallet", openingBalance = 0.0, color = "#8B5CF6")
    )

    val SAMPLE_ACCOUNTS: List<Account> = listOf(
        Account(id = "a_cash", name = "Cash", type = "cash", openingBalance = 5000.0, color = "#16A34A"),
        Account(id = "a_bank", name = "Bank Account", type = "bank", openingBalance = 40000.0, color = "#3B82F6"),
        Account(id = "a_card", name = "Credit Card", type = "card", openingBalance = 0.0, color = "#EF4444"),
        Account(id = "a_wallet", name = "Digital Wallet", type = "wallet", openingBalance = 1500.0, color = "#8B5CF6")
    )

    val SAMPLE_BUDGETS: List<Budget> = listOf(
        Budget(id = "food", categoryId = "food", amount = 12000.0),
        Budget(id = "transport", categoryId = "transport", amount = 6000.0),
        Budget(id = "shopping", categoryId = "shopping", amount = 8000.0),
        Budget(id = "fun", categoryId = "fun", amount = 2500.0)
    )

    private data class SeedSpec(
        val catId: String,
        val subName: String,
        val payees: List<String>,
        val min: Int,
        val max: Int,
        val perMonth: Int,
        val accounts: List<String> = listOf("a_cash", "a_card", "a_wallet"),
        val payers: List<String> = listOf("Me")
    )

    private val SEED_SPECS = listOf(
        SeedSpec("food", "Groceries", listOf("FreshMart", "Big Bazaar", "Local Vegetable Market"), 400, 2500, 7, payers = listOf("Me", "Me", "Spouse")),
        SeedSpec("food", "Restaurants", listOf("Pizza Palace", "Spice Garden", "Burger Hub"), 500, 2200, 4, accounts = listOf("a_card", "a_cash")),
        SeedSpec("food", "Coffee & Snacks", listOf("Brew Cafe", "Chai Point"), 80, 400, 8, accounts = listOf("a_wallet", "a_cash")),
        SeedSpec("food", "Delivery", listOf("QuickEats", "FoodNow"), 250, 900, 4, accounts = listOf("a_wallet", "a_card")),
        SeedSpec("transport", "Fuel", listOf("City Petrol Pump", "Shell Station"), 1000, 2500, 2, accounts = listOf("a_card", "a_cash")),
        SeedSpec("transport", "Taxi & Cab", listOf("RideGo", "City Cabs"), 120, 700, 4, accounts = listOf("a_wallet")),
        SeedSpec("transport", "Parking", listOf("Mall Parking"), 30, 150, 2, accounts = listOf("a_cash")),
        SeedSpec("utilities", "Mobile", listOf("Airtel"), 499, 499, 1, accounts = listOf("a_bank")),
        SeedSpec("utilities", "Internet", listOf("FiberNet"), 999, 999, 1, accounts = listOf("a_bank")),
        SeedSpec("utilities", "Electricity", listOf("State Power Board"), 1200, 2600, 1, accounts = listOf("a_bank")),
        SeedSpec("housing", "Rent", listOf("Mr. Sharma (Landlord)"), 15000, 15000, 1, accounts = listOf("a_bank")),
        SeedSpec("shopping", "Clothing", listOf("Trends Store", "Fashion Hub"), 800, 4000, 2, accounts = listOf("a_card"), payers = listOf("Me", "Spouse")),
        SeedSpec("shopping", "Electronics", listOf("Digital World"), 1500, 9000, 1, accounts = listOf("a_card")),
        SeedSpec("health", "Medicines", listOf("CareWell Pharmacy"), 150, 900, 2, accounts = listOf("a_cash", "a_wallet")),
        SeedSpec("health", "Fitness", listOf("FitZone Gym"), 1500, 1500, 1, accounts = listOf("a_bank")),
        SeedSpec("fun", "Subscriptions", listOf("StreamFlix", "MusicBox"), 199, 649, 2, accounts = listOf("a_card")),
        SeedSpec("fun", "Movies", listOf("Cineplex"), 400, 1200, 1, accounts = listOf("a_wallet"), payers = listOf("Me", "Friend")),
        SeedSpec("family", "School Fees", listOf("Sunrise Public School"), 4500, 4500, 1, accounts = listOf("a_bank"), payers = listOf("Spouse")),
        SeedSpec("gifts", "Charity", listOf("Hope Foundation"), 300, 1000, 1, accounts = listOf("a_wallet")),
        SeedSpec("care", "Salon", listOf("Style Studio"), 300, 900, 1, accounts = listOf("a_cash"))
    )

    fun generateSampleTransactions(userId: String): List<Transaction> {
        var seed = 20261113L
        fun nextRand(): Double {
            seed = (1664525L * seed + 1013904223L) and 0xFFFFFFFFL
            return seed.toDouble() / 4294967296.0
        }
        fun <T> pick(list: List<T>): T = list[(nextRand() * list.size).toInt().coerceIn(0, list.lastIndex)]
        fun randAmt(minV: Int, maxV: Int): Double = (10 * ((minV + nextRand() * (maxV - minV)) / 10.0).roundToInt()).toDouble()

        val result = mutableListOf<Transaction>()
        val todayStr = Formatters.todayIso()
        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val nowDay = now.get(Calendar.DAY_OF_MONTH)
        var counter = 0

        fun mkTx(
            type: String = "expense",
            amount: Double,
            date: String,
            accountId: String,
            toAccountId: String? = null,
            categoryId: String? = null,
            subCategoryId: String? = null,
            payer: String = "Me",
            payee: String = "",
            note: String = ""
        ): Transaction = Transaction(
            id = "seed_${counter++}",
            userId = userId,
            type = type,
            amount = amount,
            date = date,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            subCategoryId = subCategoryId,
            payer = payer,
            payee = payee,
            note = note
        )

        for (offset in 3 downTo 0) {
            val cal = Calendar.getInstance().apply {
                clear()
                set(nowYear, nowMonth - offset, 1)
            }
            val yr = cal.get(Calendar.YEAR)
            val mo1 = cal.get(Calendar.MONTH) + 1
            val maxDay = if (offset == 0) nowDay else cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            fun dayIso(d: Int): String = Formatters.toIso(yr, mo1, max(1, min(d, maxDay)))

            if (offset > 0 || nowDay >= 1) {
                result.add(mkTx("income", 62000.0, dayIso(1), "a_bank", categoryId = "salary", subCategoryId = "salary_basepay", payer = "Acme Corp", payee = "Me", note = "Monthly salary"))
            }
            if (offset > 0 && offset % 2 == 1) {
                result.add(mkTx("income", 9000.0, dayIso(12), "a_bank", categoryId = "salary", subCategoryId = "salary_bonus", payer = "Acme Corp", payee = "Me", note = "Performance bonus"))
            }
            result.add(mkTx("income", randAmt(5000, 14000), dayIso(ceil(20 * nextRand()).toInt() + 3), "a_bank", categoryId = "business", subCategoryId = "business_freelance", payer = pick(listOf("Pixel Studio", "Nova Labs", "GreenLeaf Co")), payee = "Me", note = "Freelance project"))
            result.add(mkTx("income", randAmt(700, 1800), dayIso(ceil(20 * nextRand()).toInt() + 5), "a_bank", categoryId = "invest", subCategoryId = "invest_dividends", payer = "Mutual Fund", payee = "Me", note = "Dividend"))
            if (offset % 2 == 0) {
                result.add(mkTx("income", 2500.0, dayIso(8), "a_cash", categoryId = "rental", subCategoryId = "rental_equipment", payer = "Ravi", payee = "Spouse", note = "Equipment rent"))
            }

            for (spec in SEED_SPECS) {
                val category = DEFAULT_CATEGORIES.firstOrNull { it.id == spec.catId } ?: continue
                val sub = category.subs.firstOrNull { it.name == spec.subName }
                repeat(spec.perMonth) {
                    val d = dayIso(if (spec.perMonth == 1) ceil(5 * nextRand()).toInt() + 2 else ceil(nextRand() * maxDay).toInt())
                    if (d <= todayStr) {
                        result.add(
                            mkTx(
                                type = "expense",
                                amount = randAmt(spec.min, spec.max),
                                date = d,
                                accountId = pick(spec.accounts),
                                categoryId = category.id,
                                subCategoryId = sub?.id,
                                payer = pick(spec.payers),
                                payee = pick(spec.payees),
                                note = ""
                            )
                        )
                    }
                }
            }

            if (offset > 0 || nowDay > 10) {
                result.add(mkTx("transfer", 5000.0, dayIso(10), "a_bank", toAccountId = "a_cash", payer = "Me", payee = "Me", note = "ATM withdrawal"))
            }
            if (offset > 0) {
                result.add(mkTx("transfer", randAmt(8000, 20000), dayIso(20), "a_bank", toAccountId = "a_card", payer = "Me", payee = "Credit Card", note = "Card bill payment"))
            }
        }
        return result
    }
}
