package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sharebill_device_prefs")

class DevicePreferences(private val context: Context) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val OFFLINE_TRIAL_ACTIVE = booleanPreferencesKey("offline_trial_active")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
    }

    val offlineTrialFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_TRIAL_ACTIVE] ?: false
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun setOfflineTrialActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OFFLINE_TRIAL_ACTIVE] = active
        }
    }
}
