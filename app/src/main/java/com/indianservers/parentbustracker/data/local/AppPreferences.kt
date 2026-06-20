package com.indianservers.parentbustracker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.parentbustracker.core.network.NetworkConstants
import com.indianservers.parentbustracker.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "parent_bus_tracker_settings",
)

class AppPreferences(
    context: Context,
) {
    private val dataStore = context.settingsDataStore

    val appSettings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            AppSettings(
                apiBaseUrl = preferences[API_BASE_URL].orEmpty(),
                selectedBusId = preferences[SELECTED_BUS_ID].orEmpty(),
                selectedStopId = preferences[SELECTED_STOP_ID].orEmpty(),
                alertsEnabled = preferences[ALERTS_ENABLED] ?: true,
                notificationsEnabled = preferences[NOTIFICATIONS_ENABLED] ?: false,
            )
        }

    suspend fun saveSettings(
        apiBaseUrl: String,
        selectedBusId: String,
        selectedStopId: String,
        alertsEnabled: Boolean,
        notificationsEnabled: Boolean,
    ) {
        dataStore.edit { preferences ->
            preferences[API_BASE_URL] = apiBaseUrl.trim()
            preferences[SELECTED_BUS_ID] = selectedBusId.trim()
            preferences[SELECTED_STOP_ID] = selectedStopId.trim()
            preferences[ALERTS_ENABLED] = alertsEnabled
            preferences[NOTIFICATIONS_ENABLED] = notificationsEnabled
        }
    }

    suspend fun resetSettings() {
        dataStore.edit { preferences ->
            preferences[API_BASE_URL] = NetworkConstants.DEFAULT_API_BASE_URL
            preferences[SELECTED_BUS_ID] = ""
            preferences[SELECTED_STOP_ID] = ""
            preferences[ALERTS_ENABLED] = true
            preferences[NOTIFICATIONS_ENABLED] = false
        }
    }

    private companion object {
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val SELECTED_BUS_ID = stringPreferencesKey("selected_bus_id")
        val SELECTED_STOP_ID = stringPreferencesKey("selected_stop_id")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }
}
