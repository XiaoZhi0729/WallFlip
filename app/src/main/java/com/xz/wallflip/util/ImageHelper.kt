package com.xz.wallflip.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageHelper {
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
            e.printStackTrace()
            null
        }
    }

    fun deleteWallpaperFile(context: Context, uri: Uri) {
        try {
            val file = File(uri.path ?: return)
            if (file.exists() && file.absolutePath.contains("wallpapers")) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
