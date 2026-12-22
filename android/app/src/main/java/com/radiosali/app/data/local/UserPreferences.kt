package com.radiosali.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "radiosali_prefs")

class UserPreferences(private val context: Context) {
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    private val KEY_LANGUAGE = stringPreferencesKey("language")
    private val KEY_BANNER_ENDPOINT = stringPreferencesKey("central_banner_endpoint")
    private val KEY_RECENT_PLAYLISTS = stringPreferencesKey("recent_playlist_slugs")
    private val KEY_PINNED_INTL = stringPreferencesKey("pinned_intl_ids")
    private val KEY_AD_FREE_ACTIVE = booleanPreferencesKey("bazaar_ad_free_active")
    private val KEY_AD_FREE_SKU = stringPreferencesKey("bazaar_ad_free_sku")
    private val KEY_REMEMBERED_EMAIL = stringPreferencesKey("remembered_gmail_email")

    private val safeData: Flow<Preferences> = context.dataStore.data.catch { err ->
        if (err is IOException) emit(emptyPreferences()) else throw err
    }

    val isDarkTheme: Flow<Boolean> = safeData.map { it[KEY_DARK_THEME] ?: false }
    val language: Flow<String> = safeData.map { it[KEY_LANGUAGE] ?: "fa" }
    val bannerEndpoint: Flow<String> = safeData.map { it[KEY_BANNER_ENDPOINT] ?: "" }
    val adFreeActive: Flow<Boolean> = safeData.map { it[KEY_AD_FREE_ACTIVE] ?: false }
    val adFreeSku: Flow<String?> = safeData.map { it[KEY_AD_FREE_SKU]?.takeIf { s -> s.isNotBlank() } }
    val rememberedEmail: Flow<String> = safeData.map { it[KEY_REMEMBERED_EMAIL]?.trim().orEmpty() }
    val recentPlaylistSlugs: Flow<List<String>> = safeData.map { prefs ->
        prefs[KEY_RECENT_PLAYLISTS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }
    val pinnedIntlIds: Flow<List<String>> = safeData.map { prefs ->
        prefs[KEY_PINNED_INTL]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[KEY_DARK_THEME] = dark }
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = lang }
    }

    suspend fun setBannerEndpoint(url: String) {
        context.dataStore.edit { it[KEY_BANNER_ENDPOINT] = url.trim() }
    }

    suspend fun recordRecentPlaylist(slug: String) {
        val clean = slug.trim().replace(",", "")
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_RECENT_PLAYLISTS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it != clean }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(20)
            prefs[KEY_RECENT_PLAYLISTS] = updated.joinToString(",")
        }
    }

    suspend fun togglePinnedIntl(stationId: String) {
        val clean = stationId.trim().replace(",", "")
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_PINNED_INTL]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val updated = if (clean in current) {
                current.filter { it != clean }
            } else {
                listOf(clean) + current
            }
            prefs[KEY_PINNED_INTL] = updated.joinToString(",")
        }
    }

    suspend fun mergePinnedIntl(ids: List<String>) {
        val cleanIncoming = ids.map { it.trim().replace(",", "") }.filter { it.isNotEmpty() }
        if (cleanIncoming.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_PINNED_INTL]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val merged = (current + cleanIncoming).distinct()
            prefs[KEY_PINNED_INTL] = merged.joinToString(",")
        }
    }

    suspend fun setAdFreeSubscription(active: Boolean, sku: String?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AD_FREE_ACTIVE] = active
            if (active && !sku.isNullOrBlank()) {
                prefs[KEY_AD_FREE_SKU] = sku.trim()
            } else {
                prefs.remove(KEY_AD_FREE_SKU)
            }
        }
    }

    suspend fun setRememberedEmail(email: String) {
        val clean = email.trim().lowercase()
        context.dataStore.edit { prefs ->
            if (clean.isNotEmpty()) {
                prefs[KEY_REMEMBERED_EMAIL] = clean
            } else {
                prefs.remove(KEY_REMEMBERED_EMAIL)
            }
        }
    }
}
