package com.floatingbrowser

import org.junit.Assert.*
import org.junit.Test

class CryptoHelperTest {

    @Test
    fun testEncryptionDecryption() {
        val original = "SecurePassword123!"
        val encrypted = CryptoHelper.encrypt(original)
        assertNotEquals(original, encrypted)

        val decrypted = CryptoHelper.decrypt(encrypted)
        assertEquals(original, decrypted)
    }
}
