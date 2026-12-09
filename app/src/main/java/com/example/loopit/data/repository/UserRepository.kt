package com.example.loopit.data.repository


import com.example.loopit.data.PasswordUtils
import com.example.loopit.data.local.dao.UserDao
import com.example.loopit.data.local.entity.User
import java.util.UUID

class UserRepository(
    private val userDao: UserDao
) {

    // Create new account
    suspend fun createAccount(
        fullName: String,
        email: String,
        password: String
    ): Result<User> {

        return try {

            val normalizedEmail = email.trim().lowercase()

            // Check if email already exists
            val existingUser = userDao.getByEmail(normalizedEmail)

            if (existingUser != null) {
                return Result.failure(
                    Exception("This email is already registered.")
                )
            }

            // Create user
            val user = User(
                id = UUID.randomUUID().toString(),
                fullName = fullName.trim(),
                email = normalizedEmail,
                passwordHash = PasswordUtils.hashPassword(password)
            )

            userDao.insert(user)

            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Login
    suspend fun login(
        email: String,
        password: String
    ): Result<User> {

        return try {

            val user = userDao.getByEmail(
                email.trim().lowercase()
            )

            if (user == null) {
                return Result.failure(
                    Exception("Email or password is incorrect.")
                )
            }

            val isPasswordCorrect = PasswordUtils.verifyPassword(
                password,
                user.passwordHash
            )

            if (!isPasswordCorrect) {
                return Result.failure(
                    Exception("Email or password is incorrect.")
                )
            }

            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}