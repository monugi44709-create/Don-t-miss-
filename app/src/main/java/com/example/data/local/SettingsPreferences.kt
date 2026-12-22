package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.NumberFormatStyle
import com.example.data.model.RefreshInterval
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "currency_settings")

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_FROM = stringPreferencesKey("default_from")
        val DEFAULT_TO = stringPreferencesKey("default_to")
        val NUMBER_FORMAT = stringPreferencesKey("number_format")
        val REFRESH_INTERVAL = stringPreferencesKey("refresh_interval")
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            defaultFromCurrency = prefs[Keys.DEFAULT_FROM] ?: "INR",
            defaultToCurrency = prefs[Keys.DEFAULT_TO] ?: "USD",
            numberFormat = prefs[Keys.NUMBER_FORMAT]?.let { name ->
                NumberFormatStyle.entries.firstOrNull { it.name == name }
            } ?: NumberFormatStyle.INTERNATIONAL,
            refreshInterval = prefs[Keys.REFRESH_INTERVAL]?.let { name ->
                RefreshInterval.entries.firstOrNull { it.name == name }
            } ?: RefreshInterval.FIFTEEN_MIN,
            language = prefs[Keys.LANGUAGE]?.let { name ->
                AppLanguage.entries.firstOrNull { it.name == name }
            } ?: AppLanguage.ENGLISH,
            autoSaveConversions = prefs[Keys.AUTO_SAVE] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultFromCurrency(code: String) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_FROM] = code.uppercase() }
    }

    suspend fun setDefaultToCurrency(code: String) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_TO] = code.uppercase() }
    }

    suspend fun setNumberFormat(style: NumberFormatStyle) {
        context.settingsDataStore.edit { it[Keys.NUMBER_FORMAT] = style.name }
    }

    suspend fun setRefreshInterval(interval: RefreshInterval) {
        context.settingsDataStore.edit { it[Keys.REFRESH_INTERVAL] = interval.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }
}
