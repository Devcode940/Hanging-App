package com.floatingbrowser

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.regex.Pattern

class AdBlocker {
    private val adHosts = setOf(
        "googleads.g.doubleclick.net",
        "ads.yahoo.com",
        "amazon-adsystem.com",
        "googleadservices.com",
        "googlesyndication.com",
        "facebook.com/tr",
        "googletagmanager.com",
        "adsystem.amazon.com",
        "outbrain.com",
        "taboola.com",
        "popads.net",
        "propellerads.com"
    )
    
    private val compiledPatterns = listOf(
        Pattern.compile("/ads?/"),
        Pattern.compile("/advertisement/"),
        Pattern.compile("/banner/"),
        Pattern.compile("googlesyndication"),
        Pattern.compile("doubleclick"),
        Pattern.compile("googleads"),
        Pattern.compile("facebook\\.com/tr"),
        Pattern.compile("analytics"),
        Pattern.compile("tracking"),
        Pattern.compile("telemetry")
    )
    
    fun shouldBlock(request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        val host = request.url?.host ?: return false
        
        if (adHosts.contains(host)) return true
        if (adHosts.any { host.endsWith(".$it") }) return true
        
        for (pattern in compiledPatterns) {
            if (pattern.matcher(url).find()) return true
        }
        
        return false
    }
    
    fun createEmptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream("".toByteArray())
        )
    }
}
