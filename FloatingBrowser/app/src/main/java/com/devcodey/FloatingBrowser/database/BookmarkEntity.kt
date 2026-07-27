package com.floatingbrowser.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val favicon: String?,
    val dateAdded: Long = System.currentTimeMillis()
)
