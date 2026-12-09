package com.example.loopit.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

    private const val ITERATIONS = 600_000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16

    fun hash(password: String): String {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)

        val hash = deriveKey(password, salt)

        return Base64.encodeToString(
            salt,
            Base64.NO_WRAP
        ) + ":" + Base64.encodeToString(
            hash,
            Base64.NO_WRAP
        )
    }

    fun verify(
        password: String,
        storedHash: String
    ): Boolean {
        return try {
            val parts = storedHash.split(":")

            if (parts.size != 2) return false

            val salt = Base64.decode(
                parts[0],
                Base64.NO_WRAP
            )

            val expectedHash = Base64.decode(
                parts[1],
                Base64.NO_WRAP
            )

            if (salt.size != SALT_LENGTH ||
                expectedHash.size != KEY_LENGTH / 8
            ) return false

            val actualHash = deriveKey(password, salt)

            MessageDigest.isEqual(
                expectedHash,
                actualHash
            )
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun deriveKey(
        password: String,
        salt: ByteArray
    ): ByteArray {

        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATIONS,
            KEY_LENGTH
        )

        return try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}
