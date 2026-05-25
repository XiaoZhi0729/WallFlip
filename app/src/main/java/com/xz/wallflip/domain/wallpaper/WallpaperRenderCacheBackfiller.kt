package com.xz.wallflip.domain.wallpaper

import android.content.Context
import android.util.Log
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.repository.RuleRepository
import java.io.File

private const val PreviewPortraitWidth = 540
private const val PreviewPortraitHeight = 1170
private const val PreviewLandscapeWidth = 1170
private const val PreviewLandscapeHeight = 540

data class CacheBackfillProgress(
    val total: Int = 0,
    val completed: Int = 0,
    val currentRuleName: String? = null
)

data class CacheBackfillResult(
    val scannedRules: Int,
    val updatedRules: Int,
    val failedSources: Int
)

class WallpaperRenderCacheBackfiller(
    private val context: Context,
    private val repository: RuleRepository
) {
    suspend fun backfillMissingBlurCaches(
        onProgress: (CacheBackfillProgress) -> Unit = {}
    ): CacheBackfillResult {
        val rules = repository.getAllRulesOnce()
        val candidates = rules.flatMap { rule ->
            listOfNotNull(
                (rule.dayLockWallpaper as? WallpaperSource.LocalImage)?.takeIf { it.needsCacheBackfill() }?.let {
                    CacheCandidate(rule = rule, slot = "day_lock", source = it)
                },
                (rule.dayDesktopWallpaper as? WallpaperSource.LocalImage)?.takeIf { it.needsCacheBackfill() }?.let {
                    CacheCandidate(rule = rule, slot = "day_desktop", source = it)
                },
                (rule.nightLockWallpaper as? WallpaperSource.LocalImage)?.takeIf { it.needsCacheBackfill() }?.let {
                    CacheCandidate(rule = rule, slot = "night_lock", source = it)
                },
                (rule.nightDesktopWallpaper as? WallpaperSource.LocalImage)?.takeIf { it.needsCacheBackfill() }?.let {
                    CacheCandidate(rule = rule, slot = "night_desktop", source = it)
                }
            )
        }

        if (candidates.isEmpty()) {
            onProgress(CacheBackfillProgress())
            return CacheBackfillResult(scannedRules = rules.size, updatedRules = 0, failedSources = 0)
        }

        val updatedByRuleId = mutableMapOf<Long, WallpaperRule>()
        var completed = 0
        var failed = 0
        onProgress(CacheBackfillProgress(total = candidates.size))

        candidates.forEach { candidate ->
            onProgress(
                CacheBackfillProgress(
                    total = candidates.size,
                    completed = completed,
                    currentRuleName = candidate.rule.name
                )
            )

            val baseRule = updatedByRuleId[candidate.rule.id] ?: candidate.rule
            val currentSource = when (candidate.slot) {
                "day_lock" -> baseRule.dayLockWallpaper as? WallpaperSource.LocalImage
                "day_desktop" -> baseRule.dayDesktopWallpaper as? WallpaperSource.LocalImage
                "night_lock" -> baseRule.nightLockWallpaper as? WallpaperSource.LocalImage
                else -> baseRule.nightDesktopWallpaper as? WallpaperSource.LocalImage
            } ?: candidate.source

            runCatching {
                WallpaperRenderCache.ensureLocalImageCaches(
                    context = context,
                    source = currentSource,
                    ruleIdOrHash = candidate.rule.id.toString(),
                    slot = candidate.slot,
                    portraitWidth = PreviewPortraitWidth,
                    portraitHeight = PreviewPortraitHeight,
                    landscapeWidth = PreviewLandscapeWidth,
                    landscapeHeight = PreviewLandscapeHeight
                )
            }.onSuccess { updatedSource ->
                val updatedRule = when (candidate.slot) {
                    "day_lock" -> baseRule.copy(dayLockWallpaper = updatedSource)
                    "day_desktop" -> baseRule.copy(dayDesktopWallpaper = updatedSource)
                    "night_lock" -> baseRule.copy(nightLockWallpaper = updatedSource)
                    else -> baseRule.copy(nightDesktopWallpaper = updatedSource)
                }
                updatedByRuleId[candidate.rule.id] = updatedRule
            }.onFailure { error ->
                failed += 1
                Log.w("WallFlipCacheBackfill", "Failed to backfill ${candidate.slot} cache for rule ${candidate.rule.id}", error)
            }

            completed += 1
            onProgress(
                CacheBackfillProgress(
                    total = candidates.size,
                    completed = completed,
                    currentRuleName = candidate.rule.name
                )
            )
        }

        val updatedRules = updatedByRuleId.values.toList()
        if (updatedRules.isNotEmpty()) {
            repository.updateRules(updatedRules)
        }
        onProgress(CacheBackfillProgress(total = candidates.size, completed = completed))

        return CacheBackfillResult(
            scannedRules = rules.size,
            updatedRules = updatedRules.size,
            failedSources = failed
        )
    }

    private data class CacheCandidate(
        val rule: WallpaperRule,
        val slot: String,
        val source: WallpaperSource.LocalImage
    )
}

private fun WallpaperSource.LocalImage.needsCacheBackfill(): Boolean {
    val needsPortrait = portraitTransform.blurRadius > 0f && !renderedCachePath.isExistingFile()
    val needsLandscape = landscapeTransform.blurRadius > 0f && !renderedLandscapeCachePath.isExistingFile()
    return needsPortrait || needsLandscape
}

private fun String?.isExistingFile(): Boolean {
    return !isNullOrBlank() && File(this).exists()
}
