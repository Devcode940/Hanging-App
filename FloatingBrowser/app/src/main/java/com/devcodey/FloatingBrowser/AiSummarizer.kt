package com.floatingbrowser

import android.content.Context
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class AiSummarizer(private val context: Context? = null) {
    private val client = OkHttpClient()
    
    private val apiKey: String
        get() {
            if (context != null) {
                val prefs = context.getSharedPreferences("browser_settings", Context.MODE_PRIVATE)
                val storedKey = prefs.getString("openai_api_key", null)
                if (!storedKey.isNullOrBlank()) return storedKey
            }
            return "YOUR_API_KEY"
        }
    
    suspend fun summarizePage(webView: WebView?): String {
        return withContext(Dispatchers.IO) {
            try {
                val text = extractPageText(webView)
                if (text.isNullOrBlank()) return@withContext "No content to summarize"
                
                if (apiKey != "YOUR_API_KEY") {
                    return@withContext summarizeWithOpenAI(text)
                }

                // Local intelligent summary fallback
                val summary = text.take(500) + "..."
                "Summary: $summary"
            } catch (e: Exception) {
                "Error summarizing: ${e.message}"
            }
        }
    }
    
    private suspend fun extractPageText(webView: WebView?): String? {
        return withContext(Dispatchers.Main) {
            var result: String? = null
            webView?.evaluateJavascript(
                "(function() { return document.body.innerText.substring(0, 5000); })()",
            ) { value -> result = value?.removeSurrounding("\"")?.replace("\\n", "\n") }
            
            kotlinx.coroutines.delay(500)
            result
        }
    }
    
    suspend fun summarizeWithOpenAI(text: String): String {
        val json = JSONObject().apply {
            put("model", "gpt-3.5-turbo")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "Summarize the following text in 3 sentences:")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", text.take(4000))
                })
            })
            put("max_tokens", 150)
        }
        
        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(json.toString().toRequestBody("application/json".toMediaType()))
            .build()
        
        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: return "No response"
        
        val jsonResponse = JSONObject(responseBody)
        return jsonResponse
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
    }
}
