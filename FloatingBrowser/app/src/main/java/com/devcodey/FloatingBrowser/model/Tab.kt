package com.floatingbrowser.model

import android.graphics.Bitmap
import android.webkit.WebView
import java.util.UUID

data class Tab(
    val id: String = UUID.randomUUID().toString(),
    var url: String = "https://www.google.com",
    var title: String = "New Tab",
    var favicon: Bitmap? = null,
    var isLoading: Boolean = false,
    var progress: Int = 0,
    var webView: WebView? = null
)
