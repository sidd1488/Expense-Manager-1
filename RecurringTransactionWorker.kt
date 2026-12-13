package com.example.data.worker

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.firebase.ExpenseRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Daily background WorkManager worker that processes due recurring transactions for the
 * currently signed-in user through the same Repository auto-accounting logic.
 */
class RecurringTransactionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.success()
        }
        return try {
            val repository = ExpenseRepository(applicationContext)
            val result = repository.processDueRecurringRules(uid)
            result.fold(
                onSuccess = { posted ->
                    Log.i(TAG, "Processed due recurring rules: $posted transaction(s) posted.")
                    Result.success()
                },
                onFailure = { err ->
                    Log.w(TAG, "Recurring worker failed; will retry", err)
                    Result.retry()
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error in RecurringTransactionWorker", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "RecurringTxWorker"
        private const val UNIQUE_WORK_NAME = "expense_manager_recurring_daily"

        fun scheduleDaily(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<RecurringTransactionWorker>(1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
