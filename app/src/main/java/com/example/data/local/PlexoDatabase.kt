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
    version = 7,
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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN trailerUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_items_serverId_type_serverOrder ON media_items (serverId, type, serverOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_items_serverId_serverOrder_id ON media_items (serverId, serverOrder, id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_items_serverId_groupKey ON media_items (serverId, groupKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_episodes_serverId_seriesId_seasonNumber_episodeNumber ON episodes (serverId, seriesId, seasonNumber, episodeNumber)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN profileMode TEXT NOT NULL DEFAULT 'ORIGINAL'")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN customLiveCategoriesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN customMovieCategoriesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN customSeriesCategoriesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE user_profiles SET profileMode = 'KIDS' WHERE isKidsMode = 1")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN customChannelIdsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): PlexoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlexoDatabase::class.java,
                    "plexo_database.db"
                )
                    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            runCatching {
                                db.execSQL("PRAGMA synchronous = NORMAL")
                                db.execSQL("PRAGMA temp_store = MEMORY")
                                db.execSQL("PRAGMA cache_size = -24576")
                                db.execSQL("PRAGMA wal_autocheckpoint = 4000")
                            }
                        }
                    })
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun checkpointPassiveIfOpen() {
            val db = INSTANCE ?: return
            if (!db.isOpen) return
            runCatching {
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(PASSIVE)").use { cursor ->
                    if (cursor.moveToFirst()) Unit
                }
            }
        }
    }
}
