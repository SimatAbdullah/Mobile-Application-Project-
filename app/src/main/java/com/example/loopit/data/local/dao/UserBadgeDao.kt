package com.example.loopit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.loopit.data.local.entity.UserBadge
import kotlinx.coroutines.flow.Flow

data class RecentBadgeEvent(
    val badgeId: Int,
    val badgeTitle: String,
    val earnedAt: Long
)


@Dao
interface UserBadgeDao {

    @Query("SELECT * FROM UserBadge WHERE userId = :userId")
    suspend fun getByUser(userId: String): List<UserBadge>

    @Query("""
        SELECT ub.badgeId AS badgeId, b.title AS badgeTitle, ub.earnedAt AS earnedAt
        FROM UserBadge ub
        INNER JOIN Badge b ON b.Id = ub.badgeId
        WHERE ub.userId = :userId
        ORDER BY ub.earnedAt DESC
        LIMIT 20
    """)
    fun observeRecent(userId: String): Flow<List<RecentBadgeEvent>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(userBadge: UserBadge): Long
}