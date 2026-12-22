package com.radiosali.app.data.remote

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.radiosali.app.BuildConfig
import com.radiosali.app.domain.model.CentralBannerSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

data class CentralBannerManifest(
    val version: Int = 1,
    val slots: Map<String, CentralBannerSlot> = emptyMap()
)

/**
 * Central Homepage Banner Engine — completely separate from audio voileh / ad-break streams.
 * Loads visual banner slots from:
 * 1) Custom remote JSON endpoint (DataStore preference or BuildConfig.CENTRAL_BANNERS_URL)
 * 2) Local bundled manifest in assets/central-banners.json
 */
object BannerEngine {
    private val gson = Gson()

    suspend fun loadBannerSlots(
        context: Context,
        customEndpoint: String? = null
    ): Map<String, CentralBannerSlot> = withContext(Dispatchers.IO) {
        val local = loadLocalManifest(context)
        val endpoint = customEndpoint?.trim()?.takeIf { it.isNotEmpty() }
            ?: BuildConfig.CENTRAL_BANNERS_URL.trim().takeIf { it.isNotEmpty() }

        if (endpoint == null) return@withContext local

        try {
            val request = Request.Builder().url(endpoint).header("Accept", "application/json").build()
            NetworkModule.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext local
                val body = response.body?.string().orEmpty()
                val parsed = gson.fromJson(body, CentralBannerManifest::class.java)
                if (parsed?.slots.isNullOrEmpty()) local else local + parsed.slots
            }
        } catch (e: Exception) {
            Log.w("RadiosaliBanner", "op=load_remote_banners ex=${e.javaClass.name} msg=${e.message.orEmpty()}", e)
            local
        }
    }

    private fun loadLocalManifest(context: Context): Map<String, CentralBannerSlot> {
        return try {
            val json = context.assets.open("central-banners.json").bufferedReader().use { it.readText() }
            gson.fromJson(json, CentralBannerManifest::class.java)?.slots.orEmpty()
        } catch (e: Exception) {
            Log.w("RadiosaliBanner", "op=load_local_banners ex=${e.javaClass.name} msg=${e.message.orEmpty()}", e)
            emptyMap()
        }
    }
}
