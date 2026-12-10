package com.example.loopit.domain.repository

import com.example.loopit.data.local.entity.CollectionPoint
import com.example.loopit.data.local.entity.Device
import com.example.loopit.data.local.entity.RecyclingRecord
import com.example.loopit.domain.model.RecyclingHistoryItem
/**/

data class RecyclingDetails(
    val device: Device,
    val collectionPoint: CollectionPoint,
    val isAccepted: Boolean,
    val pointsValue: Int
)

interface RecyclingRepository {
    suspend fun getRecyclingDetailsByIds(
        collectionPointId: Int,
        deviceId: Int
    ): RecyclingDetails

    suspend fun getRecyclingDetailsByNames(
        deviceName: String,
        collectionPointName: String
    ): RecyclingDetails

    suspend fun saveRecyclingRecord(
        userId: String,
        deviceId: Int,
        collectionPointId: Int,
        recycledAt: Long = System.currentTimeMillis()
    ): RecyclingRecord

    suspend fun getRecyclingHistory(
        userId: String
    ): List<RecyclingHistoryItem>

    suspend fun getTotalRecycled(
        userId: String
    ): Int

    suspend fun getTotalPoints(
        userId: String
    ): Int
}