package com.floatingbrowser

import android.content.Context
import com.floatingbrowser.database.AppDatabase
import com.floatingbrowser.database.BookmarkEntity
import com.floatingbrowser.model.Bookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BookmarkManager(context: Context) {
    private val dao = AppDatabase.getInstance(context).bookmarkDao()

    val bookmarks: Flow<List<Bookmark>> = dao.getAll().map { list ->
        list.map { Bookmark(it.url, it.title, it.favicon) }
    }

    suspend fun addBookmark(url: String, title: String, favicon: String? = null) {
        dao.insert(BookmarkEntity(url, title, favicon))
    }

    suspend fun removeBookmark(url: String) {
        dao.getByUrl(url)?.let { dao.delete(it) }
    }

    suspend fun isBookmarked(url: String): Boolean {
        return dao.getByUrl(url) != null
    }

    suspend fun toggleBookmark(url: String, title: String, favicon: String? = null): Boolean {
        return if (isBookmarked(url)) {
            removeBookmark(url)
            false
        } else {
            addBookmark(url, title, favicon)
            true
        }
    }
}
