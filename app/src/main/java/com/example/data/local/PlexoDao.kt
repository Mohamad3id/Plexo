package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlexoDao {
    // Servers
    @Query("SELECT * FROM server_connections ORDER BY lastSyncedAt DESC")
    fun observeServers(): Flow<List<ServerConnectionEntity>>

    @Query("SELECT * FROM server_connections WHERE id = :serverId")
    suspend fun getServerById(serverId: Long): ServerConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: ServerConnectionEntity): Long

    @Update
    suspend fun updateServer(server: ServerConnectionEntity)

    @Query("DELETE FROM server_connections WHERE id = :serverId")
    suspend fun deleteServer(serverId: Long)

    @Query("DELETE FROM release_notifications WHERE serverId = :serverId")
    suspend fun clearNotificationsForServer(serverId: Long)

    @Query("DELETE FROM user_profiles WHERE serverId = :serverId")
    suspend fun clearProfilesForServer(serverId: Long)

    // Profiles
    @Query("SELECT * FROM user_profiles WHERE serverId = :serverId ORDER BY createdAt ASC")
    fun observeProfiles(serverId: Long): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId")
    suspend fun getProfileById(profileId: Long): UserProfileEntity?

    @Query("SELECT * FROM user_profiles WHERE serverId = :serverId ORDER BY createdAt ASC")
    suspend fun getProfilesOnce(serverId: Long): List<UserProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    @Query("UPDATE user_profiles SET picturePreset = :preset")
    suspend fun setAllProfilesPicturePreset(preset: String)

    // Catalog Media (Preserves Server Order)
    @Query("SELECT * FROM media_items WHERE serverId = :serverId ORDER BY serverOrder ASC, id ASC")
    fun observeMediaForServer(serverId: Long): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE serverId = :serverId ORDER BY serverOrder ASC, id ASC LIMIT :limit")
    suspend fun getFirstMediaPageForServer(serverId: Long, limit: Int): List<MediaItemEntity>

    @Query(
        "SELECT * FROM media_items WHERE serverId = :serverId AND " +
            "(serverOrder > :afterOrder OR (serverOrder = :afterOrder AND id > :afterId)) " +
            "ORDER BY serverOrder ASC, id ASC LIMIT :limit"
    )
    suspend fun getMediaPageAfter(
        serverId: Long,
        afterOrder: Int,
        afterId: String,
        limit: Int,
    ): List<MediaItemEntity>

    @Query(
        "SELECT id FROM media_items WHERE serverId = :serverId " +
            "ORDER BY serverOrder ASC, id ASC LIMIT :limit OFFSET :offset"
    )
    suspend fun getMediaIdPageForServer(serverId: Long, limit: Int, offset: Int): List<String>

    @Query("SELECT serverOrder FROM media_items WHERE id = :mediaId LIMIT 1")
    suspend fun getMediaOrderById(mediaId: String): Int?

    @Query(
        "SELECT id, serverId, title, originalTitle, groupKey, categoryName, type, streamUrl, " +
            "posterUrl, backdropUrl, SUBSTR(overview, 1, 1000) AS overview, " +
            "SUBSTR(overviewAr, 1, 1000) AS overviewAr, SUBSTR(genresCsv, 1, 400) AS genresCsv, " +
            "year, rating, durationMinutes, qualityLabel, " +
            "SUBSTR(audioLanguagesCsv, 1, 200) AS audioLanguagesCsv, " +
            "SUBSTR(subtitleLanguagesCsv, 1, 200) AS subtitleLanguagesCsv, " +
            "SUBSTR(castCsv, 1, 500) AS castCsv, SUBSTR(director, 1, 200) AS director, " +
            "addedTimestamp, seriesId, containerExtension, serverOrder, " +
            "SUBSTR(trailerUrl, 1, 500) AS trailerUrl " +
            "FROM media_items WHERE id = :mediaId LIMIT 1"
    )
    suspend fun getMediaByIdTruncated(mediaId: String): MediaItemEntity?

    @Query("SELECT id FROM media_items WHERE serverId = :serverId AND id > :afterId ORDER BY id ASC LIMIT :limit")
    suspend fun getMediaIdsPageAfter(serverId: Long, afterId: String, limit: Int): List<String>

    @Query("SELECT * FROM media_items WHERE id = :mediaId")
    suspend fun getMediaById(mediaId: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE serverId = :serverId AND groupKey = :groupKey")
    suspend fun getVersionsByGroupKey(serverId: Long, groupKey: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE serverId = :serverId AND type = :type AND posterUrl = :posterUrl AND posterUrl != '' LIMIT 80")
    suspend fun getVersionsByPosterUrl(serverId: Long, type: String, posterUrl: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE serverId = :serverId AND type = :type AND backdropUrl = :backdropUrl AND backdropUrl != '' LIMIT 80")
    suspend fun getVersionsByBackdropUrl(serverId: Long, type: String, backdropUrl: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE serverId = :serverId AND type = :type AND title LIKE :pattern ESCAPE '\\' LIMIT 120")
    suspend fun getVersionsByTitlePattern(serverId: Long, type: String, pattern: String): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaItems(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewMediaItems(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE serverId = :serverId")
    suspend fun clearMediaForServer(serverId: Long)

    @Transaction
    suspend fun replaceServerMedia(serverId: Long, items: List<MediaItemEntity>) {
        clearMediaForServer(serverId)
        items.chunked(10_000).forEach { chunk ->
            insertMediaItems(chunk)
        }
    }

    @Transaction
    suspend fun appendMediaItemsChunked(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        items.chunked(10_000).forEach { chunk ->
            insertMediaItems(chunk)
        }
    }

    @Transaction
    suspend fun appendNewMediaItemsChunked(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        items.chunked(10_000).forEach { chunk ->
            insertNewMediaItems(chunk)
        }
    }

    // Episodes
    @Query("SELECT * FROM episodes WHERE serverId = :serverId AND seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodesForSeries(serverId: Long, seriesId: String): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE serverId = :serverId AND seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    suspend fun getEpisodesOnce(serverId: Long, seriesId: String): List<EpisodeEntity>

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    suspend fun getEpisodeById(episodeId: String): EpisodeEntity?

    @Query("SELECT DISTINCT seriesId FROM episodes WHERE id IN (:episodeIds)")
    suspend fun getSeriesIdsForEpisodes(episodeIds: List<String>): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<EpisodeEntity>)

    @Query("DELETE FROM episodes WHERE serverId = :serverId AND seriesId = :seriesId")
    suspend fun clearEpisodesForSeries(serverId: Long, seriesId: String)

    @Transaction
    suspend fun replaceEpisodesForSeries(serverId: Long, seriesId: String, episodes: List<EpisodeEntity>) {
        clearEpisodesForSeries(serverId, seriesId)
        if (episodes.isNotEmpty()) {
            episodes.chunked(500).forEach { chunk ->
                insertEpisodes(chunk)
            }
        }
    }

    @Query("DELETE FROM episodes WHERE serverId = :serverId")
    suspend fun clearEpisodesForServer(serverId: Long)

    @Query("UPDATE media_items SET qualityLabel = :qualityLabel WHERE id = :mediaId AND qualityLabel != :qualityLabel")
    suspend fun updateMediaQuality(mediaId: String, qualityLabel: String)

    @Query("UPDATE episodes SET qualityLabel = :qualityLabel WHERE id = :episodeId AND qualityLabel != :qualityLabel")
    suspend fun updateEpisodeQuality(episodeId: String, qualityLabel: String)

    @Query("SELECT COUNT(*) FROM media_items WHERE serverId = :serverId")
    suspend fun getMediaCountForServer(serverId: Long): Int

    @Query("SELECT id FROM media_items WHERE serverId = :serverId")
    suspend fun getMediaIdsForServer(serverId: Long): List<String>

    @Query("DELETE FROM media_items WHERE serverId = :serverId AND id IN (:ids)")
    suspend fun deleteMediaItemsByIds(serverId: Long, ids: List<String>)

    @Transaction
    suspend fun deleteMediaItemsByIdsChunked(serverId: Long, ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(900).forEach { chunk ->
            deleteMediaItemsByIds(serverId, chunk)
        }
    }

    // Favorites
    @Query("SELECT mediaId FROM favorites WHERE profileId = :profileId ORDER BY addedAt DESC")
    fun observeFavoriteIds(profileId: Long): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun removeFavorite(profileId: Long, mediaId: String)

    // Watchlists
    @Query("SELECT * FROM watchlists WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeWatchlists(profileId: Long): Flow<List<WatchlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlist(watchlist: WatchlistEntity): Long

    @Query("DELETE FROM watchlists WHERE id = :watchlistId")
    suspend fun deleteWatchlist(watchlistId: Long)

    @Query("SELECT * FROM watchlist_items WHERE watchlistId IN (SELECT id FROM watchlists WHERE profileId = :profileId)")
    fun observeWatchlistItemsForProfile(profileId: Long): Flow<List<WatchlistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlistItem(item: WatchlistItemEntity)

    @Query("DELETE FROM watchlist_items WHERE watchlistId = :watchlistId AND mediaId = :mediaId")
    suspend fun removeWatchlistItem(watchlistId: Long, mediaId: String)

    // Watch History
    @Query("SELECT * FROM watch_history WHERE profileId = :profileId ORDER BY lastWatchedAt DESC")
    fun observeWatchHistory(profileId: Long): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE profileId = :profileId AND mediaId = :mediaId LIMIT 1")
    suspend fun getWatchHistoryEntry(profileId: Long, mediaId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchHistory(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun deleteHistoryItem(profileId: Long, mediaId: String)

    @Query("DELETE FROM watch_history WHERE profileId = :profileId")
    suspend fun clearHistory(profileId: Long)

    // Offline Downloads
    @Query("SELECT * FROM offline_downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeDownloads(profileId: Long): Flow<List<OfflineDownloadEntity>>

    @Query("SELECT * FROM offline_downloads WHERE id = :downloadId")
    suspend fun getDownloadById(downloadId: String): OfflineDownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: OfflineDownloadEntity)

    @Query("DELETE FROM offline_downloads WHERE id = :downloadId")
    suspend fun deleteDownload(downloadId: String)

    // Notifications
    @Query("SELECT * FROM release_notifications WHERE serverId = :serverId ORDER BY createdAt DESC")
    fun observeNotifications(serverId: Long): Flow<List<ReleaseNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<ReleaseNotificationEntity>)

    @Query("UPDATE release_notifications SET isRead = 1 WHERE serverId = :serverId")
    suspend fun markAllNotificationsRead(serverId: Long)

    // Per-User Category Order & Visibility Config
    @Query("SELECT * FROM profile_category_configs WHERE profileId = :profileId ORDER BY sortOrder ASC")
    fun observeCategoryConfigs(profileId: Long): Flow<List<ProfileCategoryConfigEntity>>

    @Query("SELECT * FROM profile_category_configs WHERE profileId = :profileId ORDER BY sortOrder ASC")
    suspend fun getCategoryConfigsOnce(profileId: Long): List<ProfileCategoryConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryConfigs(configs: List<ProfileCategoryConfigEntity>)

    @Query("DELETE FROM profile_category_configs WHERE profileId = :profileId AND mediaType = :mediaType")
    suspend fun clearCategoryConfigs(profileId: Long, mediaType: String)

    // Snapshot helpers for QR Pairing Sync
    @Query("SELECT mediaId FROM favorites WHERE profileId = :profileId ORDER BY addedAt DESC")
    suspend fun getFavoriteIdsOnce(profileId: Long): List<String>

    @Query("SELECT * FROM watchlists WHERE profileId = :profileId ORDER BY createdAt DESC")
    suspend fun getWatchlistsOnce(profileId: Long): List<WatchlistEntity>

    @Query("SELECT mediaId FROM watchlist_items WHERE watchlistId = :watchlistId")
    suspend fun getWatchlistMediaIdsOnce(watchlistId: Long): List<String>
}
