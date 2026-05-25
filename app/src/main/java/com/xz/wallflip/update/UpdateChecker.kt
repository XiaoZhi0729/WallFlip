package com.xz.wallflip.update

import com.xz.wallflip.ui.welcome.UpdateSection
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

data class RemoteVersionInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val changelogSections: List<UpdateSection>?
)

sealed class CheckResult {
    data class HasUpdate(val info: UpdateInfo) : CheckResult()
    data object UpToDate : CheckResult()
    data object Failed : CheckResult()
}

var pendingUpdateForNavigation: UpdateInfo? = null

object UpdateChecker {
    private const val VERSION_JSON_URL =
        "https://wallflip-update-1320834207.cos.ap-beijing.myqcloud.com/version.json"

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

    suspend fun fetchChangelogSections(): List<UpdateSection>? = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.newCall(Request.Builder().url(VERSION_JSON_URL).build()).execute()
            val json = JSONObject(response.body!!.string())
            parseSections(json.optJSONArray("changelogSections"))
        }.getOrNull()
    }

    suspend fun fetchRemoteVersionInfo(): RemoteVersionInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val response = client.newCall(Request.Builder().url(VERSION_JSON_URL).build()).execute()
            val json = JSONObject(response.body!!.string())
            RemoteVersionInfo(
                versionCode = json.getInt("versionCode"),
                versionName = json.getString("versionName"),
                downloadUrl = json.getString("downloadUrl"),
                changelogSections = parseSections(json.optJSONArray("changelogSections")),
            )
        }.getOrNull()
    }

    private fun parseSections(array: org.json.JSONArray?): List<UpdateSection>? {
        if (array == null) return null
        return (0 until array.length()).map { i ->
            val section = array.getJSONObject(i)
            val contentArray = section.getJSONArray("content")
            UpdateSection(
                title = section.getString("title"),
                content = (0 until contentArray.length()).map { j -> contentArray.getString(j) }
            )
        }
    }
}
