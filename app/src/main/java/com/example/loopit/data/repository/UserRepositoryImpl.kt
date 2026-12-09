
package com.example.loopit.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.loopit.data.local.dao.UserDao
import com.example.loopit.data.local.entity.User
import com.example.loopit.data.security.PasswordHasher
import com.example.loopit.domain.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class DuplicateEmailException : Exception()

class UserRepositoryImpl(
    private val userDao: UserDao
) : UserRepository {

    override suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): String = withContext(Dispatchers.IO) {

        val normalizedEmail =
            email.trim().lowercase(Locale.ROOT)

        if (userDao.getByEmail(normalizedEmail) != null) {
            throw DuplicateEmailException()
        }

        val userId = UUID.randomUUID().toString()

        val passwordHash = withContext(Dispatchers.Default) {
            PasswordHasher.hash(password)
        }

        val user = User(
            id = userId,
            fullName = fullName.trim(),
            email = normalizedEmail,
            passwordHash = passwordHash
        )

        try {
            userDao.insert(user)
        } catch (e: SQLiteConstraintException) {
            if (userDao.getByEmail(normalizedEmail) != null) {
                throw DuplicateEmailException()
            }
            throw e
        }

        userId
    }

    override suspend fun login(
        email: String,
        password: String
    ): String? = withContext(Dispatchers.IO) {

        val normalizedEmail =
            email.trim().lowercase(Locale.ROOT)

        val user = userDao.getByEmail(normalizedEmail)
            ?: return@withContext null

        val isValid = withContext(Dispatchers.Default) {
            PasswordHasher.verify(
                password,
                user.passwordHash
            )
        }

        if (isValid) user.id else null
    }

    // Retrieve the authenticated user's profile
    override suspend fun getUserById(
        userId: String
    ): User? = withContext(Dispatchers.IO) {

        if (userId.isBlank()) {
            return@withContext null
        }

        userDao.getById(userId)
    }

    // Update the existing user's profile
    override suspend fun updateProfile(
        userId: String,
        fullName: String,
        email: String
    ): Boolean = withContext(Dispatchers.IO) {

        if (userId.isBlank() ||
            fullName.isBlank() ||
            email.isBlank()
        ) {
            return@withContext false
        }

        val normalizedEmail =
            email.trim().lowercase(Locale.ROOT)

        val currentUser = userDao.getById(userId)
            ?: return@withContext false

        val existingUser =
            userDao.getByEmail(normalizedEmail)

        if (existingUser != null &&
            existingUser.id != currentUser.id
        ) {
            throw DuplicateEmailException()
        }

        try {
            val updatedRows = userDao.updateProfile(
                userId = currentUser.id,
                fullName = fullName.trim(),
                email = normalizedEmail
            )

            updatedRows > 0

        } catch (e: SQLiteConstraintException) {

            val conflictingUser =
                userDao.getByEmail(normalizedEmail)

            if (conflictingUser != null &&
                conflictingUser.id != currentUser.id
            ) {
                throw DuplicateEmailException()
            }

            throw e
        }
    }
}
