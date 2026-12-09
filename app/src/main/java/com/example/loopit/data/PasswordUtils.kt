package com.example.loopit.data


import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordUtils {

    private const val ITERATIONS = 120000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16

    // Generate password hash
    fun hashPassword(password: String): String {

        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        val factory = SecretKeyFactory.getInstance(
            "PBKDF2WithHmacSHA256"
        )

        val hash = factory.generateSecret(spec).encoded

        spec.clearPassword()

        val encodedSalt = Base64.encodeToString(
            salt,
            Base64.NO_WRAP
        )

        val encodedHash = Base64.encodeToString(
            hash,
            Base64.NO_WRAP
        )

        return "$ITERATIONS:$encodedSalt:$encodedHash"
    }

    // Verify password
    fun verifyPassword(
        password: String,
        storedHash: String
    ): Boolean {

        return try {

            val parts = storedHash.split(":")

            if (parts.size != 3) return false

            val iterations = parts[0].toInt()

            val salt = Base64.decode(
                parts[1],
                Base64.NO_WRAP
            )

            val originalHash = Base64.decode(
                parts[2],
                Base64.NO_WRAP
            )

            val spec = PBEKeySpec(
                password.toCharArray(),
                salt,
                iterations,
                originalHash.size * 8
            )

            val factory = SecretKeyFactory.getInstance(
                "PBKDF2WithHmacSHA256"
            )

            val newHash = factory.generateSecret(spec).encoded

            spec.clearPassword()

            originalHash.contentEquals(newHash)

        } catch (e: Exception) {
            false
        }
    }
}