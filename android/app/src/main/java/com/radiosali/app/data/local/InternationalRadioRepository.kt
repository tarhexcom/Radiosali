package com.radiosali.app.data.local

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Keep
data class InternationalRadioStation(
    val id: String = "",
    val n: String = "",
    val u: String = "",
    val a: String? = null,
    val c: String = "XX",
    val cn: String = "",
    val l: String = "other",
    val g: String = "pop",
    val b: Int = 128,
    val k: String = "MP3",
    val v: Int = 0,
    val f: String? = null
)

data class InternationalRadioLoadResult(
    val stations: List<InternationalRadioStation>,
    val skippedCount: Int = 0,
    val error: String? = null
)

object InternationalRadioCatalog {
    @Volatile
    private var cached: List<InternationalRadioStation>? = null

    val genreOrder = listOf(
        "pop", "rock", "jazz", "classical", "electronic",
        "ambient", "hiphop", "oldies", "news", "folk"
    )

    val genreLabels: Map<String, String> = mapOf(
        "pop" to "پاپ",
        "rock" to "راک",
        "jazz" to "جاز",
        "classical" to "کلاسیک",
        "electronic" to "الکترونیک",
        "ambient" to "آرامش و لانج",
        "hiphop" to "هیپ‌هاپ و آراندبی",
        "oldies" to "قدیمی و رترو",
        "news" to "اخبار و گفتگو",
        "folk" to "فولک و سنتی"
    )

    val languageLabels: Map<String, String> = mapOf(
        "fa" to "فارسی",
        "en" to "انگلیسی",
        "de" to "آلمانی",
        "fr" to "فرانسوی",
        "es" to "اسپانیایی",
        "it" to "ایتالیایی",
        "tr" to "ترکی",
        "ar" to "عربی",
        "ru" to "روسی",
        "pt" to "پرتغالی",
        "nl" to "هلندی",
        "ja" to "ژاپنی",
        "pl" to "لهستانی",
        "sv" to "سوئدی",
        "el" to "یونانی",
        "ko" to "کره‌ای",
        "hi" to "هندی",
        "zh" to "چینی",
        "uk" to "اوکراینی",
        "ro" to "رومانیایی",
        "cs" to "چکی",
        "no" to "نروژی",
        "da" to "دانمارکی",
        "fi" to "فنلاندی",
        "hu" to "مجاری",
        "other" to "سایر زبان‌ها"
    )

    val countryLabels: Map<String, String> = mapOf(
        "IR" to "ایران",
        "US" to "آمریکا",
        "GB" to "بریتانیا",
        "DE" to "آلمان",
        "FR" to "فرانسه",
        "IT" to "ایتالیا",
        "ES" to "اسپانیا",
        "TR" to "ترکیه",
        "CA" to "کانادا",
        "AU" to "استرالیا",
        "NL" to "هلند",
        "CH" to "سوئیس",
        "AT" to "اتریش",
        "SE" to "سوئد",
        "NO" to "نروژ",
        "DK" to "دانمارک",
        "FI" to "فنلاند",
        "BE" to "بلژیک",
        "PT" to "پرتغال",
        "PL" to "لهستان",
        "RU" to "روسیه",
        "UA" to "اوکراین",
        "GR" to "یونان",
        "JP" to "ژاپن",
        "KR" to "کره جنوبی",
        "CN" to "چین",
        "IN" to "هند",
        "BR" to "برزیل",
        "MX" to "مکزیک",
        "AR" to "آرژانتین",
        "CO" to "کلمبیا",
        "CL" to "شیلی",
        "AE" to "امارات",
        "SA" to "عربستان",
        "EG" to "مصر",
        "LB" to "لبنان",
        "JO" to "اردن",
        "KW" to "کویت",
        "QA" to "قطر",
        "TN" to "تونس",
        "MA" to "مراکش",
        "DZ" to "الجزایر",
        "IQ" to "عراق",
        "AF" to "افغانستان",
        "HU" to "مجارستان",
        "CZ" to "چک",
        "RO" to "رومانی",
        "BG" to "بلغارستان",
        "IE" to "ایرلند",
        "NZ" to "نیوزیلند",
        "SG" to "سنگاپور",
        "TH" to "تایلند",
        "ID" to "اندونزی",
        "PH" to "فیلیپین",
        "ZA" to "آفریقای جنوبی",
        "PE" to "پرو",
        "VE" to "ونزوئلا",
        "EC" to "اکوادور",
        "UY" to "اروگوئه",
        "CU" to "کوبا",
        "DO" to "دومینیکن",
        "RS" to "صربستان",
        "HR" to "کرواسی",
        "SK" to "اسلواکی",
        "CY" to "قبرس",
        "AZ" to "آذربایجان",
        "AM" to "ارمنستان",
        "GE" to "گرجستان",
        "KZ" to "قزاقستان",
        "PK" to "پاکستان",
        "SY" to "سوریه",
        "OM" to "عمان",
        "BH" to "بحرین",
        "MY" to "مالزی",
        "VN" to "ویتنام",
        "TW" to "تایوان",
        "ET" to "اتیوپی",
        "NG" to "نیجریه",
        "KE" to "کنیا",
        "LY" to "لیبی",
        "XX" to "بین‌المللی"
    )

