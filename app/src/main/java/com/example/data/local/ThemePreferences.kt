package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shopsphere_prefs"
)

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val activeCityKey = stringPreferencesKey("active_delivery_city")

    val darkModeFlow: Flow<Boolean> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val activeCityFlow: Flow<String> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[activeCityKey] ?: "Lahore, Punjab"
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.shopPreferencesDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setActiveCity(city: String) {
        context.shopPreferencesDataStore.edit { prefs ->
            prefs[activeCityKey] = city
        }
    }
}
