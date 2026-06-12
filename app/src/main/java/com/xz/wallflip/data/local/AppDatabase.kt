package com.xz.wallflip.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RuleEntity::class],
    version = 16,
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

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // === 浅色·锁屏 ===
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperLivePhotoVideoFileName TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperLivePhotoEnabled INTEGER NOT NULL DEFAULT 0")
                // === 浅色·桌面 ===
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperLivePhotoVideoFileName TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperLivePhotoEnabled INTEGER NOT NULL DEFAULT 0")
                // === 深色·锁屏 ===
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperLivePhotoVideoFileName TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperLivePhotoEnabled INTEGER NOT NULL DEFAULT 0")
                // === 深色·桌面 ===
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperLivePhotoVideoFileName TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperLivePhotoEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperVideoFirstFrameUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperVideoDurationMs INTEGER")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperVideoFirstFrameUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperVideoDurationMs INTEGER")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperVideoFirstFrameUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperVideoDurationMs INTEGER")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperVideoFirstFrameUri TEXT")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperVideoDurationMs INTEGER")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules DROP COLUMN dayLockWallpaperVideoFirstFrameUri")
                db.execSQL("ALTER TABLE rules DROP COLUMN dayLockWallpaperVideoDurationMs")
                db.execSQL("ALTER TABLE rules DROP COLUMN dayDesktopWallpaperVideoFirstFrameUri")
                db.execSQL("ALTER TABLE rules DROP COLUMN dayDesktopWallpaperVideoDurationMs")
                db.execSQL("ALTER TABLE rules DROP COLUMN nightLockWallpaperVideoFirstFrameUri")
                db.execSQL("ALTER TABLE rules DROP COLUMN nightLockWallpaperVideoDurationMs")
                db.execSQL("ALTER TABLE rules DROP COLUMN nightDesktopWallpaperVideoFirstFrameUri")
                db.execSQL("ALTER TABLE rules DROP COLUMN nightDesktopWallpaperVideoDurationMs")
                // 将 video 类型重置为纯黑色，避免旧数据导致解析失败
                db.execSQL("UPDATE rules SET dayLockWallpaperType = 'color', dayLockWallpaperColor = -16777216 WHERE dayLockWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET dayDesktopWallpaperType = NULL WHERE dayDesktopWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET nightLockWallpaperType = NULL WHERE nightLockWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET nightDesktopWallpaperType = NULL WHERE nightDesktopWallpaperType = 'video'")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 修复已跑过 12→13 迁移但 type 列仍为 "video" 的旧设备
                db.execSQL("UPDATE rules SET dayLockWallpaperType = 'color', dayLockWallpaperColor = -16777216 WHERE dayLockWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET dayDesktopWallpaperType = NULL WHERE dayDesktopWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET nightLockWallpaperType = NULL WHERE nightLockWallpaperType = 'video'")
                db.execSQL("UPDATE rules SET nightDesktopWallpaperType = NULL WHERE nightDesktopWallpaperType = 'video'")
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperImageWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperImageHeight INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperImageWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperImageHeight INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperImageWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperImageHeight INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperImageWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperImageHeight INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperIsVideoWallpaper INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayLockWallpaperSlowMotionMode TEXT NOT NULL DEFAULT 'BLEND'")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperIsVideoWallpaper INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN dayDesktopWallpaperSlowMotionMode TEXT NOT NULL DEFAULT 'BLEND'")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperIsVideoWallpaper INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightLockWallpaperSlowMotionMode TEXT NOT NULL DEFAULT 'BLEND'")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperIsVideoWallpaper INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rules ADD COLUMN nightDesktopWallpaperSlowMotionMode TEXT NOT NULL DEFAULT 'BLEND'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallflip_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
