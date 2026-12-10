package com.example.loopit.data.repository

import androidx.room.withTransaction
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.entity.RecyclingRecord
import com.example.loopit.domain.model.RecyclingHistoryItem
import com.example.loopit.domain.repository.RecyclingRepository

class RecyclingRepositoryImpl(
    private val database: LoopitDatabase
) : RecyclingRepository {

    private val deviceDao = database.deviceDao()
    private val collectionPointDao = database.collectionPointDao()
    private val collectionPointDeviceDao =
        database.collectionPointDeviceDao()
    private val recyclingRecordDao =
        database.recyclingRecordDao()

    override suspend fun saveRecyclingRecord(
        userId: String,
        deviceId: Int,
        collectionPointId: Int
    ): RecyclingRecord = database.withTransaction {

        require(userId.isNotBlank()) {
            "Please sign in before recording recycling."
        }

        val device = deviceDao.getById(deviceId)
            ?: throw IllegalArgumentException("Device not found.")

        val collectionPoint = collectionPointDao.getById(collectionPointId)
            ?: throw IllegalArgumentException("Collection point not found.")

        val acceptedDevices =
            collectionPointDeviceDao.getDevicesByCollectionPoint(
                collectionPointId
            )

        require(acceptedDevices.any { it.id == deviceId }) {
            "This collection point does not accept the selected device."
        }

        val record = RecyclingRecord(
            userId = userId,
            deviceId = device.id,
            collectionPointId = collectionPoint.id,
            pointsEarned = device.pointValue,
            recycledAt = System.currentTimeMillis()
        )

        val insertedId = recyclingRecordDao.insert(record)

        record.copy(id = insertedId.toInt())
    }

    override suspend fun getRecyclingHistory(
        userId: String
    ): List<RecyclingHistoryItem> {

        if (userId.isBlank()) return emptyList()

        val records = recyclingRecordDao.getByUser(userId)

        return records.mapNotNull { record ->

            val device = deviceDao.getById(record.deviceId)
                ?: return@mapNotNull null

            val collectionPoint =
                collectionPointDao.getById(record.collectionPointId)
                    ?: return@mapNotNull null

            RecyclingHistoryItem(
                id = record.id.toString(),
                deviceName = device.name,
                collectionPoint = collectionPoint.name,
                pointsEarned = record.pointsEarned,
                recycledAt = record.recycledAt,
                iconName = device.iconName
            )
        }
    }

    override suspend fun getTotalRecycled(userId: String): Int {
        if (userId.isBlank()) return 0

        return recyclingRecordDao.getTotalRecycled(userId)
    }

    override suspend fun getTotalPoints(userId: String): Int {
        if (userId.isBlank()) return 0

        return recyclingRecordDao.getTotalPoints(userId)
    }
}