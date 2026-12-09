package com.example.loopit.domain.repository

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
}