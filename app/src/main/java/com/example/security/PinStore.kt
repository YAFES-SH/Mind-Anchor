package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Stores a 4-digit app lock PIN strictly as a salted SHA-256 hash with constant-time verification.
 */
class PinStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isPinSet = MutableStateFlow(hasSavedPin())
    val isPinSet: StateFlow<Boolean> = _isPinSet.asStateFlow()

    fun isEnabled(): Boolean = hasSavedPin()

    fun setPin(pin: String): Boolean {
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = hashPin(pin, salt)

        prefs.edit {
            putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
        }
        _isPinSet.value = true
        return true
    }

    fun verifyPin(pin: String): Boolean {
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) return false
        val saltEncoded = prefs.getString(KEY_SALT, null) ?: return false
        val hashEncoded = prefs.getString(KEY_HASH, null) ?: return false

        return try {
            val salt = Base64.decode(saltEncoded, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashEncoded, Base64.NO_WRAP)
            val candidateHash = hashPin(pin, salt)
            MessageDigest.isEqual(expectedHash, candidateHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun clearPin() {
        prefs.edit {
            remove(KEY_SALT)
            remove(KEY_HASH)
        }
        _isPinSet.value = false
    }

    private fun hasSavedPin(): Boolean {
        return !prefs.getString(KEY_SALT, null).isNullOrEmpty() &&
            !prefs.getString(KEY_HASH, null).isNullOrEmpty()
    }

    companion object {
        const val PIN_LENGTH = 4
        private const val SALT_BYTES = 16
        private const val PREFS_NAME = "mind_anchor_pin_store"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_HASH = "pin_hash"

        internal fun hashPin(pin: String, salt: ByteArray): ByteArray {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.update(pin.toByteArray(Charsets.UTF_8))
            return digest.digest()
        }
    }
}
