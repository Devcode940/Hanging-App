package com.floatingbrowser

import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

class BrowserWebViewClient(
    private val adBlocker: AdBlocker,
    private val onPageStarted: (String?) -> Unit,
    private val onPageFinished: (String?) -> Unit
) : WebViewClient() {

    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
        if (adBlocker.shouldBlock(request)) {
            return adBlocker.createEmptyResponse()
        }
        return super.shouldInterceptRequest(view, request)
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
        super.onPageStarted(view, url, favicon)
        onPageStarted(url)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onPageFinished(url)
    }

    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            val html = """
                <html>
                <body style="background: #121212; color: #fff; font-family: sans-serif; text-align: center; padding-top: 50px;">
                    <h2>Oops! Page Failed to Load</h2>
                    <p>${error?.description ?: "Check your internet connection."}</p>
                    <button onclick="window.location.reload();" style="padding: 10px 20px; background: #667eea; color: #fff; border: none; border-radius: 5px; cursor: pointer;">Retry</button>
                </body>
                </html>
            """.trimIndent()
            view?.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
        }
    }
}
