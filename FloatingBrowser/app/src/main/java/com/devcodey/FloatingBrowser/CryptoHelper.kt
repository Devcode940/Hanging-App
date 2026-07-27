package com.floatingbrowser

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {
    private const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    private const val ALGORITHM = "AES"
    // 16-byte fixed key for robust AES-CBC operation across app sessions
    private val keyValue = "FloatingBrowserK".toByteArray(Charsets.UTF_8)
    private val ivValue = "FloatingBrowserI".toByteArray(Charsets.UTF_8)

    fun encrypt(value: String): String {
        return try {
            val key = SecretKeySpec(keyValue, ALGORITHM)
            val iv = IvParameterSpec(ivValue)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key, iv)
            val encryptedVal = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedVal, Base64.DEFAULT)
        } catch (e: Exception) {
            value
        }
    }

    fun decrypt(value: String): String {
        return try {
            val key = SecretKeySpec(keyValue, ALGORITHM)
            val iv = IvParameterSpec(ivValue)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, iv)
            val decodedValue = Base64.decode(value, Base64.DEFAULT)
            val decryptedVal = cipher.doFinal(decodedValue)
            String(decryptedVal, Charsets.UTF_8)
        } catch (e: Exception) {
            value
        }
    }
}
