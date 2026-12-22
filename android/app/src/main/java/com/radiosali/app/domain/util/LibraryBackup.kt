package com.radiosali.app.domain.util

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.radiosali.app.data.local.ResumeEntry
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.UserPlaylistUi

data class RadiosaliLibraryBackup(
    @SerializedName("type") val type: String = LibraryBackupCodec.BACKUP_TYPE_TAG,
    @SerializedName("version") val version: Int = LibraryBackupCodec.BACKUP_FORMAT_VERSION,
    @SerializedName("exportedAt") val exportedAt: Long = System.currentTimeMillis(),
    @SerializedName("likedItems") val likedItems: List<PlayableItem> = emptyList(),
    @SerializedName("userPlaylists") val userPlaylists: List<UserPlaylistUi> = emptyList(),
    @SerializedName("recentItems") val recentItems: List<PlayableItem> = emptyList(),
    @SerializedName("pinnedIntlIds") val pinnedIntlIds: List<String> = emptyList(),
    @SerializedName("resumeItems") val resumeItems: List<ResumeEntry> = emptyList()
)

data class BackupImportSummary(
    val likedAdded: Int,
    val playlistsAdded: Int,
    val recentAdded: Int
)

object LibraryBackupCodec {
    const val BACKUP_TYPE_TAG = "radiosali_library_backup"
    const val BACKUP_FORMAT_VERSION = 1

    fun encode(
        likedItems: List<PlayableItem>,
        userPlaylists: List<UserPlaylistUi>,
        recentItems: List<PlayableItem>,
        pinnedIntlIds: List<String> = emptyList(),
        resumeItems: List<ResumeEntry> = emptyList(),
        gson: Gson = Gson()
    ): String {
        val payload = RadiosaliLibraryBackup(
            type = BACKUP_TYPE_TAG,
            version = BACKUP_FORMAT_VERSION,
            exportedAt = System.currentTimeMillis(),
            likedItems = likedItems,
            userPlaylists = userPlaylists,
            recentItems = recentItems.take(30),
            pinnedIntlIds = pinnedIntlIds.filter { it.isNotBlank() }.distinct(),
            resumeItems = resumeItems.take(16)
        )
        return gson.toJson(payload)
    }

    fun decode(raw: String, gson: Gson = Gson()): RadiosaliLibraryBackup {
        if (raw.isBlank()) throw IllegalArgumentException("فایل پشتیبان خالی است.")
        val parsed = try {
            gson.fromJson(raw, RadiosaliLibraryBackup::class.java)
        } catch (e: Exception) {
            throw IllegalArgumentException("فایل انتخاب‌شده JSON معتبر نیست.", e)
        } ?: throw IllegalArgumentException("ساختار فایل پشتیبان نامعتبر است.")

        if (parsed.type.isNotBlank() && parsed.type != BACKUP_TYPE_TAG) {
            throw IllegalArgumentException("این فایل متعلق به پشتیبان رادیو سالی نیست.")
        }

        val cleanLiked = parsed.likedItems.filter { it.uid.isNotBlank() && it.url.isNotBlank() }
        val cleanPlaylists = parsed.userPlaylists
            .filter { it.id.isNotBlank() }
            .map { pl ->
                pl.copy(
                    name = pl.name.trim().ifEmpty { "پلی‌لیست" },
                    items = pl.items.filter { it.uid.isNotBlank() && it.url.isNotBlank() }
                )
            }
        val cleanRecent = parsed.recentItems.filter { it.uid.isNotBlank() && it.url.isNotBlank() }.take(30)
        val cleanPinned = parsed.pinnedIntlIds.filter { it.isNotBlank() }.distinct()
        val cleanResume = parsed.resumeItems.filter { it.uid.isNotBlank() && it.positionSeconds >= 5.0 }.take(16)

        if (cleanLiked.isEmpty() && cleanPlaylists.isEmpty() && cleanRecent.isEmpty() && cleanPinned.isEmpty() && cleanResume.isEmpty()) {
            throw IllegalArgumentException("هیچ داده قابل بازیابی در این فایل پیدا نشد.")
        }

        return parsed.copy(
            type = BACKUP_TYPE_TAG,
            likedItems = cleanLiked,
            userPlaylists = cleanPlaylists,
            recentItems = cleanRecent,
            pinnedIntlIds = cleanPinned,
            resumeItems = cleanResume
        )
    }
}
