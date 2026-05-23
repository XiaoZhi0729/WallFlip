package com.xz.wallflip.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val changelog: String
)

sealed class CheckResult {
    data class HasUpdate(val info: UpdateInfo) : CheckResult()
    data object UpToDate : CheckResult()
    data object Failed : CheckResult()
}

object UpdateChecker {
    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/XiaoZhi0729/XiaoZhi0729.github.io/main/version.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun check(currentVersionCode: Int): CheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.newCall(Request.Builder().url(VERSION_JSON_URL).build()).execute()
            val json = JSONObject(response.body!!.string())
            val remoteCode = json.getInt("versionCode")
            if (remoteCode > currentVersionCode) {
                CheckResult.HasUpdate(
                    UpdateInfo(
                        versionCode = remoteCode,
                        versionName = json.getString("versionName"),
                        downloadUrl = json.getString("downloadUrl"),
                        changelog = json.optString("changelog", "")
                    )
                )
            } else {
                CheckResult.UpToDate
            }
        }.getOrElse { CheckResult.Failed }
    }
}
