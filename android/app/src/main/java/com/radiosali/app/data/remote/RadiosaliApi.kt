package com.radiosali.app.data.remote

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.radiosali.app.domain.model.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class DataWrapper<T>(val data: T)

/**
 * Safely parses API detail responses that may arrive either unwrapped ({ "id": ... })
 * or wrapped ({ "data": { "id": ... } }), matching web src/services/radioApi.ts.
 */
object ApiResponseParser {
    private val gson = Gson()

    fun <T> parseWrappedOrRaw(body: String, clazz: Class<T>): T {
        val root = gson.fromJson(body, JsonObject::class.java)
            ?: throw IllegalStateException("پاسخ سرور خالی است.")
        val target = if (root.has("data") && root.get("data")?.isJsonObject == true) {
            root.getAsJsonObject("data")
        } else {
            root
        }
        return gson.fromJson(target, clazz)
            ?: throw IllegalStateException("ساختار اطلاعات دریافتی نامعتبر است.")
    }
}

data class PaginatedResponse<T>(
    val data: List<T> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerializedName("has_next_page") val hasNextPage: Boolean = false,
    val meta: TracksMeta? = null
)

data class ChannelNowMeta(
    @SerializedName("now_playing_title") val nowPlayingTitle: String? = null,
    @SerializedName("now_playing_artist") val nowPlayingArtist: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("stream_url") val streamUrl: String? = null,
    @SerializedName("title_fa") val titleFa: String? = null,
    val description: String? = null
)

data class ChannelNowItem(
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    @SerializedName("artist_slug") val artistSlug: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val url: String? = null,
    @SerializedName("direct_url") val directUrl: String? = null,
    val mirrors: List<String>? = null,
    val meta: ChannelNowMeta? = null
)

data class ChannelNowResponse(
    val channel: RadioChannel? = null,
    val item: ChannelNowItem? = null,
    val ads: CentralAdPolicy? = null
)

data class ChannelTracksBody(
    val channel: RadioChannel? = null,
    val tracks: List<RadioTrack> = emptyList()
)

data class RawAdItem(
    val type: String? = null,
    val id: String? = null,
    val title: String? = null,
    val artist: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("ad_kind") val adKind: String? = null,
    @SerializedName("ad_placement") val adPlacement: String? = null,
    val url: String? = null,
    @SerializedName("direct_url") val directUrl: String? = null,
    val mirrors: List<String>? = null,
    @SerializedName("duration_seconds") val durationSeconds: Int? = null,
    @SerializedName("cta_text") val ctaText: String? = null,
    @SerializedName("cta_url") val ctaUrl: String? = null,
    @SerializedName("telemetry_token") val telemetryToken: String? = null
)

data class AdBreakResponse(
    val item: RawAdItem? = null,
    val ads: CentralAdPolicy? = null,
    @SerializedName("burst_pending") val burstPending: Int = 0
)

data class ArtistFacetsResponse(
    val genres: List<RadioGenre> = emptyList()
)

data class AuthUserDto(
    val uid: String? = null,
    val email: String? = null,
    val isGmail: Boolean? = null,
    val emailVerified: Boolean? = null,
    val displayName: String? = null,
    val photoUrl: String? = null
)

data class AuthSessionResponse(
    val token: String? = null,
    val user: AuthUserDto? = null,
    val error: String? = null
)

data class AuthOtpRequestBody(
    val email: String
)

data class AuthOtpRequestResponse(
    val ok: Boolean = false,
    val email: String? = null,
    val isGmail: Boolean = false,
    val expiresInSeconds: Int = 300,
    val cooldownSeconds: Int = 60,
    val error: String? = null
)

data class AuthOtpVerifyBody(
    val email: String,
    val code: String
)

data class AuthGoogleBody(
    val idToken: String
)

data class AuthProfileUpdateBody(
    val displayName: String
)

data class AuthMeResponse(
    val user: AuthUserDto? = null,
    val error: String? = null
)

data class AuthErrorResponse(
    val error: String? = null,
    val message: String? = null
)

interface RadiosaliApi {
    @GET("channels")
    suspend fun getChannels(
        @Query("mode") mode: String,
        @Query("sort") sort: String = "popular",
        @Query("roots_only") rootsOnly: Int? = null
    ): DataWrapper<List<RadioChannel>>

    @GET("channels")
    suspend fun getChannelsRaw(
        @Query("mode") mode: String,
        @Query("sort") sort: String = "popular",
        @Query("roots_only") rootsOnly: Int? = null
    ): Response<ResponseBody>

    @GET("channels/{slug}")
    suspend fun getChannelDetail(@Path("slug") slug: String): DataWrapper<RadioChannel>

