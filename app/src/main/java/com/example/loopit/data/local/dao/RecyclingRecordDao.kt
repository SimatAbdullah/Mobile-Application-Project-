package com.example.loopit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.loopit.data.local.entity.RecyclingRecord
import kotlinx.coroutines.flow.Flow

data class RecentRecyclingEvent(
    val id: Int,
    val deviceName: String,
    val pointsEarned: Int,
    val recycledAt: Long
)


@Dao
interface RecyclingRecordDao {

    @Query("SELECT * FROM RecyclingRecord WHERE userId = :userId ORDER BY recycledAt DESC")
    suspend fun getByUser(userId: String): List<RecyclingRecord>

    @Insert
    suspend fun insert(record: RecyclingRecord): Long

    @Query("""
        SELECT r.Id AS id, d.Name AS deviceName,
               r.pointsEarned AS pointsEarned, r.recycledAt AS recycledAt
        FROM RecyclingRecord r
        INNER JOIN Device d ON d.Id = r.deviceId
        WHERE r.userId = :userId
        ORDER BY r.recycledAt DESC, r.Id DESC
        LIMIT 30
    """)
    fun observeRecent(userId: String): Flow<List<RecentRecyclingEvent>>

    @Query("SELECT MAX(recycledAt) FROM RecyclingRecord WHERE userId = :userId")
    suspend fun latestRecycledAt(userId: String): Long?


    @Query("SELECT * FROM RecyclingRecord")
    suspend fun getAll(): List<RecyclingRecord>

    @Query("SELECT COUNT(*) FROM RecyclingRecord WHERE userId = :userId")
    suspend fun getTotalRecycled(userId: String): Int

    @Query("SELECT COALESCE(SUM(pointsEarned), 0) FROM RecyclingRecord WHERE userId = :userId")
    suspend fun getTotalPoints(userId: String): Int
}