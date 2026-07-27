package com.floatingbrowser

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {
    private const val ALGORITHM = "AES"
    private val keyValue = "FloatingBrowserKey".toByteArray(Charsets.UTF_8)

    fun encrypt(value: String): String {
        return try {
            val key = SecretKeySpec(keyValue, ALGORITHM)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encryptedVal = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encryptedVal, Base64.DEFAULT)
        } catch (e: Exception) {
            value
        }
    }

    fun decrypt(value: String): String {
        return try {
            val key = SecretKeySpec(keyValue, ALGORITHM)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key)
            val decodedValue = Base64.decode(value, Base64.DEFAULT)
            val decryptedVal = cipher.doFinal(decodedValue)
            String(decryptedVal, Charsets.UTF_8)
        } catch (e: Exception) {
            value
        }
    }
}
