
package com.example.loopit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.loopit.data.local.entity.User

@Dao
interface UserDao {

    @Query("SELECT * FROM User WHERE Email = :email LIMIT 1")
    suspend fun getByEmail(email: String): User?

    @Query("SELECT * FROM User WHERE Id = :userId LIMIT 1")
    suspend fun getById(userId: String): User?

    // Persist the signed-in user's notification preferences (no schema migration needed).
    @Query("""
        UPDATE User SET
            RemindersEnabled = :remindersEnabled,
            PointNotifEnabled = :pointNotifEnabled,
            NewpointsNotifEnabled = :newpointsNotifEnabled
        WHERE Id = :userId
    """)
    suspend fun updateNotificationSettings(
        userId: String,
        remindersEnabled: Boolean,
        pointNotifEnabled: Boolean,
        newpointsNotifEnabled: Boolean
    ): Int

    @Insert
    suspend fun insert(user: User)

    @Update
    suspend fun update(user: User)

    @Query("UPDATE User SET FullName = :fullName, Email = :email WHERE Id = :userId")
    suspend fun updateProfile(
        userId: String,
        fullName: String,
        email: String
    ): Int
}
