package com.floatingbrowser.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "passwords")
data class PasswordEntity(
    @PrimaryKey val domain: String,
    val username: String,
    val password: String,
    val dateAdded: Long = System.currentTimeMillis()
)
