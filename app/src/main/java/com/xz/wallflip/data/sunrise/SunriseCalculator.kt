package com.xz.wallflip.data.sunrise

import android.util.Log
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object SunriseCalculator {
    private const val TAG = "SunriseCalculator"

    data class SunTimes(
        val sunrise: LocalTime,
        val sunset: LocalTime
    )

    /**
     * 计算指定日期和地理位置的日出日落时间
     *
     * @param date 日期（使用系统时区）
     * @param latitude 纬度 (-90 到 90)
     * @param longitude 经度 (-180 到 180)
     * @return 日出日落时间（系统时区的本地时间）
     *
     * 注意：返回的时间是基于系统时区的本地时间。
     * 计算考虑了经度对应的时区偏移。
     */
    fun calculate(date: LocalDate, latitude: Double, longitude: Double): SunTimes {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            Log.w(TAG, "Invalid coordinates: lat=$latitude, lon=$longitude")
            return SunTimes(LocalTime.of(6, 0), LocalTime.of(18, 0))
        }

        val julianDay = calculateJulianDay(date)
        val julianCentury = (julianDay - 2451545.0) / 36525.0

        val sunMeanLongitude = (280.46646 + julianCentury * (36000.76983 + julianCentury * 0.0003032)) % 360
        val sunMeanAnomaly = 357.52911 + julianCentury * (35999.05029 - 0.0001537 * julianCentury)
        val earthOrbitEccentricity = 0.016708634 - julianCentury * (0.000042037 + 0.0000001267 * julianCentury)

        val sunEquationOfCenter = sin(Math.toRadians(sunMeanAnomaly)) * (1.914602 - julianCentury * (0.004817 + 0.000014 * julianCentury)) +
                sin(Math.toRadians(2 * sunMeanAnomaly)) * (0.019993 - 0.000101 * julianCentury) +
                sin(Math.toRadians(3 * sunMeanAnomaly)) * 0.000289

        val sunTrueLongitude = sunMeanLongitude + sunEquationOfCenter
        val sunApparentLongitude = sunTrueLongitude - 0.00569 - 0.00478 * sin(Math.toRadians(125.04 - 1934.136 * julianCentury))

        val meanObliquityOfEcliptic = 23.0 + (26.0 + ((21.448 - julianCentury * (46.815 + julianCentury * (0.00059 - julianCentury * 0.001813)))) / 60.0) / 60.0
        val obliquityCorrection = meanObliquityOfEcliptic + 0.00256 * cos(Math.toRadians(125.04 - 1934.136 * julianCentury))

        val sunDeclination = Math.toDegrees(asin(sin(Math.toRadians(obliquityCorrection)) * sin(Math.toRadians(sunApparentLongitude))))

        val equationOfTime = 4 * Math.toDegrees(
            tan(Math.toRadians(obliquityCorrection / 2)) * tan(Math.toRadians(obliquityCorrection / 2)) * sin(Math.toRadians(2 * sunMeanLongitude)) -
                    2 * earthOrbitEccentricity * sin(Math.toRadians(sunMeanAnomaly)) +
                    4 * earthOrbitEccentricity * tan(Math.toRadians(obliquityCorrection / 2)) * tan(Math.toRadians(obliquityCorrection / 2)) * sin(Math.toRadians(sunMeanAnomaly)) * cos(Math.toRadians(2 * sunMeanLongitude)) -
                    0.5 * tan(Math.toRadians(obliquityCorrection / 2)) * tan(Math.toRadians(obliquityCorrection / 2)) * tan(Math.toRadians(obliquityCorrection / 2)) * tan(Math.toRadians(obliquityCorrection / 2)) * sin(Math.toRadians(4 * sunMeanLongitude)) -
                    1.25 * earthOrbitEccentricity * earthOrbitEccentricity * sin(Math.toRadians(2 * sunMeanAnomaly))
        )

        val zenith = 90.833

        val cosHourAngleArg = (cos(Math.toRadians(zenith)) - sin(Math.toRadians(latitude)) * sin(Math.toRadians(sunDeclination))) /
                (cos(Math.toRadians(latitude)) * cos(Math.toRadians(sunDeclination)))

        if (cosHourAngleArg < -1.0) {
            Log.i(TAG, "Polar day detected at lat=$latitude")
            return SunTimes(LocalTime.of(0, 0), LocalTime.of(23, 59))
        }

        if (cosHourAngleArg > 1.0) {
            Log.i(TAG, "Polar night detected at lat=$latitude")
            return SunTimes(LocalTime.of(12, 0), LocalTime.of(12, 0))
        }

        val hourAngle = Math.toDegrees(acos(cosHourAngleArg))

        val sunriseMinutes = 720 - 4 * (longitude + hourAngle) - equationOfTime
        val sunsetMinutes = 720 - 4 * (longitude - hourAngle) - equationOfTime

        if (sunriseMinutes < -60 || sunriseMinutes > 1500 ||
            sunsetMinutes < -60 || sunsetMinutes > 1500) {
            Log.w(TAG, "Unusual sun times: sunrise=$sunriseMinutes, sunset=$sunsetMinutes at lat=$latitude, lon=$longitude")
        }

        val sunrise = minutesToLocalTime(sunriseMinutes)
        val sunset = minutesToLocalTime(sunsetMinutes)

        Log.d(TAG, "Calculated for date=$date, lat=$latitude, lon=$longitude: sunrise=$sunrise, sunset=$sunset")

        return SunTimes(sunrise, sunset)
    }

    private fun calculateJulianDay(date: LocalDate): Double {
        val year = date.year
        val month = date.monthValue
        val day = date.dayOfMonth

        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3

        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045.0
    }

    private fun minutesToLocalTime(minutes: Double): LocalTime {
        val normalizedMinutes = ((minutes % 1440) + 1440) % 1440
        val totalMinutes = normalizedMinutes.toInt().coerceIn(0, 1439)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return LocalTime.of(hours, mins)
    }
}
