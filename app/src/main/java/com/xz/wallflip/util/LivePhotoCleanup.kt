package com.xz.wallflip.util

import android.content.Context
import android.util.Log
import com.xz.wallflip.data.repository.RuleRepository
import java.io.File

object LivePhotoCleanup {
    private const val TAG = "LivePhotoCleanup"

    suspend fun gc(context: Context, repository: RuleRepository) {
        try {
            val livePhotosDir = File(context.filesDir, "live_photos")

            // 收集所有规则中引用的 live photo 视频文件
            val allRules = repository.getAllRulesOnce()
            val referencedFiles = allRules.flatMap { rule ->
                listOfNotNull(
                    (rule.dayLockWallpaper as? com.xz.wallflip.data.model.WallpaperSource.LocalImage)?.livePhotoVideoFileName,
                    (rule.dayDesktopWallpaper as? com.xz.wallflip.data.model.WallpaperSource.LocalImage)?.livePhotoVideoFileName,
                    (rule.nightLockWallpaper as? com.xz.wallflip.data.model.WallpaperSource.LocalImage)?.livePhotoVideoFileName,
                    (rule.nightDesktopWallpaper as? com.xz.wallflip.data.model.WallpaperSource.LocalImage)?.livePhotoVideoFileName
                )
            }.toSet()

            // 派生引用：每个 video_xxx.mp4 的干净裁剪源 video_xxx_src.mp4 也需保留
            val protectedFiles = referencedFiles + referencedFiles.mapNotNull { name ->
                if (name.endsWith(".mp4")) name.removeSuffix(".mp4") + "_src.mp4" else null
            }.toSet()

            // 删除未被引用的 .mp4 文件
            val orphans = livePhotosDir.takeIf { it.exists() && it.isDirectory }
                ?.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".mp4") && it.name !in protectedFiles }
            if (orphans != null) {
                for (file in orphans) {
                    if (file.delete()) {
                        Log.d(TAG, "gc: Deleted orphan ${file.name}")
                    }
                }
                Log.i(TAG, "gc: Deleted ${orphans.size} orphan live photo files")
            }
        } catch (e: Exception) {
            Log.e(TAG, "gc: Failed", e)
        }
    }
}
