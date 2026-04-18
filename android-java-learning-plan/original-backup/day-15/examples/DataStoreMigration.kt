package com.example.day15

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Kotlin DataStore example with idempotent SharedPreferences migration.
 * Shows reactive reads via Flow and atomic batch edits.
 */

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_prefs",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context,
                "legacy_prefs"
            ) { sharedPrefs, prefs ->
                val migrated = prefs.toMutablePreferences()
                sharedPrefs.all.forEach { (k, v) ->
                    when (v) {
                        is String -> migrated[stringKey(k)] = v
                        is Boolean -> migrated[booleanKey(k)] = v
                        is Int -> migrated[intKey(k)] = v
                        is Long -> migrated[longKey(k)] = v
                        is Float -> migrated[floatKey(k)] = v
                        is Set<*> -> @Suppress("UNCHECKED_CAST")
                        migrated[stringSetKey(k)] = v as Set<String>
                    }
                }
                migrated
            }
        )
    },
    corruptionHandler = ReplaceFileCorruptionHandler {
        emptyPreferences()
    }
)

class DataStoreRepository(private val context: Context) {

    private val dataStore = context.dataStore

    suspend fun setUserName(name: String) {
        dataStore.edit { prefs ->
            prefs[stringKey("user_name")] = name
        }
    }

    suspend fun getUserName(): String? {
        return dataStore.data.first()[stringKey("user_name")]
    }

    suspend fun incrementLaunchCount() {
        dataStore.edit { prefs ->
            val current = prefs[intKey("launch_count")] ?: 0
            prefs[intKey("launch_count")] = current + 1
        }
    }

    /** Blocking helper for Java interop only; avoid on main thread. */
    fun getUserNameBlocking(): String? = runBlocking {
        getUserName()
    }
}
