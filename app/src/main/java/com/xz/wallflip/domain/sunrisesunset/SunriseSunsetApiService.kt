package com.xz.wallflip.domain.sunrisesunset

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * sunrise-sunset.org API 服务。
 *
 * 文档: https://sunrise-sunset.org/api
 * 署名要求: "Sunrise and sunset times from sunrise-sunset.org"
 */
object SunriseSunsetApiService {

    private const val BASE_URL = "https://api.sunrise-sunset.org/json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * 请求日出日落数据。
     *
     * @return [SunriseSunsetResult] 或 null（API 失败 / 极昼极夜）
     */
    suspend fun fetch(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        tzId: String
    ): SunriseSunsetResult? = withContext(Dispatchers.IO) {
        val url = buildString {
            append(BASE_URL)
            append("?lat=").append(latitude)
            append("&lng=").append(longitude)
            append("&date=").append(date)
            append("&formatted=0")
            append("&tzid=").append(tzId)
        }

        val request = Request.Builder().url(url).get().build()
        val response = client.newCall(request).execute()

        if (!response.isSuccessful) return@withContext null

        val body = response.body?.string() ?: return@withContext null
        val json = JSONObject(body)

        if (json.optString("status") != "OK") return@withContext null

        val results = json.optJSONObject("results") ?: return@withContext null

        val sunriseStr = if (results.has("sunrise")) results.getString("sunrise") else null
        val sunsetStr = if (results.has("sunset")) results.getString("sunset") else null

        val sunrise = parseTime(sunriseStr)
        val sunset = parseTime(sunsetStr)

        // 允许其中一个为 null（极昼/极夜），两者都为 null 也返回（让上层处理）
        if (sunrise == null && sunset == null) {
            return@withContext null
        }

        SunriseSunsetResult(sunrise = sunrise, sunset = sunset)
    }

    /**
     * 解析 ISO 8601 时间字符串为 [LocalTime]。
     *
     * API 返回格式: "2015-05-21T05:05:35+00:00"
     * 由于请求时传了 tzid，返回的时间可能已使用本地时区。
     * 使用 [ZonedDateTime] 解析并提取本地时间部分。
     *
     * 极昼/极夜时 API 返回哨兵值 "1970-01-01T01:00:01+01:00"（epoch date），
     * day_length=0。检测到 1970 年则返回 null。
     */
    private fun parseTime(isoString: String?): LocalTime? {
        if (isoString.isNullOrEmpty()) return null
        return try {
            val zdt = ZonedDateTime.parse(isoString)
            // 哨兵值检测：极昼/极夜时 API 返回 epoch date
            if (zdt.year == 1970) return null
            zdt.toLocalTime()
        } catch (_: Exception) {
            null
        }
    }
}
