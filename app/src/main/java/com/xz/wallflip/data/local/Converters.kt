package com.xz.wallflip.data.local

import android.net.Uri
import androidx.room.TypeConverter
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import java.time.LocalTime

object Converters {
    fun ruleEntityToModel(entity: RuleEntity): WallpaperRule {
        val trigger = when (entity.triggerType) {
            "day_night" -> TriggerCondition.DayNightMode(
                sunriseOffsetMinutes = entity.sunriseOffsetMinutes,
                sunsetOffsetMinutes = entity.sunsetOffsetMinutes
            )
            "fixed_time" -> TriggerCondition.FixedTime(
                time = LocalTime.parse(entity.triggerTime ?: "00:00")
            )
            else -> throw IllegalArgumentException("Unknown trigger type: ${entity.triggerType}")
        }

        val dayWallpaper = when (entity.dayWallpaperType) {
            "local" -> WallpaperSource.LocalImage(
                uri = Uri.parse(entity.dayWallpaperUri ?: "")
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
                    uri = Uri.parse(entity.nightWallpaperUri ?: "")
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
            createdAt = entity.createdAt
        )
    }

    fun ruleModelToEntity(model: WallpaperRule): RuleEntity {
        val (triggerType, triggerTime, sunriseOffset, sunsetOffset) = when (val trigger = model.trigger) {
            is TriggerCondition.DayNightMode -> {
                Tuple4("day_night", null, trigger.sunriseOffsetMinutes, trigger.sunsetOffsetMinutes)
            }
            is TriggerCondition.FixedTime -> {
                Tuple4("fixed_time", trigger.time.toString(), 0, 0)
            }
        }

        val (dayType, dayUri, dayColor) = when (val wp = model.dayWallpaper) {
            is WallpaperSource.LocalImage -> Triple("local", wp.uri.toString(), null)
            is WallpaperSource.NetworkImage -> Triple("url", wp.url, null)
            is WallpaperSource.SolidColor -> Triple("color", null, wp.color)
        }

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
            nightWallpaperType = nightType,
            nightWallpaperUri = nightUri,
            nightWallpaperColor = nightColor,
            sortOrder = model.sortOrder,
            createdAt = model.createdAt
        )
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
