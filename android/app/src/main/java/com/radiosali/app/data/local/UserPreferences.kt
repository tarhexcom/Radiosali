package com.radiosali.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "radiosali_prefs")

class UserPreferences(private val context: Context) {
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    private val KEY_LANGUAGE = stringPreferencesKey("language")
    private val KEY_BANNER_ENDPOINT = stringPreferencesKey("central_banner_endpoint")

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { it[KEY_DARK_THEME] ?: false }
    val language: Flow<String> = context.dataStore.data.map { it[KEY_LANGUAGE] ?: "fa" }
    val bannerEndpoint: Flow<String> = context.dataStore.data.map { it[KEY_BANNER_ENDPOINT] ?: "" }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[KEY_DARK_THEME] = dark }
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = lang }
    }

    suspend fun setBannerEndpoint(url: String) {
        context.dataStore.edit { it[KEY_BANNER_ENDPOINT] = url.trim() }
    }
}
