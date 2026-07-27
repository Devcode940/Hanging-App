package com.floatingbrowser

import android.content.Context
import com.floatingbrowser.database.AppDatabase
import com.floatingbrowser.database.PasswordEntity
import java.net.URL

class PasswordManager(context: Context) {
    private val dao = AppDatabase.getInstance(context).passwordDao()

    suspend fun savePassword(domain: String, username: String, password: String) {
        val encryptedPassword = CryptoHelper.encrypt(password)
        dao.insert(PasswordEntity(domain, username, encryptedPassword))
    }

    suspend fun getPassword(domain: String): PasswordEntity? {
        val entity = dao.getByDomain(domain) ?: return null
        return entity.copy(password = CryptoHelper.decrypt(entity.password))
    }

    suspend fun getPasswordForUrl(url: String): PasswordEntity? {
        val domain = extractDomain(url)
        return getPassword(domain)
    }

    fun extractDomain(url: String): String {
        return try {
            URL(url).host
        } catch (_: Exception) {
            url
        }
    }

    suspend fun deletePassword(domain: String) {
        dao.getByDomain(domain)?.let { dao.delete(it) }
    }
}
