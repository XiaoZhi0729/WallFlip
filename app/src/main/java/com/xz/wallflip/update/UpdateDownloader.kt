package com.xz.wallflip.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.xz.wallflip.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private const val DOWNLOAD_CHANNEL_ID = "update_download"
    private const val DOWNLOAD_NOTIFICATION_ID = 2001

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private fun createDownloadChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                "更新下载",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "显示更新包下载进度"
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun downloadApk(context: Context, url: String): Flow<DownloadState> = flow {
        emit(DownloadState.Progress(0, 0, 0))

        val appContext = context.applicationContext
        createDownloadChannel(appContext)
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val pendingIntent = PendingIntent.getActivity(
            appContext, 0,
            appContext.packageManager.getLaunchIntentForPackage(appContext.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun notify(progress: Int, title: String, text: String) {
            val notification = NotificationCompat.Builder(appContext, DOWNLOAD_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setProgress(100, progress, false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            nm.notify(DOWNLOAD_NOTIFICATION_ID, notification)
        }

        notify(0, "准备下载", "正在连接...")

        try {
            val apkDir = File(context.cacheDir, "apk")
            if (!apkDir.exists()) apkDir.mkdirs()
            val apkFile = File(apkDir, "update.apk")

            val headRequest = Request.Builder().url(url).head().build()
            val headResponse = downloadClient.newCall(headRequest).execute()
            val remoteSize = headResponse.header("Content-Length")?.toLongOrNull() ?: -1L

            if (remoteSize > 0 && apkFile.exists() && apkFile.length() == remoteSize) {
                notify(100, "下载完成", "已存在完整安装包")
                delay(300)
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
                notify(0, "下载失败", "HTTP ${response.code}")
                nm.cancel(DOWNLOAD_NOTIFICATION_ID)
                emit(DownloadState.Failed("下载失败: HTTP ${response.code}"))
                return@flow
            }

            val body = response.body ?: run {
                notify(0, "下载失败", "响应体为空")
                nm.cancel(DOWNLOAD_NOTIFICATION_ID)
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
                    var lastNotifiedPercent = -1

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val percent = if (totalBytes > 0) {
                            ((downloadedBytes * 100) / totalBytes).toInt()
                        } else {
                            -1
                        }
                        emit(DownloadState.Progress(percent, downloadedBytes, totalBytes))

                        if (percent != lastNotifiedPercent && percent in 0..100) {
                            lastNotifiedPercent = percent
                            notify(percent, "下载中 $percent%", "${formatBytes(downloadedBytes)} / ${formatBytes(totalBytes)}")
                        }
                    }
                }
            }

            notify(100, "下载完成", "即将安装")
            delay(300)
            emit(DownloadState.Completed(apkFile))
        } catch (e: Exception) {
            notify(0, "下载失败", e.message ?: "未知错误")
            emit(DownloadState.Failed("下载失败: ${e.message}"))
        } finally {
            nm.cancel(DOWNLOAD_NOTIFICATION_ID)
        }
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
