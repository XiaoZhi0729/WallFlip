package com.xz.wallflip.data.local

import android.net.Uri
import androidx.room.TypeConverter
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import java.time.LocalTime

object Converters {
    private const val DEFAULT_TRANSFORM = "1.0,0.0,0.0,0.0,0.0,0.0"

    fun ruleEntityToModel(entity: RuleEntity): WallpaperRule {
        val trigger = when (entity.triggerType) {
            "day_night" -> TriggerCondition.SystemThemeMode
            "system_theme" -> TriggerCondition.SystemThemeMode
            "fixed_time" -> TriggerCondition.FixedTime(
                time = LocalTime.parse(entity.triggerTime ?: "00:00")
            )
            else -> throw IllegalArgumentException("Unknown trigger type: ${entity.triggerType}")
        }

        val dayWallpaper = when (entity.dayWallpaperType) {
            "local" -> WallpaperSource.LocalImage(
                uri = Uri.parse(entity.dayWallpaperUri ?: ""),
                portraitTransform = transformFromString(entity.dayWallpaperPortraitTransform),
                landscapeTransform = transformFromString(entity.dayWallpaperLandscapeTransform),
                renderedCachePath = entity.dayWallpaperRenderedCachePath,
                renderedLandscapeCachePath = entity.dayWallpaperRenderedLandscapeCachePath
            )
            "url" -> WallpaperSource.NetworkImage(
                url = entity.dayWallpaperUri ?: ""
            )
            "color" -> WallpaperSource.SolidColor(
                color = entity.dayWallpaperColor ?: 0
            )
            else -> throw IllegalArgumentException("Unknown wallpaper type: ${entity.dayWallpaperType}")
        }

        val nightWallpaper = entity.nightWallpaperType?.let { type ->
            when (type) {
                "local" -> WallpaperSource.LocalImage(
                    uri = Uri.parse(entity.nightWallpaperUri ?: ""),
                    portraitTransform = transformFromString(entity.nightWallpaperPortraitTransform),
                    landscapeTransform = transformFromString(entity.nightWallpaperLandscapeTransform),
                    renderedCachePath = entity.nightWallpaperRenderedCachePath,
                    renderedLandscapeCachePath = entity.nightWallpaperRenderedLandscapeCachePath
                )
                "url" -> WallpaperSource.NetworkImage(
                    url = entity.nightWallpaperUri ?: ""
                )
                "color" -> WallpaperSource.SolidColor(
                    color = entity.nightWallpaperColor ?: 0
                )
                else -> throw IllegalArgumentException("Unknown wallpaper type: $type")
            }
        }

        return WallpaperRule(
            id = entity.id,
            name = entity.name,
            enabled = entity.enabled,
            trigger = trigger,
            dayWallpaper = dayWallpaper,
            nightWallpaper = nightWallpaper,
            sortOrder = entity.sortOrder,
            createdAt = entity.createdAt,
            lockScreenChangeEnabled = entity.lockScreenChangeEnabled
        )
    }

    fun ruleModelToEntity(model: WallpaperRule): RuleEntity {
        val (triggerType, triggerTime, sunriseOffset, sunsetOffset) = when (val trigger = model.trigger) {
            TriggerCondition.SystemThemeMode -> {
                Tuple4("system_theme", null, 0, 0)
            }
            is TriggerCondition.FixedTime -> {
                Tuple4("fixed_time", trigger.time.toString(), 0, 0)
            }
        }

        val dayTransform = model.dayWallpaper as? WallpaperSource.LocalImage
        val (dayType, dayUri, dayColor) = when (val wp = model.dayWallpaper) {
            is WallpaperSource.LocalImage -> Triple("local", wp.uri.toString(), null)
            is WallpaperSource.NetworkImage -> Triple("url", wp.url, null)
            is WallpaperSource.SolidColor -> Triple("color", null, wp.color)
        }

        val nightTransform = model.nightWallpaper as? WallpaperSource.LocalImage
        val (nightType, nightUri, nightColor) = model.nightWallpaper?.let { wp ->
            when (wp) {
                is WallpaperSource.LocalImage -> Triple("local", wp.uri.toString(), null)
                is WallpaperSource.NetworkImage -> Triple("url", wp.url, null)
                is WallpaperSource.SolidColor -> Triple("color", null, wp.color)
            }
        } ?: Triple(null, null, null)

        return RuleEntity(
            id = model.id,
            name = model.name,
            enabled = model.enabled,
            triggerType = triggerType,
            triggerTime = triggerTime,
            sunriseOffsetMinutes = sunriseOffset,
            sunsetOffsetMinutes = sunsetOffset,
            dayWallpaperType = dayType,
            dayWallpaperUri = dayUri,
            dayWallpaperColor = dayColor,
            dayWallpaperPortraitTransform = dayTransform?.portraitTransform?.toStorageString(),
            dayWallpaperLandscapeTransform = dayTransform?.landscapeTransform?.toStorageString(),
            dayWallpaperRenderedCachePath = dayTransform?.renderedCachePath,
            dayWallpaperRenderedLandscapeCachePath = dayTransform?.renderedLandscapeCachePath,
            nightWallpaperType = nightType,
            nightWallpaperUri = nightUri,
            nightWallpaperColor = nightColor,
            nightWallpaperPortraitTransform = nightTransform?.portraitTransform?.toStorageString(),
            nightWallpaperLandscapeTransform = nightTransform?.landscapeTransform?.toStorageString(),
            nightWallpaperRenderedCachePath = nightTransform?.renderedCachePath,
            nightWallpaperRenderedLandscapeCachePath = nightTransform?.renderedLandscapeCachePath,
            sortOrder = model.sortOrder,
            lockScreenChangeEnabled = model.lockScreenChangeEnabled,
            createdAt = model.createdAt
        )
    }

    fun defaultTransformString(): String = DEFAULT_TRANSFORM

    private fun transformFromString(raw: String?): WallpaperTransform {
        val parts = raw?.split(",") ?: return WallpaperTransform.Default
        return when (parts.size) {
            4 -> WallpaperTransform(
                scale = (parts[0].toFloatOrNull() ?: 1f).coerceAtLeast(1f),
                offsetX = parts[1].toFloatOrNull() ?: 0f,
                offsetY = parts[2].toFloatOrNull() ?: 0f,
                rotationDegrees = parts[3].toFloatOrNull() ?: 0f,
                blurRadius = 0f,
                brightness = 0f
            )
            5 -> WallpaperTransform(
                scale = (parts[0].toFloatOrNull() ?: 1f).coerceAtLeast(1f),
                offsetX = parts[1].toFloatOrNull() ?: 0f,
                offsetY = parts[2].toFloatOrNull() ?: 0f,
                rotationDegrees = parts[3].toFloatOrNull() ?: 0f,
                blurRadius = parts[4].toFloatOrNull() ?: 0f,
                brightness = 0f
            )
            6 -> WallpaperTransform(
                scale = (parts[0].toFloatOrNull() ?: 1f).coerceAtLeast(1f),
                offsetX = parts[1].toFloatOrNull() ?: 0f,
                offsetY = parts[2].toFloatOrNull() ?: 0f,
                rotationDegrees = parts[3].toFloatOrNull() ?: 0f,
                blurRadius = parts[4].toFloatOrNull() ?: 0f,
                brightness = parts[5].toFloatOrNull() ?: 0f
            )
            else -> WallpaperTransform.Default
        }
    }

    private fun WallpaperTransform.toStorageString(): String {
        return "$scale,$offsetX,$offsetY,$rotationDegrees,$blurRadius,$brightness"
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
