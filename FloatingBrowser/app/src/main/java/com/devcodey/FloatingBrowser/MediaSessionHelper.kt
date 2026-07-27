package com.floatingbrowser

import android.content.Context
import android.support.v4.media.session.MediaSessionCompat
import android.webkit.WebView

class MediaSessionHelper(context: Context, private val webView: WebView?) {
    
    private val mediaSession = MediaSessionCompat(context, "FloatingBrowser").apply {
        setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() {
                webView?.evaluateJavascript(
                    "document.querySelector('video, audio')?.play()",
                    null
                )
            }
            
            override fun onPause() {
                webView?.evaluateJavascript(
                    "document.querySelector('video, audio')?.pause()",
                    null
                )
            }
            
            override fun onSkipToNext() {
                webView?.evaluateJavascript(
                    "document.querySelector('video')?.currentTime += 10",
                    null
                )
            }
            
            override fun onSkipToPrevious() {
                webView?.evaluateJavascript(
                    "document.querySelector('video')?.currentTime -= 10",
                    null
                )
            }
        })
        isActive = true
    }
    
    fun release() {
        mediaSession.release()
    }
}
