package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cadenceDataStore by preferencesDataStore(name = "cadence_settings")

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.applicationContext.cadenceDataStore.data
        .map { prefs ->
            val raw = prefs[themeModeKey] ?: ThemeMode.SYSTEM.name
            ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.cadenceDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }
}
