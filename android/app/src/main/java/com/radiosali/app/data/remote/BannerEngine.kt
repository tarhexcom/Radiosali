package com.radiosali.app.data.remote

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.radiosali.app.domain.model.CentralBannerSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CentralBannerManifest(
    val version: Int = 1,
    val source: String? = null,
    val slots: Map<String, CentralBannerSlot> = emptyMap()
)

/**
 * Central Homepage Banner Engine — fetched directly from the Radiosali Engine
 * (`https://radio.salehbazar.com/public/api/v1/banners`), with fallback to the
 * bundled manifest in `assets/central-banners.json`.
 *
 * Audio ad-breaks and policies run on the same Radiosali Engine:
 * - GET /channels/{slug}/now (returns `ads` policy)
 * - GET /channels/{slug}/ad-break (returns companion ad item)
 * - POST /ads/track-{quartile|complete|click} (telemetry)
 */
object BannerEngine {
    private val gson = Gson()

    suspend fun loadBannerSlots(context: Context): Map<String, CentralBannerSlot> =
        withContext(Dispatchers.IO) {
            val local = loadLocalManifest(context)
            try {
                val response = NetworkModule.api.getBannersRaw()
                if (!response.isSuccessful) {
                    return@withContext local
                }
                val body = response.body()?.string().orEmpty()
                if (body.isBlank()) return@withContext local
                val parsed = gson.fromJson(body, CentralBannerManifest::class.java)
                if (parsed?.slots.isNullOrEmpty()) local else local + parsed.slots
            } catch (e: Exception) {
                Log.w(
                    "RadiosaliBanner",
                    "op=load_engine_banners ex=${e.javaClass.name} msg=${e.message.orEmpty()}"
                )
                local
            }
        }

    private fun loadLocalManifest(context: Context): Map<String, CentralBannerSlot> {
        return try {
            val json = context.assets.open("central-banners.json").bufferedReader().use { it.readText() }
            gson.fromJson(json, CentralBannerManifest::class.java)?.slots.orEmpty()
        } catch (e: Exception) {
            Log.w(
                "RadiosaliBanner",
                "op=load_local_banners ex=${e.javaClass.name} msg=${e.message.orEmpty()}"
            )
            emptyMap()
        }
    }
}
