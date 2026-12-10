package com.example.loopit.data.repository

import androidx.room.withTransaction
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.entity.RecyclingRecord

/** A consistent Room snapshot for the signed-in user's recycling history. */
data class RecyclingHistoryData(
    val records: List<RecyclingRecord>,
    val deviceNames: Map<Int, String>,
    val collectionPointNames: Map<Int, String>
)

class RecyclingHistoryRepository(private val database: LoopitDatabase) {
    suspend fun load(userId: String): RecyclingHistoryData = database.withTransaction {
        val records = database.recyclingRecordDao().getByUser(userId)
        RecyclingHistoryData(
            records = records,
            deviceNames = database.deviceDao().getAll().associate { it.id to it.name },
            collectionPointNames = database.collectionPointDao().getAll().associate { it.id to it.name }
        )
    }
}
