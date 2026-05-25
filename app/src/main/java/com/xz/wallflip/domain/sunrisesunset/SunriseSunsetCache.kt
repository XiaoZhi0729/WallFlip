package com.xz.wallflip.domain.sunrisesunset

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate
import java.time.LocalTime

/**
 * 日出日落结果缓存（SharedPreferences）。
 *
 * Key 格式: `sr_{date}_{lat2}_{lng2}_{tzid}`
 * lat/lng 四舍五入到 2 位小数（约 1km 精度），避免浮点误差导致缓存未命中。
 */
class SunriseSunsetCache(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("sunrise_sunset_cache", Context.MODE_PRIVATE)

    fun get(date: LocalDate, latitude: Double, longitude: Double, tzId: String): SunriseSunsetResult? {
        val key = cacheKey(date, latitude, longitude, tzId)
        val sunriseStr = prefs.getString("${key}_sunrise", null) ?: return null
        val sunsetStr = prefs.getString("${key}_sunset", null) ?: return null

        val sunrise = try { LocalTime.parse(sunriseStr) } catch (_: Exception) { null }
        val sunset = try { LocalTime.parse(sunsetStr) } catch (_: Exception) { null }

        if (sunrise == null && sunset == null) return null
        return SunriseSunsetResult(sunrise = sunrise, sunset = sunset)
    }

    fun put(date: LocalDate, latitude: Double, longitude: Double, tzId: String, result: SunriseSunsetResult) {
        val key = cacheKey(date, latitude, longitude, tzId)
        prefs.edit()
            .putString("${key}_sunrise", result.sunrise?.toString())
            .putString("${key}_sunset", result.sunset?.toString())
            .apply()
    }

    private fun cacheKey(date: LocalDate, lat: Double, lng: Double, tzId: String): String {
        val latRounded = kotlin.math.round(lat * 100) / 100.0
        val lngRounded = kotlin.math.round(lng * 100) / 100.0
        return "sr_${date}_${latRounded}_${lngRounded}_$tzId"
    }
}
