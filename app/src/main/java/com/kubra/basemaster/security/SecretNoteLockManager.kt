package com.kubra.basemaster.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

enum class SecretLockMode {
    PIN,
    PATTERN
}

class SecretNoteLockManager(context: Context) {

    private val prefs = context.getSharedPreferences("secret_notes_lock_prefs", Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun isLockConfigured(): Boolean {
        return prefs.contains(KEY_HASH) && prefs.contains(KEY_SALT) && prefs.contains(KEY_MODE)
    }

    fun getLockMode(): SecretLockMode {
        val raw = prefs.getString(KEY_MODE, SecretLockMode.PIN.name) ?: SecretLockMode.PIN.name
        return runCatching { SecretLockMode.valueOf(raw) }.getOrDefault(SecretLockMode.PIN)
    }

    fun setCredential(mode: SecretLockMode, rawSecret: String): Boolean {
        val normalized = normalizeSecret(mode, rawSecret) ?: return false
        val saltBytes = ByteArray(16).also { secureRandom.nextBytes(it) }
        val saltBase64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashBase64 = hashSecret(normalized, saltBytes)

        prefs.edit()
            .putString(KEY_MODE, mode.name)
            .putString(KEY_SALT, saltBase64)
            .putString(KEY_HASH, hashBase64)
            .apply()
        return true
    }

    fun verifyCredential(rawSecret: String): Boolean {
        val mode = getLockMode()
        val normalized = normalizeSecret(mode, rawSecret) ?: return false
        val saltBase64 = prefs.getString(KEY_SALT, null) ?: return false
        val expectedHashBase64 = prefs.getString(KEY_HASH, null) ?: return false

        val saltBytes = Base64.decode(saltBase64, Base64.NO_WRAP)
        val actualHashBytes = Base64.decode(hashSecret(normalized, saltBytes), Base64.NO_WRAP)
        val expectedHashBytes = Base64.decode(expectedHashBase64, Base64.NO_WRAP)

        return MessageDigest.isEqual(actualHashBytes, expectedHashBytes)
    }

    fun clearCredential() {
        prefs.edit()
            .remove(KEY_MODE)
            .remove(KEY_SALT)
            .remove(KEY_HASH)
            .apply()
    }

    private fun normalizeSecret(mode: SecretLockMode, rawSecret: String): String? {
        return when (mode) {
            SecretLockMode.PIN -> {
                val trimmed = rawSecret.trim()
                if (trimmed.length in 4..8 && trimmed.all { it.isDigit() }) trimmed else null
            }
            SecretLockMode.PATTERN -> {
                val points = rawSecret.split("-")
                    .mapNotNull { it.toIntOrNull() }
                if (points.size in 4..9 && points.all { it in 0..8 } && points.distinct().size == points.size) {
                    points.joinToString("-")
                } else {
                    null
                }
            }
        }
    }

    private fun hashSecret(secret: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(secret.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest.digest(), Base64.NO_WRAP)
    }

    companion object {
        private const val KEY_MODE = "lock_mode"
        private const val KEY_SALT = "lock_salt"
        private const val KEY_HASH = "lock_hash"
    }
}