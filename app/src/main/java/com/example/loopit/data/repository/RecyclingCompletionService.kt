package com.example.loopit.data.repository

import androidx.room.withTransaction
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.entity.RecyclingRecord
import com.example.loopit.data.local.entity.UserBadge

data class CompletedRecycling(
    val deviceName: String,
    val pointsEarned: Int,
    val recordId: Long,
    val newlyEarnedBadges: List<String>,
    val recycledAt: Long,
    val pointsNotificationsEnabled: Boolean
)

/** Completes a real local drop-off. Only the database transaction grants points. */
class RecyclingCompletionService(private val database: LoopitDatabase) {
    suspend fun complete(
        userId: String,
        deviceId: Int,
        collectionPointId: Int,
        recycledAt: Long = System.currentTimeMillis()
    ): CompletedRecycling = database.withTransaction {
        require(userId.isNotBlank()) { "Please sign in to record recycling." }
        val user = database.userDao().getById(userId)
            ?: error("The signed-in account could not be found.")
        val point = database.collectionPointDao().getById(collectionPointId)
            ?: error("The collection point could not be found.")

        // Validate against the actual center-device relation inside the transaction.
        val device = database.collectionPointDeviceDao()
            .getDevicesByCollectionPoint(point.id)
            .firstOrNull { it.id == deviceId }
            ?: error("The selected collection point does not accept this device.")

        val record = RecyclingRecord(
            userId = user.id,
            deviceId = device.id,
            collectionPointId = point.id,
            pointsEarned = device.pointValue,
            recycledAt = recycledAt
        )
        val insertedId = database.recyclingRecordDao().insert(record)

        val count = database.recyclingRecordDao().getTotalRecycled(user.id)
        val previouslyEarned = database.userBadgeDao().getByUser(user.id)
            .map { it.badgeId }.toSet()
        val unlocked = database.badgeDao().getAll().filter {
            it.requiredDevices <= count && it.id !in previouslyEarned
        }
        val newlyInserted = unlocked.filter { badge ->
            database.userBadgeDao().insert(
                UserBadge(
                    userId = user.id,
                    badgeId = badge.id,
                    earnedAt = System.currentTimeMillis()
                )
            ) != -1L
        }
        CompletedRecycling(
            deviceName = device.name,
            pointsEarned = device.pointValue,
            recordId = insertedId,
            newlyEarnedBadges = newlyInserted.map { it.title },
            recycledAt = record.recycledAt,
            pointsNotificationsEnabled = user.pointNotifEnabled
        )
    }
}
