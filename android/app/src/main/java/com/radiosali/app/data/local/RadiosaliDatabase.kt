package com.radiosali.app.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "liked_items")
data class LikedEntity(
    @PrimaryKey val uid: String,
    val payloadJson: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_items")
data class RecentEntity(
    @PrimaryKey val uid: String,
    val payloadJson: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_downloads")
data class DownloadEntity(
    @PrimaryKey val uid: String,
    val payloadJson: String,
    val status: String,
    val progress: Int,
    val localPath: String?,
    val bytes: Long,
    val error: String?,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_playlists")
data class UserPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val itemsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM liked_items ORDER BY addedAt DESC")
    fun observeLiked(): Flow<List<LikedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiked(entity: LikedEntity)

    @Query("SELECT * FROM liked_items WHERE uid = :uid LIMIT 1")
    suspend fun getLikedByUid(uid: String): LikedEntity?

    @Query("DELETE FROM liked_items WHERE uid = :uid")
    suspend fun deleteLiked(uid: String)

    @Query("SELECT * FROM recent_items ORDER BY playedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<RecentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecent(entity: RecentEntity)

    @Query("DELETE FROM recent_items")
    suspend fun clearRecent()

    @Query("SELECT * FROM offline_downloads ORDER BY updatedAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM offline_downloads WHERE uid = :uid LIMIT 1")
    suspend fun getDownload(uid: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadEntity)

    @Query("DELETE FROM offline_downloads WHERE uid = :uid")
    suspend fun deleteDownload(uid: String)

    @Query("DELETE FROM offline_downloads")
    suspend fun clearDownloads()

    @Query("SELECT * FROM user_playlists ORDER BY createdAt DESC")
    fun observeUserPlaylists(): Flow<List<UserPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPlaylist(entity: UserPlaylistEntity)

    @Query("DELETE FROM user_playlists WHERE id = :id")
    suspend fun deleteUserPlaylist(id: String)

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 10")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

@Database(
    entities = [
        LikedEntity::class,
        RecentEntity::class,
        DownloadEntity::class,
        UserPlaylistEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RadiosaliDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        @Volatile
        private var INSTANCE: RadiosaliDatabase? = null

        fun getInstance(context: Context): RadiosaliDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RadiosaliDatabase::class.java,
                    "radiosali.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
