package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteTrackEntity::class,
        SavedTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        CustomSourceEntity::class,
        LocalTrackEntity::class,
        DownloadedTrackEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class KiraDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN sourceId TEXT NOT NULL DEFAULT 'builtin_audius'")
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN sourceName TEXT NOT NULL DEFAULT 'Audius'")
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'AUDIUS'")
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN streamUrlOverride TEXT")
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN lyricsUrlOverride TEXT")
                db.execSQL("ALTER TABLE favorite_tracks ADD COLUMN isLiveStream INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN sourceId TEXT NOT NULL DEFAULT 'builtin_audius'")
                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN sourceName TEXT NOT NULL DEFAULT 'Audius'")
                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'AUDIUS'")
                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN streamUrlOverride TEXT")
                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN lyricsUrlOverride TEXT")
                db.execSQL("ALTER TABLE saved_tracks ADD COLUMN isLiveStream INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_sources (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        url TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        artworkUrl TEXT NOT NULL,
                        lyricsUrl TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_tracks (
                        id TEXT NOT NULL PRIMARY KEY,
                        contentUri TEXT NOT NULL,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        genre TEXT,
                        durationSeconds INTEGER NOT NULL,
                        artworkPath TEXT,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS downloaded_tracks (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        artistHandle TEXT NOT NULL,
                        artworkUrl TEXT,
                        artworkSmallUrl TEXT,
                        genre TEXT,
                        durationSeconds INTEGER NOT NULL,
                        releaseDate TEXT,
                        sourceId TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        sourceType TEXT NOT NULL,
                        lyricsUrlOverride TEXT,
                        localFilePath TEXT NOT NULL,
                        fileSizeBytes INTEGER NOT NULL,
                        mimeType TEXT,
                        codecLabel TEXT,
                        downloadedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: KiraDatabase? = null

        fun getInstance(context: Context): KiraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KiraDatabase::class.java,
                    "kira_music.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
