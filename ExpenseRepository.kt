package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Account
import com.example.data.model.AccountingTags
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.Party
import com.example.data.model.PartyRoles
import com.example.data.model.RecurringFrequencies
import com.example.data.model.RecurringRule
import com.example.data.model.ReportConfig
import com.example.data.model.SavedReport
import com.example.data.model.Transaction
import com.example.data.model.UserSettings
import com.example.data.util.AccountingEngine
import com.example.data.util.Defaults
import com.example.data.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlin.math.round

class ExpenseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun accountsCol(uid: String) = userDoc(uid).collection("accounts")
    private fun categoriesCol(uid: String) = userDoc(uid).collection("categories")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun budgetsCol(uid: String) = userDoc(uid).collection("budgets")
    private fun reportsCol(uid: String) = userDoc(uid).collection("savedReports")
    private fun partiesCol(uid: String) = userDoc(uid).collection("parties")
    private fun recurringRulesCol(uid: String) = userDoc(uid).collection("recurringRules")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAccounts(userId: String): Flow<List<Account>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/accounts"
        emitAll(
            accountsCol(uid).snapshots()
                .map { it.toObjects(Account::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCategories(userId: String): Flow<List<Category>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/categories"
        emitAll(
            categoriesCol(uid).snapshots()
                .map { it.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<Transaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            transactionsCol(uid).snapshots()
                .map { it.toObjects(Transaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBudgets(userId: String): Flow<List<Budget>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/budgets"
        emitAll(
            budgetsCol(uid).snapshots()
                .map { it.toObjects(Budget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSavedReports(userId: String): Flow<List<SavedReport>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/savedReports"
        emitAll(
            reportsCol(uid).snapshots()
                .map { it.toObjects(SavedReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeParties(userId: String): Flow<List<Party>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/parties"
        emitAll(
            partiesCol(uid).snapshots()
                .map { it.toObjects(Party::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeRecurringRules(userId: String): Flow<List<RecurringRule>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/recurringRules"
        emitAll(
            recurringRulesCol(uid).snapshots()
                .map { it.toObjects(RecurringRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    /** Seeds starter categories & accounts on first-ever sign-in (without fake transactions). */
    suspend fun ensureStarterData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (snap.exists() && snap.getBoolean("seeded") == true) {
                return Result.success(Unit)
            }
            val batch = db.batch()
            if (!snap.exists()) {
                batch.set(
                    userDoc(uid),
                    mapOf(
                        "userId" to uid,
                        "currency" to "₹",
                        "theme" to "system",
                        "seeded" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            for (cat in Defaults.DEFAULT_CATEGORIES) {
                batch.set(categoriesCol(uid).document(cat.id), categoryCreateMap(uid, cat))
            }
            for (acc in Defaults.STARTER_ACCOUNTS) {
                batch.set(accountsCol(uid).document(acc.id), accountCreateMap(uid, acc))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(userId: String, currency: String? = null, theme: String? = null): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val validCurrency = currency?.trim()?.take(8)?.takeIf { it.isNotEmpty() }
            val validTheme = theme?.takeIf { it in listOf("system", "light", "dark") }
            if (!snap.exists()) {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "currency" to (validCurrency ?: "₹"),
                        "theme" to (validTheme ?: "system"),
                        "seeded" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (validCurrency != null) updates["currency"] = validCurrency
                if (validTheme != null) updates["theme"] = validTheme
                userDoc(uid).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(
        userId: String,
        tx: Transaction,
        isEdit: Boolean,
        isRecurringSettlement: Boolean = false,
        preloadedParties: List<Party>? = null,
        preloadedTransactions: List<Transaction>? = null
    ): Result<Unit> {
        val docId = if (isEdit && tx.id.isNotBlank()) tx.id else Formatters.generateId("tx")
        val path = "users/$userId/transactions/$docId"
        return try {
            val uid = requireUserId(userId)
            require(tx.type in listOf("expense", "income", "transfer")) { "Invalid transaction type" }
            val roundedAmount = round(tx.amount * 100.0) / 100.0
            require(roundedAmount > 0.0 && roundedAmount <= 1_000_000_000.0) { "Amount must be greater than zero" }
            require(tx.date.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid date format" }
            require(tx.accountId.isNotBlank()) { "Account is required" }

            val docRef = transactionsCol(uid).document(docId)
            val cleanSplits = sanitizeSplits(tx)
            val resolvedPrimaryCategory = when {
                tx.type == "transfer" -> null
                cleanSplits != null -> cleanSplits.maxByOrNull { (it["amount"] as? Double) ?: 0.0 }?.get("categoryId") as? String
                else -> tx.categoryId?.takeIf { it.isNotBlank() }?.take(128)
            }
            val resolvedPrimarySub = when {
                tx.type == "transfer" || cleanSplits != null -> null
                else -> tx.subCategoryId?.takeIf { it.isNotBlank() }?.take(128)
            }

            // Automatic Rule-Based Background Accounting (Rules A, B, C)
            val normalizedTx = tx.copy(
                id = docId,
                amount = roundedAmount,
                categoryId = resolvedPrimaryCategory,
                subCategoryId = resolvedPrimarySub
            )
            val resolvedTag = computeAutoAccountingTag(
                uid = uid,
                tx = normalizedTx,
                isRecurringSettlement = isRecurringSettlement,
                preloadedParties = preloadedParties,
                preloadedTransactions = preloadedTransactions
            )

            if (!isEdit) {
                val payload = transactionCreateMap(
                    uid,
                    normalizedTx.copy(accountingTag = resolvedTag),
                    cleanSplits
                )
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "type" to tx.type,
                    "amount" to roundedAmount,
                    "date" to tx.date,
                    "accountId" to tx.accountId.take(128),
                    "payer" to tx.payer.trim().take(100),
                    "payee" to tx.payee.trim().take(100),
                    "note" to tx.note.trim().take(500),
                    "accountingTag" to resolvedTag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["toAccountId"] = if (tx.type == "transfer" && !tx.toAccountId.isNullOrBlank()) {
                    tx.toAccountId.take(128)
                } else {
                    FieldValue.delete()
                }
                updates["categoryId"] = resolvedPrimaryCategory ?: FieldValue.delete()
                updates["subCategoryId"] = resolvedPrimarySub ?: FieldValue.delete()
                updates["splits"] = cleanSplits ?: FieldValue.delete()
                if (!tx.recurringRuleId.isNullOrBlank()) {
                    updates["recurringRuleId"] = tx.recurringRuleId.take(128)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun computeAutoAccountingTag(
        uid: String,
        tx: Transaction,
        isRecurringSettlement: Boolean,
        preloadedParties: List<Party>?,
        preloadedTransactions: List<Transaction>?
    ): String {
        if (tx.type == "transfer") return AccountingTags.NORMAL
        val relevantName = if (tx.type == "income") tx.payer.trim() else tx.payee.trim()
        if (relevantName.isEmpty() || relevantName.equals("Me", ignoreCase = true)) {
            return AccountingTags.NORMAL
        }
        val parties = preloadedParties ?: partiesCol(uid).get().await()
            .toObjects(Party::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val matchedEmployer = parties.firstOrNull {
            it.partyRole == PartyRoles.EMPLOYER && it.name.trim().equals(relevantName, ignoreCase = true)
        } ?: return AccountingTags.NORMAL

        val existingTxs = preloadedTransactions ?: transactionsCol(uid).get().await()
            .toObjects(Transaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return AccountingEngine.resolveAccountingTagForSave(
            tx = tx,
            parties = listOf(matchedEmployer),
            existingTransactions = existingTxs,
            isRecurringSettlement = isRecurringSettlement
        )
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID is blank" }
            transactionsCol(uid).document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAccount(userId: String, account: Account, isEdit: Boolean): Result<Unit> {
        val docId = if (isEdit && account.id.isNotBlank()) account.id else Formatters.generateId("acc")
        val path = "users/$userId/accounts/$docId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = account.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Account name is required" }
            require(account.type in listOf("cash", "bank", "card", "wallet", "savings")) { "Invalid account type" }
            val clampedBalance = account.openingBalance.coerceIn(-1_000_000_000.0, 1_000_000_000.0)
            val cleanColor = account.color.takeIf { it.matches(Regex("^#[0-9a-fA-F]{3,8}$")) } ?: "#3B82F6"

            val docRef = accountsCol(uid).document(docId)
            if (!isEdit) {
                docRef.set(accountCreateMap(uid, account.copy(name = cleanName, openingBalance = clampedBalance, color = cleanColor))).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to account.type,
                        "openingBalance" to clampedBalance,
                        "color" to cleanColor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(userId: String, accountId: String, allTransactions: List<Transaction>): Result<Unit> {
        val path = "users/$userId/accounts/$accountId"
        return try {
            val uid = requireUserId(userId)
            require(accountId.isNotBlank()) { "Account ID is blank" }
            val toDelete = allTransactions.filter { it.accountId == accountId || it.toAccountId == accountId }
            val ops = mutableListOf<() -> Unit>()
            toDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { tx -> batch.delete(transactionsCol(uid).document(tx.id)) }
                batch.commit().await()
            }
            accountsCol(uid).document(accountId).delete().await()
            ops.clear()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(userId: String, category: Category, isEdit: Boolean): Result<Unit> {
        val docId = if (isEdit && category.id.isNotBlank()) category.id else Formatters.generateId("cat")
        val path = "users/$userId/categories/$docId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = category.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Category name is required" }
            require(category.type in listOf("expense", "income")) { "Invalid category type" }
            val cleanColor = category.color.takeIf { it.matches(Regex("^#[0-9a-fA-F]{3,8}$")) } ?: "#0E8F6E"
            val cleanIcon = category.icon.trim().take(50).ifEmpty { "pricetag" }
            val cleanSubs = category.subs
                .filter { it.name.isNotBlank() }
                .take(50)
                .map { mapOf("id" to it.id.ifBlank { Formatters.generateId("sub") }, "name" to it.name.trim().take(60)) }

            val docRef = categoriesCol(uid).document(docId)
            if (!isEdit) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "type" to category.type,
                        "icon" to cleanIcon,
                        "color" to cleanColor,
                        "subs" to cleanSubs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to category.type,
                        "icon" to cleanIcon,
                        "color" to cleanColor,
                        "subs" to cleanSubs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(userId: String, categoryId: String, allTransactions: List<Transaction>): Result<Unit> {
        val path = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId(userId)
            require(categoryId.isNotBlank()) { "Category ID is blank" }
            val affected = allTransactions.filter { tx ->
                tx.categoryId == categoryId || tx.splits.any { it.categoryId == categoryId }
            }
            affected.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { tx ->
                    val remainingSplits = tx.splits.filter { it.categoryId != categoryId }
                    val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                    if (tx.splits.isNotEmpty()) {
                        if (remainingSplits.size >= 2) {
                            updates["splits"] = remainingSplits.map { sp ->
                                mutableMapOf<String, Any>(
                                    "categoryId" to sp.categoryId.take(128),
                                    "amount" to (round(sp.amount * 100.0) / 100.0)
                                ).apply {
                                    sp.subCategoryId?.takeIf { it.isNotBlank() }?.let { put("subCategoryId", it.take(128)) }
                                }
                            }
                            updates["categoryId"] = remainingSplits.maxByOrNull { it.amount }?.categoryId?.take(128)
                                ?: FieldValue.delete()
                            updates["subCategoryId"] = FieldValue.delete()
                        } else if (remainingSplits.size == 1) {
                            updates["splits"] = FieldValue.delete()
                            updates["categoryId"] = remainingSplits.first().categoryId.take(128)
                            updates["subCategoryId"] = remainingSplits.first().subCategoryId?.takeIf { it.isNotBlank() }?.take(128)
                                ?: FieldValue.delete()
                        } else {
                            updates["splits"] = FieldValue.delete()
                            updates["categoryId"] = FieldValue.delete()
                            updates["subCategoryId"] = FieldValue.delete()
                        }
                    } else if (tx.categoryId == categoryId) {
                        updates["categoryId"] = FieldValue.delete()
                        updates["subCategoryId"] = FieldValue.delete()
                    }
                    batch.update(transactionsCol(uid).document(tx.id), updates)
                }
                batch.commit().await()
            }
            budgetsCol(uid).document(categoryId).delete().await()
            categoriesCol(uid).document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setBudget(userId: String, categoryId: String, amount: Double): Result<Unit> {
        val path = "users/$userId/budgets/$categoryId"
        return try {
            val uid = requireUserId(userId)
            require(categoryId.isNotBlank()) { "Category ID required" }
            val rounded = round(amount * 100.0) / 100.0
            require(rounded > 0.0 && rounded <= 1_000_000_000.0) { "Budget amount must be positive" }
            val docRef = budgetsCol(uid).document(categoryId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "categoryId" to categoryId,
                        "amount" to rounded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "categoryId" to categoryId,
                        "amount" to rounded,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBudget(userId: String, categoryId: String): Result<Unit> {
        val path = "users/$userId/budgets/$categoryId"
        return try {
            val uid = requireUserId(userId)
            budgetsCol(uid).document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReport(userId: String, name: String, config: ReportConfig, existingId: String?): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: Formatters.generateId("rep")
        val path = "users/$userId/savedReports/$docId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Report name is required" }
            val docRef = reportsCol(uid).document(docId)
            val exists = if (existingId != null) docRef.get().await().exists() else false
            val validTypes = config.types.filter { it == "expense" || it == "income" }.ifEmpty { listOf("expense", "income") }

            if (!exists) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "title" to cleanName,
                    "period" to config.period,
                    "fromDate" to config.fromDate?.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) },
                    "toDate" to config.toDate?.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) },
                    "types" to validTypes,
                    "categoryIds" to config.categoryIds.take(100),
                    "subIds" to config.subIds.take(200),
                    "accountIds" to config.accountIds.take(100),
                    "payers" to config.payers.take(100),
                    "payees" to config.payees.take(100),
                    "minAmount" to config.minAmount?.coerceIn(0.0, 1_000_000_000.0),
                    "maxAmount" to config.maxAmount?.coerceIn(0.0, 1_000_000_000.0),
                    "keyword" to config.keyword.trim().take(120),
                    "groupBy" to config.groupBy,
                    "metric" to config.metric,
                    "sort" to config.sort,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "title" to cleanName,
                    "period" to config.period,
                    "fromDate" to (config.fromDate?.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) } ?: FieldValue.delete()),
                    "toDate" to (config.toDate?.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) } ?: FieldValue.delete()),
                    "types" to validTypes,
                    "categoryIds" to config.categoryIds.take(100),
                    "subIds" to config.subIds.take(200),
                    "accountIds" to config.accountIds.take(100),
                    "payers" to config.payers.take(100),
                    "payees" to config.payees.take(100),
                    "minAmount" to (config.minAmount?.coerceIn(0.0, 1_000_000_000.0) ?: FieldValue.delete()),
                    "maxAmount" to (config.maxAmount?.coerceIn(0.0, 1_000_000_000.0) ?: FieldValue.delete()),
                    "keyword" to config.keyword.trim().take(120),
                    "groupBy" to config.groupBy,
                    "metric" to config.metric,
                    "sort" to config.sort,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(userId: String, reportId: String): Result<Unit> {
        val path = "users/$userId/savedReports/$reportId"
        return try {
            val uid = requireUserId(userId)
            reportsCol(uid).document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertParty(
        userId: String,
        party: Party,
        isEdit: Boolean,
        previousName: String? = null,
        allTransactions: List<Transaction> = emptyList()
    ): Result<Unit> {
        val docId = if (isEdit && party.id.isNotBlank()) party.id else Formatters.generateId("pty")
        val path = "users/$userId/parties/$docId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = party.name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Name is required" }
            require(!cleanName.equals("Me", ignoreCase = true)) { "Please enter another person or merchant name" }
            val cleanRole = party.role.takeIf { it in listOf("payer", "payee", "both") } ?: "both"
            val cleanPartyRole = party.partyRole.takeIf { it in PartyRoles.ALL } ?: PartyRoles.REGULAR
            val clampedSalary = if (cleanPartyRole == PartyRoles.EMPLOYER) {
                (round(party.expectedMonthlySalary * 100.0) / 100.0).coerceIn(0.0, 1_000_000_000.0)
            } else {
                0.0
            }
            val clampedCycleDay = party.salaryCycleDay.coerceIn(1, 28)
            val clampedOpening = if (cleanPartyRole == PartyRoles.REGULAR) {
                0.0
            } else {
                (round(party.openingBalance * 100.0) / 100.0).coerceIn(-1_000_000_000.0, 1_000_000_000.0)
            }
            val cleanColor = party.color.takeIf { it.matches(Regex("^#[0-9a-fA-F]{3,8}$")) } ?: "#0E8F6E"
            val cleanNote = party.note.trim().take(200)

            val docRef = partiesCol(uid).document(docId)
            if (!isEdit) {
                docRef.set(
                    partyCreateMap(
                        uid,
                        party.copy(
                            name = cleanName,
                            role = cleanRole,
                            partyRole = cleanPartyRole,
                            expectedMonthlySalary = clampedSalary,
                            salaryCycleDay = clampedCycleDay,
                            openingBalance = clampedOpening,
                            color = cleanColor,
                            note = cleanNote
                        )
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "role" to cleanRole,
                        "partyRole" to cleanPartyRole,
                        "expectedMonthlySalary" to clampedSalary,
                        "salaryCycleDay" to clampedCycleDay,
                        "openingBalance" to clampedOpening,
                        "color" to cleanColor,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // If renamed, propagate the new name to existing transactions so balances & ledgers stay unified
            val oldTrim = previousName?.trim().orEmpty()
            if (oldTrim.isNotEmpty() && !oldTrim.equals(cleanName, ignoreCase = true)) {
                val affected = allTransactions.filter {
                    it.payer.equals(oldTrim, ignoreCase = true) || it.payee.equals(oldTrim, ignoreCase = true)
                }
                affected.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { tx ->
                        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                        if (tx.payer.equals(oldTrim, ignoreCase = true)) updates["payer"] = cleanName
                        if (tx.payee.equals(oldTrim, ignoreCase = true)) updates["payee"] = cleanName
                        batch.update(transactionsCol(uid).document(tx.id), updates)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteParty(userId: String, partyId: String): Result<Unit> {
        val path = "users/$userId/parties/$partyId"
        return try {
            val uid = requireUserId(userId)
            require(partyId.isNotBlank()) { "Party ID is blank" }
            partiesCol(uid).document(partyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRecurringRule(userId: String, rule: RecurringRule, isEdit: Boolean): Result<Unit> {
        val docId = if (isEdit && rule.id.isNotBlank()) rule.id else Formatters.generateId("rec")
        val path = "users/$userId/recurringRules/$docId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = rule.title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Title is required" }
            require(rule.type in listOf("expense", "income")) { "Invalid recurring rule type" }
            val roundedAmount = (round(rule.amount * 100.0) / 100.0).coerceIn(0.0, 1_000_000_000.0)
            require(rule.accountId.isNotBlank()) { "Account is required" }
            val cleanFreq = rule.frequency.takeIf { it in RecurringFrequencies.ALL } ?: RecurringFrequencies.MONTHLY
            val cleanDay = rule.dayOfMonth.coerceIn(1, 28)
            val cleanNextRun = rule.nextRunDate.coerceAtLeast(0L)
            val cleanPartyName = rule.partyName.trim().take(100)
            val cleanCatId = rule.categoryId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
            val cleanPartyId = rule.partyId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)

            val docRef = recurringRulesCol(uid).document(docId)
            if (!isEdit) {
                docRef.set(
                    recurringRuleCreateMap(
                        uid,
                        rule.copy(
                            title = cleanTitle,
                            amount = roundedAmount,
                            categoryId = cleanCatId,
                            accountId = rule.accountId.take(128),
                            partyId = cleanPartyId,
                            partyName = cleanPartyName,
                            frequency = cleanFreq,
                            dayOfMonth = cleanDay,
                            nextRunDate = cleanNextRun
                        )
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "type" to rule.type,
                    "amount" to roundedAmount,
                    "accountId" to rule.accountId.take(128),
                    "partyName" to cleanPartyName,
                    "frequency" to cleanFreq,
                    "dayOfMonth" to cleanDay,
                    "nextRunDate" to cleanNextRun,
                    "active" to rule.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["categoryId"] = cleanCatId ?: FieldValue.delete()
                updates["partyId"] = cleanPartyId ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRecurringRuleActive(userId: String, ruleId: String, active: Boolean): Result<Unit> {
        val path = "users/$userId/recurringRules/$ruleId"
        return try {
            val uid = requireUserId(userId)
            require(ruleId.isNotBlank()) { "Rule ID is blank" }
            recurringRulesCol(uid).document(ruleId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringRule(userId: String, ruleId: String): Result<Unit> {
        val path = "users/$userId/recurringRules/$ruleId"
        return try {
            val uid = requireUserId(userId)
            require(ruleId.isNotBlank()) { "Rule ID is blank" }
            recurringRulesCol(uid).document(ruleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Checks all active recurring rules where [nowMillis] >= nextRunDate, posts due transactions
     * through the exact same auto-accounting logic (including Employer remaining salary calculation),
     * and advances nextRunDate to the next scheduled cycle.
     */
    suspend fun processDueRecurringRules(
        userId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> = recurringMutex.withLock {
        val path = "users/$userId/recurringRules"
        return try {
            val uid = requireUserId(userId)
            val activeRules = recurringRulesCol(uid)
                .whereEqualTo("active", true)
                .get()
                .await()
                .toObjects(RecurringRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.nextRunDate in 1L..nowMillis }

            if (activeRules.isEmpty()) {
                return Result.success(0)
            }

            val parties = partiesCol(uid).get().await()
                .toObjects(Party::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val accounts = accountsCol(uid).get().await()
                .toObjects(Account::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val workingTxs = transactionsCol(uid).get().await()
                .toObjects(Transaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .toMutableList()

            val fallbackAccountId = accounts.firstOrNull()?.id.orEmpty()
            var postedCount = 0

            for (rule in activeRules) {
                val resolvedAccountId = rule.accountId.takeIf { id ->
                    id.isNotBlank() && accounts.any { it.id == id }
                } ?: fallbackAccountId
                if (resolvedAccountId.isBlank()) continue

                val linkedParty = rule.partyId?.let { pid -> parties.firstOrNull { it.id == pid } }
                    ?: rule.partyName.takeIf { it.isNotBlank() }?.let { pname ->
                        parties.firstOrNull { it.name.equals(pname, ignoreCase = true) }
                    }
                val resolvedPartyName = linkedParty?.name ?: rule.partyName.trim()
                val isEmployerSalaryRule = rule.type == "income" &&
                    linkedParty != null &&
                    linkedParty.partyRole == PartyRoles.EMPLOYER &&
                    linkedParty.expectedMonthlySalary > 0.0

                var cursorRunMillis = rule.nextRunDate
                var iterations = 0

                while (cursorRunMillis in 1L..nowMillis && iterations < MAX_CATCHUP_OCCURRENCES) {
                    val runIso = AccountingEngine.millisToIsoDate(cursorRunMillis)
                    val amountToPost = if (isEmployerSalaryRule && linkedParty != null) {
                        AccountingEngine.computeRemainingEmployerSalary(
                            party = linkedParty,
                            existingTransactions = workingTxs,
                            asOfIso = runIso
                        )
                    } else {
                        rule.amount
                    }

                    if (amountToPost > 0.005) {
                        val txId = Formatters.generateId("tx")
                        val newTx = Transaction(
                            id = txId,
                            userId = uid,
                            type = rule.type,
                            amount = round(amountToPost * 100.0) / 100.0,
                            date = runIso,
                            accountId = resolvedAccountId,
                            categoryId = rule.categoryId,
                            payer = if (rule.type == "income") resolvedPartyName else "Me",
                            payee = if (rule.type == "expense") resolvedPartyName else "Me",
                            note = if (isEmployerSalaryRule) "${rule.title} (Auto salary settlement)" else "${rule.title} (Auto recurring)",
                            recurringRuleId = rule.id
                        )
                        val saveRes = saveTransaction(
                            userId = uid,
                            tx = newTx,
                            isEdit = false,
                            isRecurringSettlement = isEmployerSalaryRule,
                            preloadedParties = parties,
                            preloadedTransactions = workingTxs
                        )
                        if (saveRes.isSuccess) {
                            postedCount++
                            val tag = AccountingEngine.resolveAccountingTagForSave(
                                tx = newTx,
                                parties = parties,
                                existingTransactions = workingTxs,
                                isRecurringSettlement = isEmployerSalaryRule
                            )
                            workingTxs.add(newTx.copy(accountingTag = tag))
                        } else {
                            break
                        }
                    }

                    cursorRunMillis = AccountingEngine.advanceNextRunDate(
                        frequency = rule.frequency,
                        dayOfMonth = rule.dayOfMonth,
                        currentRunMillis = cursorRunMillis
                    )
                    iterations++

                    // Persist nextRunDate immediately so each processed occurrence is idempotent
                    recurringRulesCol(uid).document(rule.id).update(
                        mapOf(
                            "nextRunDate" to cursorRunMillis,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(postedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllTransactionsAndBudgets(userId: String): Result<Unit> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val txDocs = transactionsCol(uid).get().await().documents
            val budgetDocs = budgetsCol(uid).get().await().documents
            val reportDocs = reportsCol(uid).get().await().documents
            val allRefs = txDocs.map { it.reference } + budgetDocs.map { it.reference } + reportDocs.map { it.reference }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun loadSampleData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            // Clear existing collections first
            val existingRefs = transactionsCol(uid).get().await().documents.map { it.reference } +
                budgetsCol(uid).get().await().documents.map { it.reference } +
                reportsCol(uid).get().await().documents.map { it.reference } +
                partiesCol(uid).get().await().documents.map { it.reference } +
                recurringRulesCol(uid).get().await().documents.map { it.reference } +
                accountsCol(uid).get().await().documents.map { it.reference } +
                categoriesCol(uid).get().await().documents.map { it.reference }
            existingRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            // Seed categories, sample accounts, sample budgets, sample parties & recurring rules
            run {
                val batch = db.batch()
                for (cat in Defaults.DEFAULT_CATEGORIES) {
                    batch.set(categoriesCol(uid).document(cat.id), categoryCreateMap(uid, cat))
                }
                for (acc in Defaults.SAMPLE_ACCOUNTS) {
                    batch.set(accountsCol(uid).document(acc.id), accountCreateMap(uid, acc))
                }
                for (b in Defaults.SAMPLE_BUDGETS) {
                    batch.set(
                        budgetsCol(uid).document(b.categoryId),
                        mapOf(
                            "userId" to uid,
                            "categoryId" to b.categoryId,
                            "amount" to b.amount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val sampleParties = listOf(
                    Party(
                        id = "pty_employer",
                        name = "Acme Corp",
                        role = "payer",
                        partyRole = PartyRoles.EMPLOYER,
                        expectedMonthlySalary = 85000.0,
                        salaryCycleDay = 1,
                        openingBalance = 0.0,
                        color = "#0E8F6E",
                        note = "Primary monthly employer"
                    ),
                    Party(
                        id = "pty_spouse",
                        name = "Spouse",
                        role = "both",
                        partyRole = PartyRoles.CREDIT_PARTY,
                        openingBalance = 0.0,
                        color = "#EC4899",
                        note = "Shared household Khata"
                    ),
                    Party(
                        id = "pty_friend",
                        name = "Friend",
                        role = "both",
                        partyRole = PartyRoles.CREDIT_PARTY,
                        openingBalance = 500.0,
                        color = "#3B82F6",
                        note = "Split movies & outings"
                    ),
                    Party(
                        id = "pty_ravi",
                        name = "Ravi",
                        role = "payer",
                        partyRole = PartyRoles.REGULAR,
                        openingBalance = 0.0,
                        color = "#06B6D4",
                        note = "Equipment rental"
                    ),
                    Party(
                        id = "pty_landlord",
                        name = "Mr. Sharma (Landlord)",
                        role = "payee",
                        partyRole = PartyRoles.REGULAR,
                        openingBalance = 0.0,
                        color = "#8B5CF6",
                        note = "Monthly house rent"
                    )
                )
                for (pty in sampleParties) {
                    batch.set(partiesCol(uid).document(pty.id), partyCreateMap(uid, pty))
                }

                val nextMonthRun = AccountingEngine.advanceNextRunDate(
                    RecurringFrequencies.MONTHLY,
                    1,
                    System.currentTimeMillis()
                )
                val sampleRecurring = listOf(
                    RecurringRule(
                        id = "rec_salary",
                        title = "Monthly Salary",
                        type = "income",
                        amount = 85000.0,
                        categoryId = "salary",
                        accountId = "a_bank",
                        partyId = "pty_employer",
                        partyName = "Acme Corp",
                        frequency = RecurringFrequencies.MONTHLY,
                        dayOfMonth = 1,
                        nextRunDate = nextMonthRun,
                        active = true
                    ),
                    RecurringRule(
                        id = "rec_rent",
                        title = "House Rent",
                        type = "expense",
                        amount = 18000.0,
                        categoryId = "bills",
                        accountId = "a_bank",
                        partyId = "pty_landlord",
                        partyName = "Mr. Sharma (Landlord)",
                        frequency = RecurringFrequencies.MONTHLY,
                        dayOfMonth = 5,
                        nextRunDate = AccountingEngine.advanceNextRunDate(
                            RecurringFrequencies.MONTHLY,
                            5,
                            System.currentTimeMillis()
                        ),
                        active = true
                    )
                )
                for (rule in sampleRecurring) {
                    batch.set(recurringRulesCol(uid).document(rule.id), recurringRuleCreateMap(uid, rule))
                }
                batch.commit().await()
            }

            // Seed sample transactions in batches
            val sampleTxs = Defaults.generateSampleTransactions(uid)
            sampleTxs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { tx ->
                    batch.set(transactionsCol(uid).document(tx.id), transactionCreateMap(uid, tx))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun accountCreateMap(uid: String, acc: Account): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to acc.name.trim().take(80),
        "type" to acc.type,
        "openingBalance" to acc.openingBalance,
        "color" to acc.color,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun categoryCreateMap(uid: String, cat: Category): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to cat.name.trim().take(80),
        "type" to cat.type,
        "icon" to cat.icon,
        "color" to cat.color,
        "subs" to cat.subs.take(50).map { mapOf("id" to it.id, "name" to it.name) },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun partyCreateMap(uid: String, party: Party): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to party.name.trim().take(100),
        "role" to party.role,
        "partyRole" to (party.partyRole.takeIf { it in PartyRoles.ALL } ?: PartyRoles.REGULAR),
        "expectedMonthlySalary" to if (party.partyRole == PartyRoles.EMPLOYER) party.expectedMonthlySalary.coerceAtLeast(0.0) else 0.0,
        "salaryCycleDay" to party.salaryCycleDay.coerceIn(1, 28),
        "openingBalance" to party.openingBalance,
        "color" to party.color,
        "note" to party.note.trim().take(200),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun recurringRuleCreateMap(uid: String, rule: RecurringRule): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "title" to rule.title.trim().take(100),
            "type" to rule.type,
            "amount" to rule.amount,
            "categoryId" to rule.categoryId?.takeIf { it.isNotBlank() }?.take(128),
            "accountId" to rule.accountId.take(128),
            "partyId" to rule.partyId?.takeIf { it.isNotBlank() }?.take(128),
            "partyName" to rule.partyName.trim().take(100),
            "frequency" to (rule.frequency.takeIf { it in RecurringFrequencies.ALL } ?: RecurringFrequencies.MONTHLY),
            "dayOfMonth" to rule.dayOfMonth.coerceIn(1, 28),
            "nextRunDate" to rule.nextRunDate.coerceAtLeast(0L),
            "active" to rule.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun sanitizeSplits(tx: Transaction): List<Map<String, Any>>? {
        if (tx.type == "transfer" || tx.splits.size < 2) return null
        val cleaned = tx.splits.take(20).mapNotNull { sp ->
            val catId = sp.categoryId.trim().take(128)
            val amt = round(sp.amount * 100.0) / 100.0
            if (catId.isEmpty() || amt <= 0.0 || amt > 1_000_000_000.0) return@mapNotNull null
            val map = mutableMapOf<String, Any>(
                "categoryId" to catId,
                "amount" to amt
            )
            sp.subCategoryId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                map["subCategoryId"] = it.take(128)
            }
            map
        }
        return if (cleaned.size >= 2) cleaned else null
    }

    private fun transactionCreateMap(
        uid: String,
        tx: Transaction,
        precomputedSplits: List<Map<String, Any>>? = sanitizeSplits(tx)
    ): Map<String, Any> {
        val validTag = tx.accountingTag.takeIf { it in AccountingTags.ALL } ?: AccountingTags.NORMAL
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "type" to tx.type,
            "amount" to tx.amount,
            "date" to tx.date,
            "accountId" to tx.accountId.take(128),
            "toAccountId" to if (tx.type == "transfer") tx.toAccountId?.takeIf { it.isNotBlank() }?.take(128) else null,
            "categoryId" to if (tx.type != "transfer") tx.categoryId?.takeIf { it.isNotBlank() }?.take(128) else null,
            "subCategoryId" to if (tx.type != "transfer" && precomputedSplits == null) tx.subCategoryId?.takeIf { it.isNotBlank() }?.take(128) else null,
            "splits" to precomputedSplits,
            "payer" to tx.payer.trim().take(100),
            "payee" to tx.payee.trim().take(100),
            "note" to tx.note.trim().take(500),
            "accountingTag" to validTag,
            "recurringRuleId" to tx.recurringRuleId?.takeIf { it.isNotBlank() }?.take(128),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private companion object {
        const val MAX_CATCHUP_OCCURRENCES = 12
        val recurringMutex = Mutex()
    }
}
