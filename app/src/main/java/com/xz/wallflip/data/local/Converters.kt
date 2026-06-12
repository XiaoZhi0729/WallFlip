package com.xz.wallflip.data.local

import android.net.Uri
import com.xz.wallflip.data.model.SlowMotionMode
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
            renderedLandscapeCachePath = entity.dayLockWallpaperRenderedLandscapeCachePath,
            livePhotoVideoFileName = entity.dayLockWallpaperLivePhotoVideoFileName,
            livePhotoEnabled = entity.dayLockWallpaperLivePhotoEnabled,
            imageWidth = entity.dayLockWallpaperImageWidth,
            imageHeight = entity.dayLockWallpaperImageHeight,
            isVideoWallpaper = entity.dayLockWallpaperIsVideoWallpaper,
            slowMotionMode = entity.dayLockWallpaperSlowMotionMode
        ) ?: WallpaperSource.SolidColor(android.graphics.Color.BLACK)

        val dayDesktop = parseWallpaper(
            type = entity.dayDesktopWallpaperType,
            uri = entity.dayDesktopWallpaperUri,
            color = entity.dayDesktopWallpaperColor,
            portraitTransform = entity.dayDesktopWallpaperPortraitTransform,
            landscapeTransform = entity.dayDesktopWallpaperLandscapeTransform,
            renderedCachePath = entity.dayDesktopWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.dayDesktopWallpaperRenderedLandscapeCachePath,
            livePhotoVideoFileName = entity.dayDesktopWallpaperLivePhotoVideoFileName,
            livePhotoEnabled = entity.dayDesktopWallpaperLivePhotoEnabled,
            imageWidth = entity.dayDesktopWallpaperImageWidth,
            imageHeight = entity.dayDesktopWallpaperImageHeight,
            isVideoWallpaper = entity.dayDesktopWallpaperIsVideoWallpaper,
            slowMotionMode = entity.dayDesktopWallpaperSlowMotionMode
        )

        val nightLock = parseWallpaper(
            type = entity.nightLockWallpaperType,
            uri = entity.nightLockWallpaperUri,
            color = entity.nightLockWallpaperColor,
            portraitTransform = entity.nightLockWallpaperPortraitTransform,
            landscapeTransform = entity.nightLockWallpaperLandscapeTransform,
            renderedCachePath = entity.nightLockWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.nightLockWallpaperRenderedLandscapeCachePath,
            livePhotoVideoFileName = entity.nightLockWallpaperLivePhotoVideoFileName,
            livePhotoEnabled = entity.nightLockWallpaperLivePhotoEnabled,
            imageWidth = entity.nightLockWallpaperImageWidth,
            imageHeight = entity.nightLockWallpaperImageHeight,
            isVideoWallpaper = entity.nightLockWallpaperIsVideoWallpaper,
            slowMotionMode = entity.nightLockWallpaperSlowMotionMode
        )

        val nightDesktop = parseWallpaper(
            type = entity.nightDesktopWallpaperType,
            uri = entity.nightDesktopWallpaperUri,
            color = entity.nightDesktopWallpaperColor,
            portraitTransform = entity.nightDesktopWallpaperPortraitTransform,
            landscapeTransform = entity.nightDesktopWallpaperLandscapeTransform,
            renderedCachePath = entity.nightDesktopWallpaperRenderedCachePath,
            renderedLandscapeCachePath = entity.nightDesktopWallpaperRenderedLandscapeCachePath,
            livePhotoVideoFileName = entity.nightDesktopWallpaperLivePhotoVideoFileName,
            livePhotoEnabled = entity.nightDesktopWallpaperLivePhotoEnabled,
            imageWidth = entity.nightDesktopWallpaperImageWidth,
            imageHeight = entity.nightDesktopWallpaperImageHeight,
            isVideoWallpaper = entity.nightDesktopWallpaperIsVideoWallpaper,
            slowMotionMode = entity.nightDesktopWallpaperSlowMotionMode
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

        val (dayLockType, dayLockUri, dayLockColor, dayLockImage) = extractWallpaperFields(model.dayLockWallpaper)
        val (dayDesktopType, dayDesktopUri, dayDesktopColor, dayDesktopImage) = model.dayDesktopWallpaper?.let { extractWallpaperFields(it) }
            ?: Tuple4(null, null, null, null)
        val (nightLockType, nightLockUri, nightLockColor, nightLockImage) = model.nightLockWallpaper?.let { extractWallpaperFields(it) }
            ?: Tuple4(null, null, null, null)
        val (nightDesktopType, nightDesktopUri, nightDesktopColor, nightDesktopImage) = model.nightDesktopWallpaper?.let { extractWallpaperFields(it) }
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
            dayLockWallpaperPortraitTransform = dayLockImage?.portraitTransform?.toStorageString(),
            dayLockWallpaperLandscapeTransform = dayLockImage?.landscapeTransform?.toStorageString(),
            dayLockWallpaperRenderedCachePath = dayLockImage?.renderedCachePath,
            dayLockWallpaperRenderedLandscapeCachePath = dayLockImage?.renderedLandscapeCachePath,
            dayLockWallpaperImageWidth = dayLockImage?.imageWidth ?: 0,
            dayLockWallpaperImageHeight = dayLockImage?.imageHeight ?: 0,
            dayLockWallpaperLivePhotoVideoFileName = dayLockImage?.livePhotoVideoFileName,
            dayLockWallpaperLivePhotoEnabled = dayLockImage?.livePhotoEnabled ?: false,
            dayLockWallpaperIsVideoWallpaper = dayLockImage?.isVideoWallpaper ?: false,
            dayLockWallpaperSlowMotionMode = dayLockImage?.slowMotionMode?.name ?: "OPTICAL_FLOW",
            dayDesktopWallpaperType = dayDesktopType,
            dayDesktopWallpaperUri = dayDesktopUri,
            dayDesktopWallpaperColor = dayDesktopColor,
            dayDesktopWallpaperPortraitTransform = dayDesktopImage?.portraitTransform?.toStorageString(),
            dayDesktopWallpaperLandscapeTransform = dayDesktopImage?.landscapeTransform?.toStorageString(),
            dayDesktopWallpaperRenderedCachePath = dayDesktopImage?.renderedCachePath,
            dayDesktopWallpaperRenderedLandscapeCachePath = dayDesktopImage?.renderedLandscapeCachePath,
            dayDesktopWallpaperImageWidth = dayDesktopImage?.imageWidth ?: 0,
            dayDesktopWallpaperImageHeight = dayDesktopImage?.imageHeight ?: 0,
            dayDesktopWallpaperLivePhotoVideoFileName = dayDesktopImage?.livePhotoVideoFileName,
            dayDesktopWallpaperLivePhotoEnabled = dayDesktopImage?.livePhotoEnabled ?: false,
            dayDesktopWallpaperIsVideoWallpaper = dayDesktopImage?.isVideoWallpaper ?: false,
            dayDesktopWallpaperSlowMotionMode = dayDesktopImage?.slowMotionMode?.name ?: "OPTICAL_FLOW",
            nightLockWallpaperType = nightLockType,
            nightLockWallpaperUri = nightLockUri,
            nightLockWallpaperColor = nightLockColor,
            nightLockWallpaperPortraitTransform = nightLockImage?.portraitTransform?.toStorageString(),
            nightLockWallpaperLandscapeTransform = nightLockImage?.landscapeTransform?.toStorageString(),
            nightLockWallpaperRenderedCachePath = nightLockImage?.renderedCachePath,
            nightLockWallpaperRenderedLandscapeCachePath = nightLockImage?.renderedLandscapeCachePath,
            nightLockWallpaperImageWidth = nightLockImage?.imageWidth ?: 0,
            nightLockWallpaperImageHeight = nightLockImage?.imageHeight ?: 0,
            nightLockWallpaperLivePhotoVideoFileName = nightLockImage?.livePhotoVideoFileName,
            nightLockWallpaperLivePhotoEnabled = nightLockImage?.livePhotoEnabled ?: false,
            nightLockWallpaperIsVideoWallpaper = nightLockImage?.isVideoWallpaper ?: false,
            nightLockWallpaperSlowMotionMode = nightLockImage?.slowMotionMode?.name ?: "OPTICAL_FLOW",
            nightDesktopWallpaperType = nightDesktopType,
            nightDesktopWallpaperUri = nightDesktopUri,
            nightDesktopWallpaperColor = nightDesktopColor,
            nightDesktopWallpaperPortraitTransform = nightDesktopImage?.portraitTransform?.toStorageString(),
            nightDesktopWallpaperLandscapeTransform = nightDesktopImage?.landscapeTransform?.toStorageString(),
            nightDesktopWallpaperRenderedCachePath = nightDesktopImage?.renderedCachePath,
            nightDesktopWallpaperRenderedLandscapeCachePath = nightDesktopImage?.renderedLandscapeCachePath,
            nightDesktopWallpaperImageWidth = nightDesktopImage?.imageWidth ?: 0,
            nightDesktopWallpaperImageHeight = nightDesktopImage?.imageHeight ?: 0,
            nightDesktopWallpaperLivePhotoVideoFileName = nightDesktopImage?.livePhotoVideoFileName,
            nightDesktopWallpaperLivePhotoEnabled = nightDesktopImage?.livePhotoEnabled ?: false,
            nightDesktopWallpaperIsVideoWallpaper = nightDesktopImage?.isVideoWallpaper ?: false,
            nightDesktopWallpaperSlowMotionMode = nightDesktopImage?.slowMotionMode?.name ?: "OPTICAL_FLOW",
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
        renderedLandscapeCachePath: String?,
        livePhotoVideoFileName: String? = null,
        livePhotoEnabled: Boolean = false,
        imageWidth: Int = 0,
        imageHeight: Int = 0,
        isVideoWallpaper: Boolean = false,
        slowMotionMode: String = "OPTICAL_FLOW",
    ): WallpaperSource? {
        return when (type) {
            "local" -> WallpaperSource.LocalImage(
                uri = Uri.parse(uri ?: ""),
                portraitTransform = transformFromString(portraitTransform),
                landscapeTransform = transformFromString(landscapeTransform),
                renderedCachePath = renderedCachePath,
                renderedLandscapeCachePath = renderedLandscapeCachePath,
                livePhotoVideoFileName = livePhotoVideoFileName,
                livePhotoEnabled = livePhotoEnabled,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                isVideoWallpaper = isVideoWallpaper,
                slowMotionMode = SlowMotionMode.entries.firstOrNull { it.name == slowMotionMode } ?: SlowMotionMode.OPTICAL_FLOW,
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

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
