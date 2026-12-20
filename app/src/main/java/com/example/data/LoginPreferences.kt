package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "LoginPreferences"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "mofat_login_aes_key"
private const val TRANSFORMATION = "AES/GCM/NoPadding"

private val Context.loginDataStore by preferencesDataStore(name = "mofat_login_prefs")

data class SavedLoginData(
    val rememberMe: Boolean = false,
    val identifier: String = "",
    val password: String = ""
)

object LoginPreferences {

    private val KEY_REMEMBER = booleanPreferencesKey("remember_login")
    private val KEY_IDENTIFIER = stringPreferencesKey("saved_identifier")
    private val KEY_ENC_PASSWORD = stringPreferencesKey("saved_password_enc")

    suspend fun load(context: Context): SavedLoginData {
        return try {
            val prefs = context.applicationContext.loginDataStore.data.first()
            val remember = prefs[KEY_REMEMBER] ?: false
            if (!remember) {
                SavedLoginData()
            } else {
                val id = prefs[KEY_IDENTIFIER].orEmpty()
                val enc = prefs[KEY_ENC_PASSWORD].orEmpty()
                val decrypted = if (enc.isNotBlank()) decryptSecret(enc) else ""
                SavedLoginData(rememberMe = true, identifier = id, password = decrypted)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read saved login prefs", e)
            SavedLoginData()
        }
    }

    suspend fun save(
        context: Context,
        identifier: String,
        password: String,
        remember: Boolean
    ) {
        context.applicationContext.loginDataStore.edit { prefs ->
            if (!remember) {
                prefs.remove(KEY_REMEMBER)
                prefs.remove(KEY_IDENTIFIER)
                prefs.remove(KEY_ENC_PASSWORD)
            } else {
                prefs[KEY_REMEMBER] = true
                prefs[KEY_IDENTIFIER] = identifier.trim().take(120)
                // Only store password encrypted with Android Keystore; never store plaintext.
                val encrypted = if (password.isNotEmpty()) encryptSecret(password) else ""
                if (encrypted.isNotBlank()) {
                    prefs[KEY_ENC_PASSWORD] = encrypted
                } else {
                    prefs.remove(KEY_ENC_PASSWORD)
                }
            }
        }
    }

    suspend fun clear(context: Context) {
        context.applicationContext.loginDataStore.edit { it.clear() }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encryptSecret(plain: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed; password will not be persisted", e)
            ""
        }
    }

    private fun decryptSecret(encoded: String): String {
        return try {
            val parts = encoded.split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Decryption failed; clearing stale secret", e)
            ""
        }
    }
}
