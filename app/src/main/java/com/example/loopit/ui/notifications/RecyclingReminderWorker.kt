package com.example.loopit.ui.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.loopit.data.local.LoopitDatabase
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/** A weekly reminder is only sent if the signed-in user's preference is enabled. */
class RecyclingReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val userId = inputData.getString(KEY_USER_ID).orEmpty()
        if (userId.isBlank() || !RecyclingSession.isActiveUser(applicationContext, userId)) {
            return Result.success()
        }
        return try {
            val db = LoopitDatabase.getDatabase(applicationContext)
            val user = db.userDao().getById(userId) ?: return Result.success()
            if (!user.remindersEnabled) return Result.success()

            val last = db.recyclingRecordDao().latestRecycledAt(userId)
            val elapsed = System.currentTimeMillis() - (last ?: 0L)
            if (elapsed >= TimeUnit.DAYS.toMillis(7) &&
                RecyclingSession.isActiveUser(applicationContext, userId)
            ) {
                LoopitNotificationSender.recyclingReminder(applicationContext, userId)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_USER_ID = "user_id"
    }
}

object RecyclingReminderScheduler {
    fun sync(context: Context, userId: String, enabled: Boolean) {
        val manager = WorkManager.getInstance(context.applicationContext)
        val workName = "loopit_weekly_recycling_$userId"
        if (!enabled) {
            manager.cancelUniqueWork(workName)
            return
        }
        val request = PeriodicWorkRequestBuilder<RecyclingReminderWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(7, TimeUnit.DAYS)
            .setInputData(androidx.work.workDataOf(RecyclingReminderWorker.KEY_USER_ID to userId))
            .build()
        manager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
