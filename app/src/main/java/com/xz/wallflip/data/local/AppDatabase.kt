package com.xz.wallflip.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RuleEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ruleDao(): RuleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE rules_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        enabled INTEGER NOT NULL,
                        triggerType TEXT NOT NULL,
                        triggerTime TEXT,
                        sunriseOffsetMinutes INTEGER NOT NULL,
                        sunsetOffsetMinutes INTEGER NOT NULL,
                        dayWallpaperType TEXT NOT NULL,
                        dayWallpaperUri TEXT,
                        dayWallpaperColor INTEGER,
                        nightWallpaperType TEXT,
                        nightWallpaperUri TEXT,
                        nightWallpaperColor INTEGER,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """)

                db.execSQL("""
                    INSERT INTO rules_new (
                        id, name, enabled, triggerType, triggerTime,
                        sunriseOffsetMinutes, sunsetOffsetMinutes,
                        dayWallpaperType, dayWallpaperUri, dayWallpaperColor,
                        nightWallpaperType, nightWallpaperUri, nightWallpaperColor,
                        sortOrder, createdAt
                    )
                    SELECT
                        id, name, enabled, triggerType, triggerTime,
                        triggerOffsetMinutes, 0,
                        wallpaperType, wallpaperUri, wallpaperColor,
                        NULL, NULL, NULL,
                        sortOrder, createdAt
                    FROM rules
                """)

                db.execSQL("DROP TABLE rules")
                db.execSQL("ALTER TABLE rules_new RENAME TO rules")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallflip_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
