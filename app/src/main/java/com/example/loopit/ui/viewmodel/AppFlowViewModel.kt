package com.example.loopit.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.ui.notifications.LoopitNotificationSender
import com.example.loopit.ui.notifications.RecyclingReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext

class AppFlowViewModel(application: Application) :
    AndroidViewModel(application) {

    private val context = application.applicationContext
    private val db = LoopitDatabase.getDatabase(context)

    suspend fun observeCollectionPointUpdates(userId: String) {
        val user = withContext(Dispatchers.IO) {
            db.userDao().getById(userId)
        }

        RecyclingReminderScheduler.sync(
            context,
            userId,
            user?.remindersEnabled == true
        )

        val prefs = context.getSharedPreferences(
            "loopit_point_updates",
            Context.MODE_PRIVATE
        )

        val key = "last_seen_point_$userId"

        db.collectionPointDao().observeAll().collect { points ->
            val newest = points.maxOfOrNull { it.id } ?: 0

            if (!prefs.contains(key)) {
                prefs.edit().putInt(key, newest).apply()
            } else {
                val previous = prefs.getInt(key, 0)

                if (newest > previous) {
                    val enabled = withContext(Dispatchers.IO) {
                        db.userDao()
                            .getById(userId)
                            ?.newpointsNotifEnabled == true
                    }

                    if (enabled) {
                        points.filter { it.id > previous }.forEach {
                            LoopitNotificationSender.newCollectionPoint(
                                context,
                                it.name,
                                it.id
                            )
                        }
                    }

                    prefs.edit().putInt(key, newest).apply()
                }
            }
        }
    }

    suspend fun getAcceptedDeviceIds(
        collectionPointId: Int
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        db.collectionPointDeviceDao()
            .getDevicesByCollectionPoint(collectionPointId)
            .associate { it.name to it.id }
    }
}