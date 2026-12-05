package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shake_roll_preferences"
)

interface SnowPreferenceStore {
    val isSnowEnabled: Flow<Boolean>
    suspend fun setSnowEnabled(enabled: Boolean)
}

class DataStoreSnowPreferenceStore(context: Context) : SnowPreferenceStore {

    private val appContext = context.applicationContext

    override val isSnowEnabled: Flow<Boolean> = appContext.appPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[KEY_SNOW_ENABLED] ?: true
        }

    override suspend fun setSnowEnabled(enabled: Boolean) {
        appContext.appPreferencesDataStore.edit { preferences ->
            preferences[KEY_SNOW_ENABLED] = enabled
        }
    }

    private companion object {
        val KEY_SNOW_ENABLED = booleanPreferencesKey("snow_shower_enabled")
    }
}
