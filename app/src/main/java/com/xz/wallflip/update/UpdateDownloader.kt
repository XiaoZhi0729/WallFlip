package com.xz.wallflip.update

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class DownloadState {
    data object Idle : DownloadState()
    data class Progress(val percent: Int, val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    data class Paused(val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    data class Completed(val file: File) : DownloadState()
    data class Failed(val message: String) : DownloadState()
}

object UpdateDownloader {

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun downloadApk(context: Context, url: String): Flow<DownloadState> = flow {
        emit(DownloadState.Progress(0, 0, 0))

        val apkDir = File(context.filesDir, "apk")
        if (!apkDir.exists()) apkDir.mkdirs()
        val apkFile = File(apkDir, "update.apk")

        val headRequest = Request.Builder().url(url).head().build()
        val headResponse = downloadClient.newCall(headRequest).execute()
        val remoteSize = headResponse.header("Content-Length")?.toLongOrNull() ?: -1L

        if (remoteSize > 0 && apkFile.exists() && apkFile.length() == remoteSize) {
            emit(DownloadState.Completed(apkFile))
            return@flow
        }

        val resumeBytes = if (apkFile.exists()) apkFile.length() else 0L
        val request = Request.Builder().url(url).apply {
            if (resumeBytes > 0 && resumeBytes < remoteSize) {
                header("Range", "bytes=$resumeBytes-")
            }
        }.build()
        val response = downloadClient.newCall(request).execute()

        if (!response.isSuccessful && response.code != 206) {
            emit(DownloadState.Failed("下载失败: HTTP ${response.code}"))
            return@flow
        }

        val body = response.body ?: run {
            emit(DownloadState.Failed("响应体为空"))
            return@flow
        }

        val isResume = response.code == 206
        val contentLength = body.contentLength()
        val totalBytes = if (isResume) resumeBytes + contentLength else contentLength

        body.byteStream().use { input ->
            FileOutputStream(apkFile, isResume).use { output ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var downloadedBytes = if (isResume) resumeBytes else 0L

                while (input.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                    downloadedBytes += bytesRead
                    val percent = if (totalBytes > 0) {
                        ((downloadedBytes * 100) / totalBytes).toInt()
                    } else {
                        -1
                    }
                    emit(DownloadState.Progress(percent, downloadedBytes, totalBytes))
                }
            }
        }

        emit(DownloadState.Completed(apkFile))
    }.flowOn(Dispatchers.IO)

    fun installApk(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, file)

        val intent = Intent(Intent.ACTION_VIEW).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(intent)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "未知"
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
            else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
