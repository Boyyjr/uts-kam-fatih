package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {

    // 1. PIN Hashing (Modern Cryptography - Secure SHA-256)
    fun hashPin(pin: String): String {
        val salt = "uts_mobsec_2026_" // Salting protects against dictionary attacks
        val md = MessageDigest.getInstance("SHA-256")
        val hashedBytes = md.digest((salt + pin).toByteArray(Charsets.UTF_8))
        return hashedBytes.joinToString("") { "%02x".format(it) }
    }

    // 2. AES-256-GCM Note Encryption (Modern Cryptography - Industry Standard)
    fun encryptAES(plainText: String, pin: String): Pair<String, String>? {
        return try {
            // Derive a 256-bit AES key by hashing the access PIN with SHA-256
            val keyBytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = ByteArray(12) // 12-byte IV for GCM
            SecureRandom().nextBytes(iv)
            val parameterSpec = GCMParameterSpec(128, iv) // 128-bit integrity tag

            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec)
            val cipherTextBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            val cipherTextBase64 = Base64.encodeToString(cipherTextBytes, Base64.NO_WRAP)
            val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)

            Pair(cipherTextBase64, ivBase64)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun decryptAES(cipherTextBase64: String, ivBase64: String, pin: String): String? {
        return try {
            val keyBytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipherText = Base64.decode(cipherTextBase64, Base64.NO_WRAP)

            val parameterSpec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)

            val plainTextBytes = cipher.doFinal(cipherText)
            String(plainTextBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 3. Caesar Cipher (Classical Cryptography - Shift Cipher)
    fun encryptCaesar(plainText: String, shift: Int = 3): String {
        return plainText.map { char ->
            when {
                char.isUpperCase() -> {
                    val base = 'A'.code
                    (((char.code - base + shift) % 26 + 26) % 26 + base).toChar()
                }
                char.isLowerCase() -> {
                    val base = 'a'.code
                    (((char.code - base + shift) % 26 + 26) % 26 + base).toChar()
                }
                char.isDigit() -> {
                    val base = '0'.code
                    (((char.code - base + shift) % 10 + 10) % 10 + base).toChar()
                }
                else -> char
            }
        }.joinToString("")
    }

    fun decryptCaesar(cipherText: String, shift: Int = 3): String {
        return encryptCaesar(cipherText, -shift)
    }
}
