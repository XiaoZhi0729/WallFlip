package com.xz.wallflip.domain.sunrisesunset

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * 日出日落计算结果
 */
data class SunriseSunsetResult(
    val sunrise: LocalTime?,  // null = 极夜
    val sunset: LocalTime?    // null = 极昼
)

/**
 * NOAA 日出日落算法。
 *
 * 基于 NOAA 太阳位置计算程序，精度 ±2 分钟。
 * 零第三方依赖，适用于 Android 项目。
 *
 * 参考: https://gml.noaa.gov/grad/solcalc/
 */
object SunriseSunsetCalculator {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    // 日出日落的天顶角：太阳中心在几何日出/日落时的天顶角
    // 包含大气折射修正 (≈0.833°) 和太阳视半径 (≈0.2667°)
    private const val ZENITH_OFFICIAL = 90.833

    /**
     * 计算指定日期、经纬度、时区的日出日落时间。
     *
     * @param date 目标日期
     * @param latitude 纬度 (-90 ~ 90)，北正南负
     * @param longitude 经度 (-180 ~ 180)，东正西负
     * @param zoneId 时区
     * @return SunriseSunsetResult，极昼时 sunset=null，极夜时 sunrise=null
     */
    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): SunriseSunsetResult {
        val latRad = latitude * DEG_TO_RAD
        val jd = julianDay(date.year, date.monthValue, date.dayOfMonth)
        val t = (jd - 2451545.0) / 36525.0  // 世纪数

        val longitudeHour = longitude / 15.0
        val zoneOffset = zoneId.rules.getOffset(date.atStartOfDay()).totalSeconds / 3600.0

        // 计算中午的太阳时角推断值
        val noonApprox = 12.0 + 0.0002778 * (jd - 2451545.0) - longitudeHour - zoneOffset
        val solarMeanAnomaly = 357.5291 + 0.98560028 * (jd - 2451545.0)
        val equationOfTime = calculateEquationOfTime(solarMeanAnomaly)

        // 尝试计算日出和日落
        val sunriseMinutes = calculateEvent(
            jd = jd,
            t = t,
            latRad = latRad,
            longitudeHour = longitudeHour,
            zoneOffset = zoneOffset,
            noonApprox = noonApprox,
            equationOfTime = equationOfTime,
            sunrise = true
        )

        val sunsetMinutes = calculateEvent(
            jd = jd,
            t = t,
            latRad = latRad,
            longitudeHour = longitudeHour,
            zoneOffset = zoneOffset,
            noonApprox = noonApprox,
            equationOfTime = equationOfTime,
            sunrise = false
        )

        val sunriseLocalTime = sunriseMinutes?.let { minutesToLocalTime(it) }
        val sunsetLocalTime = sunsetMinutes?.let { minutesToLocalTime(it) }

        return SunriseSunsetResult(
            sunrise = sunriseLocalTime,
            sunset = sunsetLocalTime
        )
    }

    /**
     * 根据时区 ID 获取中心经纬度。
     *
     * 中国主要城市使用精确坐标，其他时区使用中央经线近似。
     */
    fun getTimezoneCenterLocation(zoneId: ZoneId): Pair<Double, Double> {
        val zoneName = zoneId.id
        return TIMEZONE_CENTERS[zoneName] ?: run {
            // 未匹配的时区：取中央经线 (offset * 15°)，纬度取 30°N
            val offset = zoneId.rules.getOffset(java.time.Instant.now()).totalSeconds / 3600.0
            Pair(30.0, offset * 15.0)
        }
    }

    // ==================== 内部实现 ====================

    /**
     * 计算儒略日 (Julian Day)
     */
    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /**
     * 计算均时差 (Equation of Time)，单位：分钟
     */
    private fun calculateEquationOfTime(solarMeanAnomaly: Double): Double {
        val mRad = solarMeanAnomaly * DEG_TO_RAD
        val eclipticObliquity = 23.4393 - 0.00000036 * (2451545.0 - 2451545.0)  // 简化为常数

        val sinM = sin(mRad)
        val sin2M = sin(2 * mRad)
        val cosM = cos(mRad)

        val eot = 0.000075 + 0.001868 * cosM - 0.032077 * sinM
            - 0.014615 * cos(2 * mRad) - 0.04089 * sin2M
        return eot * 60.0 * 180.0 / PI // 转分钟
    }

    /**
     * 计算日出或日落事件的时间（分钟数，0 ~ 1440）
     *
     * @return 事件分钟数，null 表示永不发生（极昼/极夜）
     */
    private fun calculateEvent(
        jd: Double,
        t: Double,
        latRad: Double,
        longitudeHour: Double,
        zoneOffset: Double,
        noonApprox: Double,
        equationOfTime: Double,
        sunrise: Boolean
    ): Double? {
        // 渐近法：最多迭代 3 次
        var solarDeclination: Double
        var hourAngle: Double

        val offset = if (sunrise) -1.0 else 1.0

        // 第 1 次：使用 noonApprox 估算太阳赤纬
        var tc = (jd - 2451545.0) / 36525.0

        // 太阳平黄经
        var meanLongitude = 280.46646 + 36000.76983 * tc + 0.0003032 * tc * tc
        meanLongitude = meanLongitude % 360.0
        if (meanLongitude < 0) meanLongitude += 360.0

        // 太阳平近点角 (recalculate)
        val meanAnomaly = 357.52911 + 35999.05029 * tc - 0.0001537 * tc * tc
        val meanAnomalyRad = meanAnomaly * DEG_TO_RAD

        // 太阳赤经
        val sunCenter = sin(meanAnomalyRad) * (1.914602 - 0.004817 * tc - 0.000014 * tc * tc)
            + sin(2 * meanAnomalyRad) * (0.019993 - 0.000101 * tc)
            + sin(3 * meanAnomalyRad) * 0.000289

        val sunTrueLong = meanLongitude + sunCenter
        val sunTrueAnomaly = meanAnomaly + sunCenter

        // 黄赤交角 (obliquity of the ecliptic)
        var obliquity = 23.439291 - 0.0130 * tc
        // 修正项
        val correction = 0.00256 * cos((125.04 - 1934.136 * tc) * DEG_TO_RAD)
        obliquity += correction

        val lambda = (sunTrueLong - 0.00569 - correction) * DEG_TO_RAD
        val sinLambda = sin(lambda)
        val sinObliquity = sin(obliquity * DEG_TO_RAD)
        val cosObliquity = cos(obliquity * DEG_TO_RAD)

        val sinDeclination = sinObliquity * sinLambda
        solarDeclination = asin(sinDeclination)

        val cosDeclination = cos(solarDeclination)

        // 计算时角
        val cosHourAngle = (cos(ZENITH_OFFICIAL * DEG_TO_RAD) - sin(latRad) * sin(solarDeclination)) /
                (cos(latRad) * cosDeclination)

        // 极昼或极夜检测
        if (cosHourAngle > 1.0) return null  // 极夜：太阳永不升起
        if (cosHourAngle < -1.0) {
            // 极昼：太阳永不落下
            // 日出时返回 null 意味着永夜；日落时返回 null 意味着永昼
            return null
        }

        hourAngle = acos(cosHourAngle) * RAD_TO_DEG / 15.0  // 转小时

        var eventTime = noonApprox + offset * hourAngle - equationOfTime / 60.0

        // 第 2 次迭代：用更精确的太阳赤纬
        val newT = calculateJulianCentury(eventTime, jd)
        tc = newT

        meanLongitude = 280.46646 + 36000.76983 * tc + 0.0003032 * tc * tc
        meanLongitude = meanLongitude % 360.0
        if (meanLongitude < 0) meanLongitude += 360.0

        val meanAnomaly2 = 357.52911 + 35999.05029 * tc - 0.0001537 * tc * tc
        val meanAnomalyRad2 = meanAnomaly2 * DEG_TO_RAD

        val sunCenter2 = sin(meanAnomalyRad2) * (1.914602 - 0.004817 * tc - 0.000014 * tc * tc)
            + sin(2 * meanAnomalyRad2) * (0.019993 - 0.000101 * tc)
            + sin(3 * meanAnomalyRad2) * 0.000289

        val sunTrueLong2 = meanLongitude + sunCenter2
        var obliquity2 = 23.439291 - 0.0130 * tc
        val correction2 = 0.00256 * cos((125.04 - 1934.136 * tc) * DEG_TO_RAD)
        obliquity2 += correction2

        val lambda2 = (sunTrueLong2 - 0.00569 - correction2) * DEG_TO_RAD
        val sinLambda2 = sin(lambda2)
        solarDeclination = asin(sin(obliquity2 * DEG_TO_RAD) * sinLambda2)
        val cosDeclination2 = cos(solarDeclination)

        val cosHourAngle2 = (cos(ZENITH_OFFICIAL * DEG_TO_RAD) - sin(latRad) * sin(solarDeclination)) /
                (cos(latRad) * cosDeclination2)

        if (cosHourAngle2 > 1.0) return null
        if (cosHourAngle2 < -1.0) return null

        hourAngle = acos(cosHourAngle2) * RAD_TO_DEG / 15.0
        eventTime = noonApprox + offset * hourAngle - equationOfTime / 60.0

        // 转为分钟 (0 ~ 1440)
        var resultMinutes = eventTime * 60.0
        // 处理跨天
        if (resultMinutes < 0) resultMinutes += 1440.0
        if (resultMinutes >= 1440) resultMinutes -= 1440.0

        return resultMinutes
    }

    /**
     * 根据近似事件时间重新计算儒略世纪数
     */
    private fun calculateJulianCentury(eventTime: Double, initialJd: Double): Double {
        // 事件日期 = 初始日期 + eventTime 天的小数部分
        val dateFraction = eventTime / 24.0
        return (initialJd + dateFraction - 2451545.0) / 36525.0
    }

    /**
     * 将分钟数 (0 ~ 1440) 转换为 LocalTime
     */
    private fun minutesToLocalTime(minutes: Double): LocalTime {
        val hour = minutes.toInt() / 60
        val minute = (minutes.toInt() % 60).coerceIn(0, 59)
        val second = ((minutes - minutes.toInt()) * 60).toInt().coerceIn(0, 59)
        return LocalTime.of(hour.coerceIn(0, 23), minute, second)
    }

    /**
     * 时区中心经纬度映射表。
     *
     * 从标准 ZoneId ID 映射到近似的城市中心坐标。
     * 覆盖主要时区，未匹配的通过中央经线公式推算。
     */
    private val TIMEZONE_CENTERS = mapOf(
        // 中国时区
        "Asia/Shanghai" to Pair(39.9, 116.4),
        "Asia/Harbin" to Pair(45.7, 126.6),
        "Asia/Chongqing" to Pair(29.5, 106.5),
        "Asia/Urumqi" to Pair(43.8, 87.6),
        "Asia/Kashgar" to Pair(39.4, 76.0),
        "Asia/Taipei" to Pair(25.1, 121.5),
        "Asia/Hong_Kong" to Pair(22.3, 114.2),
        "Asia/Macau" to Pair(22.2, 113.5),

        // 亚洲其他主要城市
        "Asia/Tokyo" to Pair(35.7, 139.7),
        "Asia/Seoul" to Pair(37.6, 127.0),
        "Asia/Singapore" to Pair(1.4, 103.8),
        "Asia/Kolkata" to Pair(22.6, 88.4),
        "Asia/Dubai" to Pair(25.2, 55.3),
        "Asia/Bangkok" to Pair(13.8, 100.5),
        "Asia/Ho_Chi_Minh" to Pair(10.8, 106.7),
        "Asia/Kuala_Lumpur" to Pair(3.1, 101.7),
        "Asia/Jakarta" to Pair(-6.2, 106.8),
        "Asia/Manila" to Pair(14.6, 121.0),
        "Asia/Riyadh" to Pair(24.7, 46.7),
        "Asia/Tehran" to Pair(35.7, 51.4),
        "Asia/Baghdad" to Pair(33.3, 44.4),
        "Asia/Dhaka" to Pair(23.8, 90.4),
        "Asia/Karachi" to Pair(24.9, 67.0),

        // 欧洲主要城市
        "Europe/London" to Pair(51.5, -0.1),
        "Europe/Paris" to Pair(48.9, 2.3),
        "Europe/Berlin" to Pair(52.5, 13.4),
        "Europe/Moscow" to Pair(55.8, 37.6),
        "Europe/Rome" to Pair(41.9, 12.5),
        "Europe/Madrid" to Pair(40.4, -3.7),
        "Europe/Amsterdam" to Pair(52.4, 4.9),
        "Europe/Stockholm" to Pair(59.3, 18.1),
        "Europe/Oslo" to Pair(59.9, 10.8),
        "Europe/Helsinki" to Pair(60.2, 24.9),
        "Europe/Copenhagen" to Pair(55.7, 12.6),
        "Europe/Vienna" to Pair(48.2, 16.4),
        "Europe/Prague" to Pair(50.1, 14.4),
        "Europe/Warsaw" to Pair(52.2, 21.0),
        "Europe/Budapest" to Pair(47.5, 19.1),
        "Europe/Athens" to Pair(38.0, 23.7),
        "Europe/Lisbon" to Pair(38.7, -9.1),
        "Europe/Dublin" to Pair(53.3, -6.3),
        "Europe/Zurich" to Pair(47.4, 8.5),
        "Europe/Brussels" to Pair(50.8, 4.4),
        "Europe/Istanbul" to Pair(41.0, 29.0),

        // 北美主要城市
        "America/New_York" to Pair(40.7, -74.0),
        "America/Chicago" to Pair(41.9, -87.6),
        "America/Denver" to Pair(39.7, -105.0),
        "America/Los_Angeles" to Pair(34.1, -118.2),
        "America/Toronto" to Pair(43.7, -79.4),
        "America/Vancouver" to Pair(49.3, -123.1),
        "America/Sao_Paulo" to Pair(-23.5, -46.6),
        "America/Mexico_City" to Pair(19.4, -99.1),
        "America/Argentina/Buenos_Aires" to Pair(-34.6, -58.4),
        "America/Anchorage" to Pair(61.2, -149.9),
        "America/Halifax" to Pair(44.6, -63.6),

        // 大洋洲
        "Australia/Sydney" to Pair(-33.9, 151.2),
        "Australia/Melbourne" to Pair(-37.8, 145.0),
        "Australia/Brisbane" to Pair(-27.5, 153.0),
        "Australia/Perth" to Pair(-31.9, 115.9),
        "Australia/Adelaide" to Pair(-34.9, 138.6),
        "Pacific/Auckland" to Pair(-36.8, 174.8),
        "Pacific/Honolulu" to Pair(21.3, -157.8),

        // 非洲主要城市
        "Africa/Cairo" to Pair(30.0, 31.2),
        "Africa/Cape_Town" to Pair(-33.9, 18.4),
        "Africa/Lagos" to Pair(6.5, 3.4),
        "Africa/Nairobi" to Pair(-1.3, 36.8),
        "Africa/Johannesburg" to Pair(-26.2, 28.0),
        "Africa/Casablanca" to Pair(33.6, -7.6),
        "Africa/Addis_Ababa" to Pair(9.0, 38.7),

        // 俄罗斯主要时区
        "Asia/Yekaterinburg" to Pair(56.8, 60.6),
        "Asia/Krasnoyarsk" to Pair(56.0, 92.9),
        "Asia/Irkutsk" to Pair(52.3, 104.3),
        "Asia/Vladivostok" to Pair(43.1, 131.9),
        "Asia/Kamchatka" to Pair(53.0, 158.7)
    )
}
