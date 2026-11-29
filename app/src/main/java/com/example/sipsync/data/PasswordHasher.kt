package com.example.sipsync.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Password hashing with PBKDF2 (slow on purpose, so guessing passwords from a copied database is hard).
 * Stored format:  pbkdf2:<algorithm>:<iterations>:<hex>
 * Old accounts (plain salted SHA-256, no prefix) still work and are upgraded the next time they log in.
 */
object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val PREFIX = "pbkdf2"
    private const val SEP = ":"

    fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()

    fun hash(password: String, salt: String): String {
        val alg = pickAlgorithm()
        return listOf(PREFIX, alg, ITERATIONS, derive(password, salt, alg, ITERATIONS)).joinToString(SEP)
    }

    fun verify(password: String, salt: String, stored: String): Boolean {
        val expected = if (stored.startsWith(PREFIX + SEP)) {
            val parts = stored.split(SEP)
            if (parts.size != 4) return false
            val iterations = parts[2].toIntOrNull() ?: return false
            derive(password, salt, parts[1], iterations)
        } else {
            legacySha256(password, salt)
        }
        val actual = if (stored.startsWith(PREFIX + SEP)) stored.substringAfterLast(SEP) else stored
        return MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray()) // constant-time compare
    }

    /** True when the stored hash is old or weaker than the current setting, so it should be re-saved. */
    fun needsUpgrade(stored: String): Boolean {
        if (!stored.startsWith(PREFIX + SEP)) return true
        val parts = stored.split(SEP)
        return parts.size != 4 || (parts[2].toIntOrNull() ?: 0) < ITERATIONS
    }

    /** Returns a message when the password is too weak, or null when it is fine. */
    fun problem(password: String): String? = when {
        password.length < 8 -> "Use at least 8 characters"
        password.none { it.isLetter() } || password.none { it.isDigit() } -> "Use both letters and numbers"
        else -> null
    }

    private fun pickAlgorithm(): String = try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256"); "SHA256"
    } catch (e: Exception) { "SHA1" }

    private fun derive(password: String, salt: String, alg: String, iterations: Int): String {
        val name = if (alg == "SHA256") "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val spec = PBEKeySpec(password.toCharArray(), salt.toByteArray(), iterations, KEY_BITS)
        return SecretKeyFactory.getInstance(name).generateSecret(spec).encoded.toHex()
    }

    private fun legacySha256(password: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + password).toByteArray()).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}