package com.example.loopit.domain.repository

import com.example.loopit.data.local.entity.RecyclingRecord
import com.example.loopit.domain.model.RecyclingHistoryItem

interface RecyclingRepository {

    suspend fun saveRecyclingRecord(
        userId: String,
        deviceId: Int,
        collectionPointId: Int
    ): RecyclingRecord

    suspend fun getRecyclingHistory(
        userId: String
    ): List<RecyclingHistoryItem>

    suspend fun getTotalRecycled(userId: String): Int

    suspend fun getTotalPoints(userId: String): Int
}