    @GET("channels/{slug}")
    suspend fun getChannelDetailRaw(@Path("slug") slug: String): Response<ResponseBody>

    @GET("channels/{slug}/tracks")
    suspend fun getChannelTracks(@Path("slug") slug: String): DataWrapper<ChannelTracksBody>

    @GET("channels/{slug}/now")
    suspend fun getChannelNow(@Path("slug") slug: String): ChannelNowResponse

    @GET("channels/{slug}/ad-break")
    suspend fun getAdBreak(
        @Path("slug") slug: String,
        @Query("continue") continueBurst: Int? = null,
        @Query("kind") kind: String? = null
    ): AdBreakResponse

    @GET("home/featured")
    suspend fun getFeaturedTracks(@Query("limit") limit: Int = 15): DataWrapper<List<RadioTrack>>

    @GET("tracks/recent")
    suspend fun getRecentTracks(@Query("limit") limit: Int = 30): DataWrapper<List<RadioTrack>>

    @GET("tracks/popular")
    suspend fun getPopularTracks(@Query("limit") limit: Int = 60): DataWrapper<List<RadioTrack>>

    @GET("tracks/recommended")
    suspend fun getRecommendedTracks(@Query("limit") limit: Int = 30): DataWrapper<List<RadioTrack>>

    @GET("albums")
    suspend fun getAlbums(
        @Query("limit") limit: Int = 60,
        @Query("q") q: String? = null
    ): DataWrapper<List<RadioAlbum>>

    @GET("albums/{slug}")
    suspend fun getAlbumDetail(@Path("slug") slug: String): DataWrapper<RadioAlbumDetail>

    @GET("artists")
    suspend fun getArtistsPage(
        @Query("paginated") paginated: Int = 1,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 36,
        @Query("sort") sort: String = "popular",
        @Query("q") q: String? = null,
        @Query("genre") genre: String? = null
    ): PaginatedResponse<RadioArtist>

    @GET("artists/facets")
    suspend fun getArtistFacets(): DataWrapper<ArtistFacetsResponse>

    @GET("artists/{slug}")
    suspend fun getArtistDetail(@Path("slug") slug: String): DataWrapper<RadioArtistDetail>

    @GET("artists/{slug}/tracks")
    suspend fun getArtistTracksPage(
        @Path("slug") slug: String,
        @Query("sort") sort: String = "popular",
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 50
    ): DataWrapper<ChannelTracksBody>

    @GET("genres")
    suspend fun getGenres(@Query("limit") limit: Int = 80): DataWrapper<List<RadioGenre>>

    @GET("genres/{slug}")
    suspend fun getGenreDetail(@Path("slug") slug: String): DataWrapper<RadioGenreDetail>

    @GET("podcasts")
    suspend fun getPodcastsPage(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 40
    ): PaginatedResponse<RadioPodcast>

    @GET("podcasts/{slug}")
    suspend fun getPodcastDetailRaw(@Path("slug") slug: String): Response<ResponseBody>

    @GET("audiobooks")
    suspend fun getAudiobooksPage(
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 40
    ): PaginatedResponse<RadioAudiobook>

    @GET("audiobooks/{slug}")
    suspend fun getAudiobookDetailRaw(@Path("slug") slug: String): Response<ResponseBody>

    @GET("search")
    suspend fun search(@Query("q") query: String): DataWrapper<SearchResults>

    @POST("ads/track-quartile")
    suspend fun reportAdQuartile(@Body body: Map<String, Any>)

    @POST("ads/track-complete")
    suspend fun reportAdComplete(@Body body: Map<String, Any>)

    @POST("ads/track-click")
    suspend fun reportAdClick(@Body body: Map<String, Any>)

    @GET("banners")
    suspend fun getBannersRaw(): Response<ResponseBody>

    @POST("auth/google")
    suspend fun authGoogle(@Body body: AuthGoogleBody): Response<ResponseBody>

    @POST("auth/email/request")
    suspend fun requestEmailOtp(@Body body: AuthOtpRequestBody): Response<ResponseBody>

    @POST("auth/email/verify")
    suspend fun verifyEmailOtp(@Body body: AuthOtpVerifyBody): Response<ResponseBody>

    @GET("auth/me")
    suspend fun getAuthMe(@Header("Authorization") bearer: String): Response<ResponseBody>

    @PATCH("auth/profile")
    suspend fun updateAuthProfile(
        @Header("Authorization") bearer: String,
        @Body body: AuthProfileUpdateBody
    ): Response<ResponseBody>

    @POST("auth/logout")
    suspend fun logoutAuth(@Header("Authorization") bearer: String): Response<ResponseBody>
}
