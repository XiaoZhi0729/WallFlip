package com.xz.wallflip.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.xz.wallflip.domain.sunrisesunset.SunriseSunsetCalculator
import java.time.ZoneId

/**
 * 位置获取结果
 */
sealed class LocationResult {
    data class Success(val latitude: Double, val longitude: Double) : LocationResult()
    data object PermissionDenied : LocationResult()
    data object Unavailable : LocationResult()
}

/**
 * 位置来源
 */
enum class LocationSource {
    MANUAL,    // 用户手动输入
    GPS,       // FusedLocationProvider / LocationManager
    TIMEZONE   // 时区中心推算
}

/**
 * 解析后的位置
 */
data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val source: LocationSource
)

/**
 * 位置获取工具类。
 *
 * 实现三级降级策略：
 * 1. 手动输入（用户保存的 lat/lng）
 * 2. GPS / 网络定位
 * 3. 时区中心点映射
 */
class LocationHelper(private val context: Context) {

    /**
     * 获取最佳可用位置（三级降级）。
     *
     * @param manualLat 手动纬度，非 null 则直接使用
     * @param manualLng 手动经度
     * @return ResolvedLocation，永不失败——最差降到时区估算
     */
    fun resolveLocation(
        manualLat: Double?,
        manualLng: Double?
    ): ResolvedLocation {
        // 第一级：手动输入
        if (manualLat != null && manualLng != null) {
            return ResolvedLocation(
                latitude = manualLat,
                longitude = manualLng,
                source = LocationSource.MANUAL
            )
        }

        // 第二级：GPS / 网络定位
        if (hasLocationPermission()) {
            val gpsLocation = getLastKnownLocation()
            if (gpsLocation != null) {
                return ResolvedLocation(
                    latitude = gpsLocation.latitude,
                    longitude = gpsLocation.longitude,
                    source = LocationSource.GPS
                )
            }
        }

        // 第三级：时区中心估算
        val (lat, lng) = SunriseSunsetCalculator.getTimezoneCenterLocation(ZoneId.systemDefault())
        return ResolvedLocation(
            latitude = lat,
            longitude = lng,
            source = LocationSource.TIMEZONE
        )
    }

    /**
     * 检查位置权限是否已授予。
     */
    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 获取上一次已知位置（非阻塞，不主动开启 GPS）。
     */
    private fun getLastKnownLocation(): Location? {
        val locationManager =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        // 按精度优先级尝试
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLocation: Location? = null
        var bestAccuracy = Float.MAX_VALUE

        for (provider in providers) {
            try {
                val location = locationManager.getLastKnownLocation(provider) ?: continue
                val accuracy = location.accuracy
                // 精度优于 100 米，直接返回
                if (accuracy < 100f) return location
                // 否则记录最优
                if (accuracy < bestAccuracy) {
                    bestLocation = location
                    bestAccuracy = accuracy
                }
            } catch (_: SecurityException) {
                // 权限被撤销
                return null
            } catch (_: IllegalArgumentException) {
                // provider 不存在
                continue
            }
        }

        return bestLocation
    }
}
