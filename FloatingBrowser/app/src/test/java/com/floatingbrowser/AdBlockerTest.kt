package com.floatingbrowser

import android.webkit.WebResourceRequest
import android.net.Uri
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.*

class AdBlockerTest {

    @Test
    fun testAdBlocking() {
        val adBlocker = AdBlocker()
        
        val request = mock(WebResourceRequest::class.java)
        `when`(request.url).thenReturn(Uri.parse("https://googleads.g.doubleclick.net/tag/js/gpt.js"))
        
        assertTrue(adBlocker.shouldBlock(request))

        val cleanRequest = mock(WebResourceRequest::class.java)
        `when`(cleanRequest.url).thenReturn(Uri.parse("https://www.github.com"))

        assertFalse(adBlocker.shouldBlock(cleanRequest))
    }
}
