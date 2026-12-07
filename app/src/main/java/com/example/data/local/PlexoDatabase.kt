package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ServerConnectionEntity::class,
        UserProfileEntity::class,
        MediaItemEntity::class,
        EpisodeEntity::class,
        FavoriteEntity::class,
        WatchlistEntity::class,
        WatchlistItemEntity::class,
        WatchHistoryEntity::class,
        OfflineDownloadEntity::class,
        ReleaseNotificationEntity::class,
        ProfileCategoryConfigEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class PlexoDatabase : RoomDatabase() {
    abstract fun plexoDao(): PlexoDao

    companion object {
        @Volatile
        private var INSTANCE: PlexoDatabase? = null

        fun getInstance(context: Context): PlexoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlexoDatabase::class.java,
                    "plexo_database.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
