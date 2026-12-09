
package com.example.loopit.domain.repository

import com.example.loopit.data.local.entity.User

interface UserRepository {

    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): String

    suspend fun login(
        email: String,
        password: String
    ): String?

    suspend fun getUserById(
        userId: String
    ): User?

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        email: String
    ): Boolean
}
