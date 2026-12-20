package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

object SecurityUtils {
    private const val ADMIN_SALT = "mofat_salt_v1"
    // Salted SHA-256 digest verifying the requested owner credentials without storing plaintext password
    private const val ADMIN_CREDENTIAL_DIGEST =
        "7608472bcd35d8b6ba991ffc3f45905a9f3baad47b59b9708e76994ebd42e4d6"

    private const val HEX_CHARS = "0123456789abcdef"

    fun generateSalt(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    fun hashSecret(secret: String, salt: String): String =
        sha256("$salt:${secret.trim()}")

    fun verifySecret(input: String, salt: String, expectedHash: String): Boolean {
        val candidate = hashSecret(input, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(candidate, expected)
    }

    fun verifyAdminCredentials(username: String, password: String): Boolean {
        val candidateHash = sha256("$ADMIN_SALT:${username.trim()}:${password.trim()}")
            .toByteArray(Charsets.UTF_8)
        val expectedHash = ADMIN_CREDENTIAL_DIGEST.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(candidateHash, expectedHash)
    }

    /**
     * Deterministically derives a valid Firestore document ID (alphanumeric + underscore)
     * from a user-entered shared chat code.
     */
    fun deriveRoomId(secretCode: String): String {
        val normalized = secretCode.trim().lowercase(Locale.ROOT)
        val hash = sha256("mofat_chat_room_v1:$normalized").take(32)
        return "rm_$hash"
    }

    fun maskCodeHint(code: String): String {
        val trimmed = code.trim()
        return when {
            trimmed.length <= 2 -> "••"
            trimmed.length <= 4 -> "${trimmed.take(1)}••${trimmed.takeLast(1)}"
            else -> "${trimmed.take(2)}•••${trimmed.takeLast(2)}"
        }
    }

    private fun ByteArray.toHex(): String {
        val out = CharArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }
}
