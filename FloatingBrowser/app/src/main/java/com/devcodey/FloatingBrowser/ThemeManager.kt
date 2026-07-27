package com.floatingbrowser

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class ThemeManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    
    var isDarkMode: Boolean
        get() = prefs.getBoolean("dark_mode", true)
        set(value) = prefs.edit { putBoolean("dark_mode", value) }
    
    var accentColor: Int
        get() = prefs.getInt("accent_color", 0xFF667eea.toInt())
        set(value) = prefs.edit { putInt("accent_color", value) }
    
    var windowOpacity: Float
        get() = prefs.getFloat("window_opacity", 0.95f)
        set(value) = prefs.edit { putFloat("window_opacity", value.coerceIn(0.3f, 1.0f)) }
}
