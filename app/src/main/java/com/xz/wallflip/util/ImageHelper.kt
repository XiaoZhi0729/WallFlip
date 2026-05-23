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
        Log.d(TAG, "copyImageToInternalStorage: Starting copy from $sourceUri")
        return try {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
            if (inputStream == null) {
                Log.e(TAG, "copyImageToInternalStorage: Failed to open input stream for $sourceUri")
                return null
            }

            val wallpapersDir = File(context.filesDir, "wallpapers")
            if (!wallpapersDir.exists()) {
                val created = wallpapersDir.mkdirs()
                Log.d(TAG, "copyImageToInternalStorage: Created wallpapers directory: $created")
            }

            val fileName = "wallpaper_${UUID.randomUUID()}.jpg"
            val destFile = File(wallpapersDir, fileName)
            Log.d(TAG, "copyImageToInternalStorage: Destination file: ${destFile.absolutePath}")

            FileOutputStream(destFile).use { outputStream ->
                val bytesCopied = inputStream.copyTo(outputStream)
                Log.d(TAG, "copyImageToInternalStorage: Copied $bytesCopied bytes")
            }
            inputStream.close()

            val resultUri = Uri.fromFile(destFile)
            Log.i(TAG, "copyImageToInternalStorage: Successfully copied to $resultUri")
            resultUri
        } catch (e: Exception) {
            Log.e(TAG, "copyImageToInternalStorage: Failed to copy image from $sourceUri", e)
            null
        }
    }

    fun decodeBitmapFromUri(context: Context, uri: Uri): android.graphics.Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { 
                android.graphics.BitmapFactory.decodeStream(it)
            }
        } catch (e: Exception) {
            Log.e(TAG, "decodeBitmapFromUri: Failed to decode $uri", e)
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
