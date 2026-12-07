package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 3,
    exportSchema = false,
)
abstract class PlexoDatabase : RoomDatabase() {
    abstract fun plexoDao(): PlexoDao

    companion object {
        @Volatile
        private var INSTANCE: PlexoDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE server_connections ADD COLUMN expDateMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE server_connections ADD COLUMN accountStatus TEXT NOT NULL DEFAULT 'Active'")
            }
        }

        fun getInstance(context: Context): PlexoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlexoDatabase::class.java,
                    "plexo_database.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
