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
}