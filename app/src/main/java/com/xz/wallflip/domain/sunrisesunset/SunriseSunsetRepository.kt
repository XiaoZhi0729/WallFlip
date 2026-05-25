package com.xz.wallflip.domain.sunrisesunset

import android.content.Context
import android.util.Log
import com.xz.wallflip.util.LocationHelper
import java.time.LocalDate
import java.time.ZoneId

/**
 * 日出日落数据仓库。
 *
 * 策略：缓存 → sunrise-sunset.org API → 本地 NOAA 计算降级。
 * 缓存命中则直接返回；未命中时请求 API 并写缓存；API 失败时降级到本地计算。
 */
class SunriseSunsetRepository(context: Context) {

    private val locationHelper = LocationHelper(context)
    private val cache = SunriseSunsetCache(context)

    companion object {
        private const val TAG = "SunriseSunsetRepo"
    }

    /**
     * 获取日出日落时间。
     *
     * @param date 目标日期
     * @param manualLat 手动纬度，非 null 则优先使用
     * @param manualLng 手动经度
     * @param zoneId 时区
     */
    suspend fun getSunriseSunset(
        date: LocalDate,
        manualLat: Double?,
        manualLng: Double?,
        zoneId: ZoneId
    ): SunriseSunsetResult {
        val location = locationHelper.resolveLocation(manualLat, manualLng)

        // 1. 缓存
        cache.get(date, location.latitude, location.longitude, zoneId.id)?.let {
            Log.d(TAG, "Cache hit for $date")
            return it
        }

        // 2. API
        try {
            val apiResult = SunriseSunsetApiService.fetch(
                date = date,
                latitude = location.latitude,
                longitude = location.longitude,
                tzId = zoneId.id
            )
            if (apiResult != null) {
                cache.put(date, location.latitude, location.longitude, zoneId.id, apiResult)
                Log.d(TAG, "API success for $date: sunrise=${apiResult.sunrise}, sunset=${apiResult.sunset}")
                return apiResult
            }
        } catch (e: Exception) {
            Log.w(TAG, "API failed, falling back to local: ${e.message}")
        }

        // 3. 降级：本地 NOAA 计算
        Log.d(TAG, "Falling back to local calculation for $date")
        return SunriseSunsetCalculator.calculate(date, location.latitude, location.longitude, zoneId)
    }
}
