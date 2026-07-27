package com.floatingbrowser

import android.content.Context
import com.floatingbrowser.database.AppDatabase
import com.floatingbrowser.model.SearchSuggestion
import com.floatingbrowser.model.SuggestionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class SmartSearch(context: Context) {
    private val historyDao = AppDatabase.getInstance(context).historyDao()
    
    suspend fun getSuggestions(query: String): List<SearchSuggestion> {
        val suggestions = mutableListOf<SearchSuggestion>()
        
        // Add from history
        val historyResults = historyDao.search(query)
        historyResults.forEach {
            suggestions.add(SearchSuggestion(it.title, SuggestionType.HISTORY, it.url))
        }
        
        // Add search suggestions from DuckDuckGo
        val searchSuggestions = fetchDuckDuckGoSuggestions(query)
        searchSuggestions.forEach {
            suggestions.add(SearchSuggestion(it, SuggestionType.SEARCH))
        }
        
        // Add direct URL if it looks like one
        if (query.contains(".") && !query.contains(" ")) {
            suggestions.add(0, SearchSuggestion("Go to: $query", SuggestionType.URL, "https://$query"))
        }
        
        return suggestions.take(8)
    }
    
    private suspend fun fetchDuckDuckGoSuggestions(query: String): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = URL("https://duckduckgo.com/ac/?q=$encoded&type=list")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Mozilla/5.0")
                
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(response)
                val suggestions = mutableListOf<String>()
                
                if (jsonArray.length() > 1) {
                    val results = jsonArray.getJSONArray(1)
                    for (i in 0 until results.length()) {
                        suggestions.add(results.getString(i))
                    }
                }
                suggestions
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}
