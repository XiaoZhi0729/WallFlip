package com.xz.wallflip.util

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageHelper {
    private const val TAG = "ImageHelper"

    fun copyImageToInternalStorage(context: Context, sourceUri: Uri): Uri? {
        return try {
            val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null

            val wallpapersDir = File(context.filesDir, "wallpapers")
            if (!wallpapersDir.exists()) {
                wallpapersDir.mkdirs()
            }

            val fileName = "wallpaper_${UUID.randomUUID()}.jpg"
            val destFile = File(wallpapersDir, fileName)

            FileOutputStream(destFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()

            Uri.fromFile(destFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy image", e)
            null
        }
    }

    fun deleteWallpaperFile(context: Context, uri: Uri) {
        try {
            val wallpapersDir = File(context.filesDir, "wallpapers")
            val canonicalWallpapersPath = wallpapersDir.canonicalPath

            val filePath = uri.path
            if (filePath == null) {
                Log.w(TAG, "deleteWallpaperFile: uri.path is null")
                return
            }

            val file = File(filePath)
            if (!file.exists()) {
                Log.w(TAG, "deleteWallpaperFile: file does not exist: $filePath")
                return
            }

            val canonicalFilePath = file.canonicalPath
            if (!canonicalFilePath.startsWith(canonicalWallpapersPath)) {
                Log.w(TAG, "deleteWallpaperFile: file is outside wallpapers directory: $canonicalFilePath")
                return
            }

            val deleted = file.delete()
            if (deleted) {
                Log.i(TAG, "Successfully deleted wallpaper file: $canonicalFilePath")
            } else {
                Log.w(TAG, "Failed to delete wallpaper file: $canonicalFilePath")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting wallpaper file", e)
        }
    }
}
