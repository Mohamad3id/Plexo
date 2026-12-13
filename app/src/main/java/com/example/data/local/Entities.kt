package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ServerExpiryState {
    ACTIVE,
    EXPIRING_SOON,
    EXPIRED,
}

@Entity(tableName = "server_connections")
data class ServerConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val authMethod: String,
    val serverUrl: String,
    val username: String,
    val password: String,
    val activationCode: String,
    val m3uUrl: String,
    val isDemo: Boolean = false,
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val expDateMs: Long = 0L,
    val accountStatus: String = "Active",
) {
    fun expiryState(nowMs: Long = System.currentTimeMillis()): ServerExpiryState {
        if (isDemo) return ServerExpiryState.ACTIVE
        val statusTrim = accountStatus.trim()
        if (statusTrim.isNotEmpty() && !statusTrim.equals("Active", ignoreCase = true)) {
            return ServerExpiryState.EXPIRED
        }
        if (expDateMs > 0L) {
            if (expDateMs <= nowMs) return ServerExpiryState.EXPIRED
            val sevenDaysMs = 7L * 24L * 3600L * 1000L
            if ((expDateMs - nowMs) <= sevenDaysMs) return ServerExpiryState.EXPIRING_SOON
        }
        return ServerExpiryState.ACTIVE
    }
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverId: Long,
    val name: String,
    val avatarColorHex: Long,
    val avatarEmoji: String,
    val isKidsMode: Boolean = false,
    val preferredLanguage: String = "SYSTEM",
    val defaultQuality: String = "AUTO",
    val defaultSubtitleLang: String = "ar",
    val defaultAudioLang: String = "ar",
    val picturePreset: String = "ULTRA_SHARP_LIVE",
    val defaultPlaybackSpeed: Float = 1.0f,
    val createdAt: Long = System.currentTimeMillis(),
    val profileMode: String = "ORIGINAL",
    val customLiveCategoriesCsv: String = "",
    val customMovieCategoriesCsv: String = "",
    val customSeriesCategoriesCsv: String = "",
    val customChannelIdsCsv: String = "",
)

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["serverId", "type", "serverOrder"]),
        Index(value = ["serverId", "serverOrder", "id"]),
        Index(value = ["serverId", "groupKey"]),
    ],
)
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val serverId: Long,
    val title: String,
    val originalTitle: String,
    val groupKey: String,
    val categoryName: String,
    val type: String,
    val streamUrl: String,
    val posterUrl: String,
    val backdropUrl: String,
    val overview: String,
    val overviewAr: String,
    val genresCsv: String,
    val year: Int,
    val rating: Double,
    val durationMinutes: Int,
    val qualityLabel: String,
    val audioLanguagesCsv: String,
    val subtitleLanguagesCsv: String,
    val castCsv: String,
    val director: String,
    val addedTimestamp: Long,
    val seriesId: String,
    val containerExtension: String,
    val serverOrder: Int = 0,
    val trailerUrl: String = "",
)

@Entity(
    tableName = "episodes",
    indices = [
        Index(value = ["serverId", "seriesId", "seasonNumber", "episodeNumber"]),
    ],
)
data class EpisodeEntity(
    @PrimaryKey val id: String,
    val serverId: Long,
    val seriesId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String,
    val durationMinutes: Int,
    val streamUrl: String,
    val stillUrl: String,
    val qualityLabel: String,
)

@Entity(tableName = "favorites", primaryKeys = ["profileId", "mediaId"])
data class FavoriteEntity(
    val profileId: Long,
    val mediaId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watchlists")
data class WatchlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watchlist_items", primaryKeys = ["watchlistId", "mediaId"])
data class WatchlistItemEntity(
    val watchlistId: Long,
    val mediaId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_history", primaryKeys = ["profileId", "mediaId"])
data class WatchHistoryEntity(
    val profileId: Long,
    val mediaId: String,
    val title: String,
    val posterUrl: String,
    val streamUrl: String,
    val mediaType: String,
    val positionMs: Long,
    val durationMs: Long,
    val lastWatchedAt: Long = System.currentTimeMillis(),
    val subtitle: String = "",
)

@Entity(tableName = "offline_downloads")
data class OfflineDownloadEntity(
    @PrimaryKey val id: String,
    val profileId: Long,
    val mediaId: String,
    val title: String,
    val posterUrl: String,
    val sourceUrl: String,
    val localFilePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String,
    val qualityLabel: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "release_notifications")
data class ReleaseNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverId: Long,
    val title: String,
    val body: String,
    val mediaId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
)

@Entity(
    tableName = "profile_category_configs",
    primaryKeys = ["profileId", "mediaType", "categoryName"],
)
data class ProfileCategoryConfigEntity(
    val profileId: Long,
    val mediaType: String,
    val categoryName: String,
    val sortOrder: Int,
    val isHidden: Boolean = false,
)
