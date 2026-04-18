package com.example.day24

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Repository that exposes settings as a hot StateFlow.
 * Using WhileSubscribed(5000) keeps the upstream alive briefly after the last
 * subscriber disappears, preventing restart costs during rapid configuration changes.
 */
class SettingsRepository(dataStore: DataStore<Preferences>) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: StateFlow<Settings> = dataStore.data
        .map { prefs ->
            Settings(
                darkMode = prefs[PreferencesKeys.DARK_MODE] ?: false,
                notifications = prefs[PreferencesKeys.NOTIFICATIONS] ?: true
            )
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
            initialValue = Settings.DEFAULT
        )
}

data class Settings(
    val darkMode: Boolean,
    val notifications: Boolean
) {
    companion object {
        val DEFAULT = Settings(darkMode = false, notifications = true)
    }
}

object PreferencesKeys {
    val DARK_MODE = androidx.datastore.preferences.core.booleanPreferencesKey("dark_mode")
    val NOTIFICATIONS = androidx.datastore.preferences.core.booleanPreferencesKey("notifications")
}
