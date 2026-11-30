package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "resolve_ai_settings")

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val INSTANT_ALERTS = booleanPreferencesKey("instant_alerts")
        val SHARE_TELEMETRY = booleanPreferencesKey("share_telemetry")
        val VOICE_ASSIST = booleanPreferencesKey("voice_assist")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME] ?: ThemePreference.LIGHT.name
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName }
            ?: ThemePreference.LIGHT
        AppSettings(
            themePreference = theme,
            instantAlertsEnabled = prefs[Keys.INSTANT_ALERTS] ?: true,
            shareTelemetryOnHandoff = prefs[Keys.SHARE_TELEMETRY] ?: true,
            voiceAssistEnabled = prefs[Keys.VOICE_ASSIST] ?: true,
        )
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setInstantAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INSTANT_ALERTS] = enabled }
    }

    suspend fun setShareTelemetry(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHARE_TELEMETRY] = enabled }
    }

    suspend fun setVoiceAssist(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_ASSIST] = enabled }
    }
}
