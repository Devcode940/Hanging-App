package com.floatingbrowser.model

data class SearchSuggestion(
    val text: String,
    val type: SuggestionType,
    val url: String? = null
)

enum class SuggestionType {
    HISTORY, BOOKMARK, SEARCH, URL
}
