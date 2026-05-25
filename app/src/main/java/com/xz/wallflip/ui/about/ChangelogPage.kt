package com.xz.wallflip.ui.about

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.welcome.UpdateSection
import com.xz.wallflip.ui.welcome.WelcomeUpdateScreen
import com.xz.wallflip.update.CheckResult
import com.xz.wallflip.update.RemoteVersionInfo
import com.xz.wallflip.update.UpdateChecker
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val CACHE_FILE = "changelog_cache.json"

private fun loadCachedSections(context: Context): List<UpdateSection> {
    val file = File(context.filesDir, CACHE_FILE)
    if (!file.exists()) return emptyList()
    return try {
        val json = JSONObject(file.readText())
        if (json.getInt("versionCode") == BuildConfig.VERSION_CODE) {
            val arr = json.getJSONArray("sections")
            (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                val c = s.getJSONArray("content")
                UpdateSection(
                    title = s.getString("title"),
                    content = (0 until c.length()).map { j -> c.getString(j) }
                )
            }
        } else emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveCachedSections(context: Context, sections: List<UpdateSection>) {
    val file = File(context.filesDir, CACHE_FILE)
    try {
        val json = JSONObject().apply {
            put("versionCode", BuildConfig.VERSION_CODE)
            put("sections", JSONArray().apply {
                sections.forEach { section ->
                    put(JSONObject().apply {
                        put("title", section.title)
                        put("content", JSONArray().apply {
                            section.content.forEach { put(it) }
                        })
                    })
                }
            })
        }
        file.writeText(json.toString())
    } catch (_: Exception) {}
}

@Composable
fun ChangelogPage(nav: NavPath<Screen>) {
    val context = LocalContext.current
    var remoteInfo by remember { mutableStateOf<RemoteVersionInfo?>(null) }
    var showRemoteSections by remember { mutableStateOf(false) }
    var cachedSections by remember { mutableStateOf(loadCachedSections(context)) }

    LaunchedEffect(Unit) {
        val info = UpdateChecker.fetchRemoteVersionInfo()
        remoteInfo = info
        if (info != null && info.versionCode == BuildConfig.VERSION_CODE) {
            val sections = info.changelogSections ?: emptyList()
            cachedSections = sections
            saveCachedSections(context, sections)
        }
    }

    WelcomeUpdateScreen(
        nav = nav,
        onCheckUpdate = {
            val result = UpdateChecker.check(BuildConfig.VERSION_CODE)
            if (result is CheckResult.HasUpdate) {
                showRemoteSections = true
            }
            result
        },
        changelogSections = if (showRemoteSections) {
            remoteInfo?.changelogSections ?: cachedSections
        } else {
            cachedSections
        },
        isLoading = remoteInfo == null && cachedSections.isEmpty(),
    )
}
