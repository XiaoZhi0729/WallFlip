package com.xz.wallflip.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RuleEntity::class],
    version = 10,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN lockScreenChangeEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val defaultTransform = "1.0,0.0,0.0,0.0"
                db.execSQL("ALTER TABLE rules ADD COLUMN dayWallpaperPortraitTransform TEXT DEFAULT '$defaultTransform'")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayWallpaperLandscapeTransform TEXT DEFAULT '$defaultTransform'")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightWallpaperPortraitTransform TEXT DEFAULT '$defaultTransform'")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightWallpaperLandscapeTransform TEXT DEFAULT '$defaultTransform'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 更新现有 transform 字段为 5 字段格式（添加 blurRadius=0）
                db.execSQL("UPDATE rules SET dayWallpaperPortraitTransform = dayWallpaperPortraitTransform || ',0.0' WHERE dayWallpaperPortraitTransform IS NOT NULL")
                db.execSQL("UPDATE rules SET dayWallpaperLandscapeTransform = dayWallpaperLandscapeTransform || ',0.0' WHERE dayWallpaperLandscapeTransform IS NOT NULL")
                db.execSQL("UPDATE rules SET nightWallpaperPortraitTransform = nightWallpaperPortraitTransform || ',0.0' WHERE nightWallpaperPortraitTransform IS NOT NULL")
                db.execSQL("UPDATE rules SET nightWallpaperLandscapeTransform = nightWallpaperLandscapeTransform || ',0.0' WHERE nightWallpaperLandscapeTransform IS NOT NULL")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE rules SET triggerType = 'system_theme', sunriseOffsetMinutes = 0, sunsetOffsetMinutes = 0 WHERE triggerType = 'day_night'")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN dayWallpaperRenderedCachePath TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayWallpaperRenderedLandscapeCachePath TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightWallpaperRenderedCachePath TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightWallpaperRenderedLandscapeCachePath TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN triggerEndTime TEXT")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE rules ADD COLUMN longitude REAL")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 重命名 day 系列 → dayLock 系列
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperType TO dayLockWallpaperType")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperUri TO dayLockWallpaperUri")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperColor TO dayLockWallpaperColor")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperPortraitTransform TO dayLockWallpaperPortraitTransform")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperLandscapeTransform TO dayLockWallpaperLandscapeTransform")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperRenderedCachePath TO dayLockWallpaperRenderedCachePath")
                db.execSQL("ALTER TABLE rules RENAME COLUMN dayWallpaperRenderedLandscapeCachePath TO dayLockWallpaperRenderedLandscapeCachePath")
                // 重命名 night 系列 → nightLock 系列
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperType TO nightLockWallpaperType")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperUri TO nightLockWallpaperUri")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperColor TO nightLockWallpaperColor")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperPortraitTransform TO nightLockWallpaperPortraitTransform")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperLandscapeTransform TO nightLockWallpaperLandscapeTransform")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperRenderedCachePath TO nightLockWallpaperRenderedCachePath")
                db.execSQL("ALTER TABLE rules RENAME COLUMN nightWallpaperRenderedLandscapeCachePath TO nightLockWallpaperRenderedLandscapeCachePath")
                // 新增 dayDesktop 系列
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperType TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperColor INTEGER")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperPortraitTransform TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperLandscapeTransform TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperRenderedCachePath TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperRenderedLandscapeCachePath TEXT")
                // 新增 nightDesktop 系列
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperType TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperColor INTEGER")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperPortraitTransform TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperLandscapeTransform TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperRenderedCachePath TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperRenderedLandscapeCachePath TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallflip_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
