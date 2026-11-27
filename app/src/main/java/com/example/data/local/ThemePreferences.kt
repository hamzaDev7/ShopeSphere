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
    private val orderAlertsKey = booleanPreferencesKey("order_notifications_enabled")
    private val promoAlertsKey = booleanPreferencesKey("promo_alerts_enabled")
    private val reviewAlertsKey = booleanPreferencesKey("review_alerts_enabled")

    val darkModeFlow: Flow<Boolean> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val activeCityFlow: Flow<String> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[activeCityKey] ?: "Lahore, Punjab"
    }

    val orderAlertsFlow: Flow<Boolean> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[orderAlertsKey] ?: true
    }

    val promoAlertsFlow: Flow<Boolean> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[promoAlertsKey] ?: true
    }

    val reviewAlertsFlow: Flow<Boolean> = context.shopPreferencesDataStore.data.map { prefs ->
        prefs[reviewAlertsKey] ?: true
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

    suspend fun setOrderAlerts(enabled: Boolean) {
        context.shopPreferencesDataStore.edit { prefs ->
            prefs[orderAlertsKey] = enabled
        }
    }

    suspend fun setPromoAlerts(enabled: Boolean) {
        context.shopPreferencesDataStore.edit { prefs ->
            prefs[promoAlertsKey] = enabled
        }
    }

    suspend fun setReviewAlerts(enabled: Boolean) {
        context.shopPreferencesDataStore.edit { prefs ->
            prefs[reviewAlertsKey] = enabled
        }
    }
}
