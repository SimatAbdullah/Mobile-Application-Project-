package com.example.loopit.data.repository

import com.example.loopit.data.local.dao.RecyclingRecordDao
import com.example.loopit.data.local.dao.UserBadgeDao
import com.example.loopit.data.local.dao.UserDao
import com.example.loopit.data.local.entity.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Keeps Room operations and activity mapping outside the screen's ViewModel. */
sealed interface NotificationRecentEvent {
    val occurredAt: Long

    data class Recycling(
        val deviceName: String,
        val pointsEarned: Int,
        override val occurredAt: Long
    ) : NotificationRecentEvent

    data class Badge(
        val title: String,
        override val occurredAt: Long
    ) : NotificationRecentEvent
}

class NotificationsRepository(
    private val userDao: UserDao,
    private val recordDao: RecyclingRecordDao,
    private val badgeDao: UserBadgeDao
) {
    suspend fun user(userId: String): User? = userDao.getById(userId)

    suspend fun updateSettings(
        userId: String,
        remindersEnabled: Boolean,
        pointsEnabled: Boolean,
        collectionPointsEnabled: Boolean
    ): Boolean = userDao.updateNotificationSettings(
        userId = userId,
        remindersEnabled = remindersEnabled,
        pointNotifEnabled = pointsEnabled,
        newpointsNotifEnabled = collectionPointsEnabled
    ) == 1

    fun observeRecent(userId: String): Flow<List<NotificationRecentEvent>> = combine(
        recordDao.observeRecent(userId),
        badgeDao.observeRecent(userId)
    ) { records, badges ->
        val recycled: List<NotificationRecentEvent> = records.map {
            NotificationRecentEvent.Recycling(it.deviceName, it.pointsEarned, it.recycledAt)
        }
        val unlocked: List<NotificationRecentEvent> = badges.map {
            NotificationRecentEvent.Badge(it.badgeTitle, it.earnedAt)
        }
        (recycled + unlocked).sortedByDescending { it.occurredAt }.take(20)
    }
}
