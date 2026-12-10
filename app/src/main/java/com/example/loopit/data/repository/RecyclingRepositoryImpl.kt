package com.example.loopit.data.repository

import androidx.room.withTransaction
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.entity.CollectionPoint
import com.example.loopit.data.local.entity.Device
import com.example.loopit.data.local.entity.RecyclingRecord
import com.example.loopit.domain.model.RecyclingHistoryItem
import com.example.loopit.domain.repository.RecyclingDetails
import com.example.loopit.domain.repository.RecyclingRepository
/**/
class NotSignedInException : IllegalStateException("USER_NOT_SIGNED_IN")
class DeviceNotFoundException : IllegalArgumentException("DEVICE_NOT_FOUND")
class CollectionPointNotFoundException : IllegalArgumentException("COLLECTION_POINT_NOT_FOUND")
class DeviceNotAcceptedException : IllegalStateException("DEVICE_NOT_ACCEPTED")

class RecyclingRepositoryImpl(
    private val database: LoopitDatabase
) : RecyclingRepository {

    private val deviceDao = database.deviceDao()
    private val collectionPointDao = database.collectionPointDao()
    private val collectionPointDeviceDao = database.collectionPointDeviceDao()
    private val recyclingRecordDao = database.recyclingRecordDao()

    override suspend fun getRecyclingDetailsByIds(
        collectionPointId: Int,
        deviceId: Int
    ): RecyclingDetails {
        val device = resolveDeviceById(deviceId)
        val point = resolveCollectionPointById(collectionPointId)
        val accepted = isDeviceAcceptedAtPoint(collectionPointId = point.id, deviceId = device.id)

        return RecyclingDetails(
            device = device,
            collectionPoint = point,
            isAccepted = accepted,
            pointsValue = device.pointValue
        )
    }

    override suspend fun getRecyclingDetailsByNames(
        deviceName: String,
        collectionPointName: String
    ): RecyclingDetails {
        val device = resolveDeviceByName(deviceName)
        val point = resolveCollectionPointByName(collectionPointName)
        val accepted = isDeviceAcceptedAtPoint(collectionPointId = point.id, deviceId = device.id)

        return RecyclingDetails(
            device = device,
            collectionPoint = point,
            isAccepted = accepted,
            pointsValue = device.pointValue
        )
    }

    override suspend fun saveRecyclingRecord(
        userId: String,
        deviceId: Int,
        collectionPointId: Int,
        recycledAt: Long
    ): RecyclingRecord = database.withTransaction {
        if (userId.isBlank()) {
            throw NotSignedInException()
        }

        val device = resolveDeviceById(deviceId)
        val point = resolveCollectionPointById(collectionPointId)

        if (!isDeviceAcceptedAtPoint(collectionPointId = point.id, deviceId = device.id)) {
            throw DeviceNotAcceptedException()
        }

        val record = RecyclingRecord(
            userId = userId,
            deviceId = device.id,
            collectionPointId = point.id,
            pointsEarned = device.pointValue,
            recycledAt = recycledAt
        )

        val insertedId = recyclingRecordDao.insert(record)
        record.copy(id = insertedId.toInt())
    }

    override suspend fun getRecyclingHistory(
        userId: String
    ): List<RecyclingHistoryItem> {
        if (userId.isBlank()) return emptyList()

        val records = recyclingRecordDao.getByUser(userId)
            .sortedByDescending { it.recycledAt }

        return records.mapNotNull { record ->
            val device = deviceDao.getById(record.deviceId) ?: return@mapNotNull null
            val point = collectionPointDao.getById(record.collectionPointId) ?: return@mapNotNull null

            RecyclingHistoryItem(
                id = record.id.toString(),
                deviceName = device.name,
                collectionPoint = point.name,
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

    private suspend fun resolveDeviceById(deviceId: Int): Device {
        return deviceDao.getById(deviceId) ?: throw DeviceNotFoundException()
    }

    private suspend fun resolveDeviceByName(deviceName: String): Device {
        return deviceDao.getAll().firstOrNull {
            it.name.equals(deviceName.trim(), ignoreCase = true)
        } ?: throw DeviceNotFoundException()
    }

    private suspend fun resolveCollectionPointById(collectionPointId: Int): CollectionPoint {
        return collectionPointDao.getById(collectionPointId)
            ?: throw CollectionPointNotFoundException()
    }

    private suspend fun resolveCollectionPointByName(collectionPointName: String): CollectionPoint {
        return collectionPointDao.getAll().firstOrNull {
            it.name.equals(collectionPointName.trim(), ignoreCase = true)
        } ?: throw CollectionPointNotFoundException()
    }

    private suspend fun isDeviceAcceptedAtPoint(
        collectionPointId: Int,
        deviceId: Int
    ): Boolean {
        val acceptedDevices = collectionPointDeviceDao.getDevicesByCollectionPoint(collectionPointId)
        return acceptedDevices.any { it.id == deviceId }
    }
}