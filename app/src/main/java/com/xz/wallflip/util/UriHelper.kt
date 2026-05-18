package com.xz.wallflip.util

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object UriHelper {
    private const val TAG = "UriHelper"
    private const val WALLPAPER_CACHE_DIR = "wallpaper_cache"

    /**
     * 将 URI 指向的图片复制到应用私有目录，返回新的 file:// URI
     * 这样可以解决 Photo Picker URI 的跨进程权限问题
     */
    fun copyUriToPrivateStorage(context: Context, uri: Uri): String {
        try {
            val cacheDir = File(context.filesDir, WALLPAPER_CACHE_DIR)
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }

            // 生成唯一文件名
            val fileName = "wallpaper_${System.currentTimeMillis()}_${uri.hashCode()}.jpg"
            val destFile = File(cacheDir, fileName)

            // 复制文件
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            val newUri = Uri.fromFile(destFile).toString()
            Log.d(TAG, "copyUriToPrivateStorage: Copied $uri to $newUri")
            return newUri
        } catch (e: Exception) {
            Log.e(TAG, "copyUriToPrivateStorage: Failed to copy URI", e)
            // 如果复制失败，返回原 URI
            return uri.toString()
        }
    }

    /**
     * 检查 URI 是否是 Photo Picker URI
     */
    fun isPhotoPickerUri(uri: Uri): Boolean {
        return uri.authority == "media" && uri.path?.contains("picker") == true
    }

    /**
     * 清理旧的缓存文件（保留最近 30 天的）
     */
    fun cleanOldCache(context: Context) {
        try {
            val cacheDir = File(context.filesDir, WALLPAPER_CACHE_DIR)
            if (!cacheDir.exists()) return

            val thirtyDaysAgo = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
            cacheDir.listFiles()?.forEach { file ->
                if (file.lastModified() < thirtyDaysAgo) {
                    file.delete()
                    Log.d(TAG, "cleanOldCache: Deleted old file ${file.name}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "cleanOldCache: Failed to clean cache", e)
        }
    }
}