    private val monogramPalettes = listOf(
        Color(0xFF1F7A6F) to Color(0xFFE6F6F3),
        Color(0xFF5B47BE) to Color(0xFFEFECFC),
        Color(0xFFB45309) to Color(0xFFFEF3C7),
        Color(0xFF0369A1) to Color(0xFFE0F2FE),
        Color(0xFFBE123C) to Color(0xFFFFE4E6),
        Color(0xFF4338CA) to Color(0xFFE0E7FF),
        Color(0xFF0F766E) to Color(0xFFCCFBF1),
        Color(0xFF9A3412) to Color(0xFFFFEDD5)
    )

    fun getGenreLabel(code: String): String = genreLabels[code] ?: code

    fun getLanguageLabel(code: String): String = languageLabels[code] ?: code

    fun getCountryLabel(code: String, fallback: String = ""): String =
        countryLabels[code] ?: fallback.takeIf { it.isNotBlank() } ?: code

    fun getCountryFlag(code: String): String {
        val cc = code.uppercase().trim()
        if (cc.length != 2 || cc == "XX" || !cc.all { it in 'A'..'Z' }) return "🌐"
        val first = 0x1F1E6 + (cc[0].code - 'A'.code)
        val second = 0x1F1E6 + (cc[1].code - 'A'.code)
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun getMonogramColors(seed: String): Pair<Color, Color> {
        var hash = 0
        for (ch in seed) hash = hash * 31 + ch.code
        val idx = kotlin.math.abs(hash) % monogramPalettes.size
        return monogramPalettes[idx]
    }

    fun getInitials(name: String): String {
        val cleaned = name.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").trim()
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.isEmpty() -> "FM"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words[0].first()}${words[1].first()}".uppercase()
        }
    }

    fun toPlayable(station: InternationalRadioStation): PlayableItem {
        val country = getCountryLabel(station.c, station.cn)
        val genre = getGenreLabel(station.g)
        val lang = getLanguageLabel(station.l)
        return PlayableItem(
            uid = "intl:${station.id}",
            id = station.id,
            kind = PlayableKind.LIVE,
            title = station.n,
            artist = "$country · $genre",
            subtitle = "$country · $genre · $lang · ${station.b} kbps",
            coverUrl = station.f?.takeIf { it.isNotBlank() },
            url = station.u,
            directUrl = station.u,
            mirrors = station.a?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList(),
            channelSlug = null,
            channelName = country,
            style = genre,
            description = "$country · $genre · $lang · ${station.k} ${station.b} kbps"
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun sanitizeStation(station: InternationalRadioStation): InternationalRadioStation {
        val safeId = (station.id as String?).orEmpty().trim()
        val safeName = (station.n as String?).orEmpty().trim()
        val safeUrl = (station.u as String?).orEmpty().trim()
        val safeAlt = station.a?.trim()?.takeIf { it.isNotEmpty() }
        val safeCountry = (station.c as String?).orEmpty().trim().uppercase().ifBlank { "XX" }
        val safeCountryName = (station.cn as String?).orEmpty().trim()
        val safeLang = (station.l as String?).orEmpty().trim().lowercase().ifBlank { "other" }
        val safeGenre = (station.g as String?).orEmpty().trim().lowercase().ifBlank { "pop" }
        val safeBitrate = if (station.b in 8..2048) station.b else 128
        val safeCodec = (station.k as String?).orEmpty().trim().ifBlank { "MP3" }
        val safeVotes = station.v.coerceAtLeast(0)
        val safeFavicon = station.f?.trim()?.takeIf { it.isNotEmpty() }
        return station.copy(
            id = safeId,
            n = safeName,
            u = safeUrl,
            a = safeAlt,
            c = safeCountry,
            cn = safeCountryName,
            l = safeLang,
            g = safeGenre,
            b = safeBitrate,
            k = safeCodec,
            v = safeVotes,
            f = safeFavicon
        )
    }

    private fun readNullableString(reader: JsonReader): String? {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                null
            }
            JsonToken.STRING -> reader.nextString()
            else -> {
                reader.skipValue()
                null
            }
        }
    }

    private fun readSafeInt(reader: JsonReader, defaultValue: Int): Int {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                defaultValue
            }
            JsonToken.NUMBER -> try {
                reader.nextInt()
            } catch (_: Exception) {
                reader.skipValue()
                defaultValue
            }
            JsonToken.STRING -> try {
                reader.nextString().trim().toIntOrNull() ?: defaultValue
            } catch (_: Exception) {
                defaultValue
            }
            else -> {
                reader.skipValue()
                defaultValue
            }
        }
    }

    /**
     * Streaming parser immune to R8 generic TypeToken erasure and low on peak memory
     * for large catalogs (20,000+ stations). Skips malformed entries and deduplicates by ID.
     */
    fun parseStationsFromReader(reader: JsonReader): InternationalRadioLoadResult {
        val next = try {
            reader.peek()
        } catch (e: Exception) {
            throw JsonParseException("International radio asset JSON is empty or malformed", e)
        }
        if (next != JsonToken.BEGIN_ARRAY) {
            throw JsonParseException("Expected JSON array in international_radios.json")
        }
        val stations = ArrayList<InternationalRadioStation>(1024)
        val seenIds = HashSet<String>(1024)
        var skipped = 0

        reader.beginArray()
        while (reader.hasNext()) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                reader.skipValue()
                skipped++
                continue
            }
            var id = ""
            var n = ""
            var u = ""
            var a: String? = null
            var c = "XX"
            var cn = ""
            var l = "other"
            var g = "pop"
            var b = 128
            var k = "MP3"
            var v = 0
            var f: String? = null
            var malformed = false

            try {
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = readNullableString(reader).orEmpty()
                        "n" -> n = readNullableString(reader).orEmpty()
                        "u" -> u = readNullableString(reader).orEmpty()
                        "a" -> a = readNullableString(reader)
                        "c" -> c = readNullableString(reader).orEmpty()
                        "cn" -> cn = readNullableString(reader).orEmpty()
                        "l" -> l = readNullableString(reader).orEmpty()
                        "g" -> g = readNullableString(reader).orEmpty()
                        "b" -> b = readSafeInt(reader, 128)
                        "k" -> k = readNullableString(reader).orEmpty()
                        "v" -> v = readSafeInt(reader, 0)
                        "f" -> f = readNullableString(reader)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            } catch (_: Exception) {
                malformed = true
            }

            if (malformed) {
                skipped++
                continue
            }

            val clean = sanitizeStation(
                InternationalRadioStation(
                    id = id,
                    n = n,
                    u = u,
                    a = a,
                    c = c,
                    cn = cn,
                    l = l,
                    g = g,
                    b = b,
                    k = k,
                    v = v,
                    f = f
                )
            )
            if (clean.id.isBlank() || clean.n.isBlank() || clean.u.isBlank()) {
                skipped++
                continue
            }
            if (!seenIds.add(clean.id)) {
                skipped++
                continue
            }
            stations.add(clean)
        }
        reader.endArray()

        return InternationalRadioLoadResult(stations = stations, skippedCount = skipped)
    }

    /**
     * Pure-JVM parser immune to R8 generic TypeToken erasure.
     * Skips malformed individual entries and deduplicates by station ID.
     */
    @Suppress("UNUSED_PARAMETER")
    fun parseStationsJson(json: String, gson: Gson = Gson()): InternationalRadioLoadResult {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) {
            throw JsonParseException("International radio asset JSON is empty")
        }
        return JsonReader(StringReader(trimmed)).use { reader ->
            parseStationsFromReader(reader)
        }
    }

    suspend fun loadFromAssetsResult(context: Context): InternationalRadioLoadResult {
        cached?.let { return InternationalRadioLoadResult(stations = it) }
        return withContext(Dispatchers.IO) {
            cached?.let { return@withContext InternationalRadioLoadResult(stations = it) }
            try {
                val result = context.assets.open("international_radios.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { buffered ->
                        JsonReader(buffered).use { reader ->
                            parseStationsFromReader(reader)
                        }
                    }
                if (result.skippedCount > 0) {
                    Log.w(
                        "RadiosaliLive",
                        "op=load_intl_assets screen=LiveRadioScreen skipped=${result.skippedCount} loaded=${result.stations.size}"
                    )
                }
                if (result.stations.isNotEmpty()) {
                    cached = result.stations
                }
                result
            } catch (e: Exception) {
                Log.e(
                    "RadiosaliLive",
                    "op=load_intl_assets screen=LiveRadioScreen ex=${e.javaClass.name} msg=${e.message.orEmpty()}",
                    e
                )
                InternationalRadioLoadResult(
                    stations = emptyList(),
                    error = "امکان بارگذاری فهرست رادیوهای بین‌المللی وجود ندارد."
                )
            }
        }
    }

    suspend fun loadFromAssets(context: Context): List<InternationalRadioStation> =
        loadFromAssetsResult(context).stations
}
