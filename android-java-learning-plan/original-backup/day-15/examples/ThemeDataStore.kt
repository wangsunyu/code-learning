package com.example.day15

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "theme_settings")

object ThemeKeys {
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val ACCENT_COLOR = intPreferencesKey("accent_color")
    val FONT_SCALE = floatPreferencesKey("font_scale")
}

class ThemeRepository(private val context: Context) {

    val themeFlow: Flow<ThemeConfig> = context.dataStore.data.map { prefs ->
        ThemeConfig(
            darkMode = prefs[ThemeKeys.DARK_MODE] ?: false,
            accentColor = prefs[ThemeKeys.ACCENT_COLOR] ?: 0xFF6200EE.toInt(),
            fontScale = prefs[ThemeKeys.FONT_SCALE] ?: 1.0f
        )
    }

    suspend fun saveTheme(config: ThemeConfig) {
        context.dataStore.edit { prefs ->
            prefs[ThemeKeys.DARK_MODE] = config.darkMode
            prefs[ThemeKeys.ACCENT_COLOR] = config.accentColor
            prefs[ThemeKeys.FONT_SCALE] = config.fontScale
        }
    }
}

data class ThemeConfig(
    val darkMode: Boolean,
    val accentColor: Int,
    val fontScale: Float
)
