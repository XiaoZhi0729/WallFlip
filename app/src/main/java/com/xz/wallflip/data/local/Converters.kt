package com.xz.wallflip.data.local

import android.net.Uri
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
                startTime = LocalTime.parse(entity.triggerTime ?: "00:00"),
                endTime = LocalTime.parse(entity.triggerEndTime ?: "18:00")
            )
            "sunrise_sunset" -> TriggerCondition.SunriseSunset(
                sunriseOffsetMinutes = entity.sunriseOffsetMinutes,
                sunsetOffsetMinutes = entity.sunsetOffsetMinutes,
                latitude = entity.latitude,
                longitude = entity.longitude
            )
            else -> throw IllegalArgumentException("Unknown trigger type: ${entity.triggerType}")
        }

        val dayLock = parseWallpaper(
            type = entity.dayLockWallpaperType,
            uri = entity.dayLockWallpaperUri,
            color = entity.dayLockWallpaperColor,
            portraitTransform = entity.dayLockWallpaperPortraitTransform,
            landscapeTransform = entity.dayLockWallpaperLandscapeTransform,
            renderedCachePath = entity.dayLockWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.dayLockWallpaperRenderedLandscapeCachePath
        ) ?: throw IllegalArgumentException("Day lock wallpaper type is invalid: ${entity.dayLockWallpaperType}")

        val dayDesktop = parseWallpaper(
            type = entity.dayDesktopWallpaperType,
            uri = entity.dayDesktopWallpaperUri,
            color = entity.dayDesktopWallpaperColor,
            portraitTransform = entity.dayDesktopWallpaperPortraitTransform,
            landscapeTransform = entity.dayDesktopWallpaperLandscapeTransform,
            renderedCachePath = entity.dayDesktopWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.dayDesktopWallpaperRenderedLandscapeCachePath
        )

        val nightLock = parseWallpaper(
            type = entity.nightLockWallpaperType,
            uri = entity.nightLockWallpaperUri,
            color = entity.nightLockWallpaperColor,
            portraitTransform = entity.nightLockWallpaperPortraitTransform,
            landscapeTransform = entity.nightLockWallpaperLandscapeTransform,
            renderedCachePath = entity.nightLockWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.nightLockWallpaperRenderedLandscapeCachePath
        )

        val nightDesktop = parseWallpaper(
            type = entity.nightDesktopWallpaperType,
            uri = entity.nightDesktopWallpaperUri,
            color = entity.nightDesktopWallpaperColor,
            portraitTransform = entity.nightDesktopWallpaperPortraitTransform,
            landscapeTransform = entity.nightDesktopWallpaperLandscapeTransform,
            renderedCachePath = entity.nightDesktopWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.nightDesktopWallpaperRenderedLandscapeCachePath
        )

        return WallpaperRule(
            id = entity.id,
            name = entity.name,
            enabled = entity.enabled,
            trigger = trigger,
            dayLockWallpaper = dayLock,
            dayDesktopWallpaper = dayDesktop,
            nightLockWallpaper = nightLock,
            nightDesktopWallpaper = nightDesktop,
            sortOrder = entity.sortOrder,
            createdAt = entity.createdAt,
            lockScreenChangeEnabled = entity.lockScreenChangeEnabled
        )
    }

    fun ruleModelToEntity(model: WallpaperRule): RuleEntity {
        val (triggerType, triggerTime, triggerEndTime, sunriseOffset, sunsetOffset) = when (val trigger = model.trigger) {
            TriggerCondition.SystemThemeMode -> Tuple5("system_theme", null, null, 0, 0)
            is TriggerCondition.FixedTime -> Tuple5("fixed_time", trigger.startTime.toString(), trigger.endTime.toString(), 0, 0)
            is TriggerCondition.SunriseSunset -> Tuple5("sunrise_sunset", null, null, trigger.sunriseOffsetMinutes, trigger.sunsetOffsetMinutes)
        }

        val (latitude, longitude) = when (val trigger = model.trigger) {
            is TriggerCondition.SunriseSunset -> Pair(trigger.latitude, trigger.longitude)
            else -> Pair(null, null)
        }

        val (dayLockType, dayLockUri, dayLockColor, dayLockTransform) = extractWallpaperFields(model.dayLockWallpaper)
        val (dayDesktopType, dayDesktopUri, dayDesktopColor, dayDesktopTransform) = model.dayDesktopWallpaper?.let { extractWallpaperFields(it) }
            ?: Tuple4(null, null, null, null)
        val (nightLockType, nightLockUri, nightLockColor, nightLockTransform) = model.nightLockWallpaper?.let { extractWallpaperFields(it) }
            ?: Tuple4(null, null, null, null)
        val (nightDesktopType, nightDesktopUri, nightDesktopColor, nightDesktopTransform) = model.nightDesktopWallpaper?.let { extractWallpaperFields(it) }
            ?: Tuple4(null, null, null, null)

        return RuleEntity(
            id = model.id,
            name = model.name,
            enabled = model.enabled,
            triggerType = triggerType,
            triggerTime = triggerTime,
            triggerEndTime = triggerEndTime,
            sunriseOffsetMinutes = sunriseOffset,
            sunsetOffsetMinutes = sunsetOffset,
            dayLockWallpaperType = dayLockType!!,
            dayLockWallpaperUri = dayLockUri!!,
            dayLockWallpaperColor = dayLockColor,
            dayLockWallpaperPortraitTransform = dayLockTransform?.portraitTransform?.toStorageString(),
            dayLockWallpaperLandscapeTransform = dayLockTransform?.landscapeTransform?.toStorageString(),
            dayLockWallpaperRenderedCachePath = dayLockTransform?.renderedCachePath,
            dayLockWallpaperRenderedLandscapeCachePath = dayLockTransform?.renderedLandscapeCachePath,
            dayDesktopWallpaperType = dayDesktopType,
            dayDesktopWallpaperUri = dayDesktopUri,
            dayDesktopWallpaperColor = dayDesktopColor,
            dayDesktopWallpaperPortraitTransform = dayDesktopTransform?.portraitTransform?.toStorageString(),
            dayDesktopWallpaperLandscapeTransform = dayDesktopTransform?.landscapeTransform?.toStorageString(),
            dayDesktopWallpaperRenderedCachePath = dayDesktopTransform?.renderedCachePath,
            dayDesktopWallpaperRenderedLandscapeCachePath = dayDesktopTransform?.renderedLandscapeCachePath,
            nightLockWallpaperType = nightLockType,
            nightLockWallpaperUri = nightLockUri,
            nightLockWallpaperColor = nightLockColor,
            nightLockWallpaperPortraitTransform = nightLockTransform?.portraitTransform?.toStorageString(),
            nightLockWallpaperLandscapeTransform = nightLockTransform?.landscapeTransform?.toStorageString(),
            nightLockWallpaperRenderedCachePath = nightLockTransform?.renderedCachePath,
            nightLockWallpaperRenderedLandscapeCachePath = nightLockTransform?.renderedLandscapeCachePath,
            nightDesktopWallpaperType = nightDesktopType,
            nightDesktopWallpaperUri = nightDesktopUri,
            nightDesktopWallpaperColor = nightDesktopColor,
            nightDesktopWallpaperPortraitTransform = nightDesktopTransform?.portraitTransform?.toStorageString(),
            nightDesktopWallpaperLandscapeTransform = nightDesktopTransform?.landscapeTransform?.toStorageString(),
            nightDesktopWallpaperRenderedCachePath = nightDesktopTransform?.renderedCachePath,
            nightDesktopWallpaperRenderedLandscapeCachePath = nightDesktopTransform?.renderedLandscapeCachePath,
            latitude = latitude,
            longitude = longitude,
            sortOrder = model.sortOrder,
            lockScreenChangeEnabled = model.lockScreenChangeEnabled,
            createdAt = model.createdAt
        )
    }

    private fun parseWallpaper(
        type: String?,
        uri: String?,
        color: Int?,
        portraitTransform: String?,
        landscapeTransform: String?,
        renderedCachePath: String?,
        renderedLandscapeCachePath: String?
    ): WallpaperSource? {
        return when (type) {
            "local" -> WallpaperSource.LocalImage(
                uri = Uri.parse(uri ?: ""),
                portraitTransform = transformFromString(portraitTransform),
                landscapeTransform = transformFromString(landscapeTransform),
                renderedCachePath = renderedCachePath,
                renderedLandscapeCachePath = renderedLandscapeCachePath
            )
            "url" -> WallpaperSource.NetworkImage(url = uri ?: "")
            "color" -> WallpaperSource.SolidColor(color = color ?: 0)
            else -> null
        }
    }

    private fun extractWallpaperFields(source: WallpaperSource): Tuple4<String?, String?, Int?, WallpaperSource.LocalImage?> {
        return when (source) {
            is WallpaperSource.LocalImage -> Tuple4("local", source.uri.toString(), null, source)
            is WallpaperSource.NetworkImage -> Tuple4("url", source.url, null, null)
            is WallpaperSource.SolidColor -> Tuple4("color", null, source.color, null)
        }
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

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
