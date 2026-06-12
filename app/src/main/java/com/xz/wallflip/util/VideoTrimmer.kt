package com.xz.wallflip.util

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

object VideoTrimmer {
    private const val TAG = "VideoTrimmer"

    fun getDurationMs(context: Context, uri: Uri): Long {
        return try {
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: -1L
            }
        } catch (e: Exception) {
            Log.e(TAG, "getDurationMs failed", e)
            -1L
        }
    }

    suspend fun trim(
        context: Context,
        uri: Uri,
        outputFile: File,
        trimDurationMs: Long = 3000L,
        onProgress: (Float) -> Unit = {},
        cancellationCheck: () -> Boolean = { false }
    ): Boolean = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, uri, null)

            val trackCount = extractor.trackCount
            val muxerTrackIndices = mutableMapOf<Int, Int>()
            var outputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4

            muxer = MediaMuxer(outputFile.absolutePath, outputFormat)

            // 读取原视频 rotation 并写入输出文件（MediaMuxer 不自动继承 rotation metadata）
            val rotation = try {
                MediaMetadataRetriever().use { r ->
                    r.setDataSource(context, uri)
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                }
            } catch (_: Exception) { 0 }
            if (rotation != 0) {
                muxer.setOrientationHint(rotation)
            }

            // 添加所有轨道到 muxer
            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                // 只保留视频和音频轨道
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    val muxerTrack = muxer.addTrack(format)
                    muxerTrackIndices[i] = muxerTrack
                }
            }

            muxer.start()

            val trimDurationUs = trimDurationMs * 1000L
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val bufferInfo = android.media.MediaCodec.BufferInfo()

            // 逐轨道写入
            for ((extractorTrack, muxerTrack) in muxerTrackIndices) {
                extractor.selectTrack(extractorTrack)
                extractor.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                while (isActive && !cancellationCheck()) {
                    bufferInfo.offset = 0
                    bufferInfo.size = extractor.readSampleData(buffer, 0)
                    if (bufferInfo.size < 0) break

                    val sampleTimeUs = extractor.sampleTime
                    if (sampleTimeUs > trimDurationUs) break

                    bufferInfo.presentationTimeUs = sampleTimeUs
                    bufferInfo.flags = extractor.sampleFlags

                    muxer.writeSampleData(muxerTrack, buffer, bufferInfo)

                    val progress = (sampleTimeUs.toFloat() / trimDurationUs).coerceIn(0f, 1f)
                    onProgress(progress * (1f / muxerTrackIndices.size) + extractorTrack.toFloat() / muxerTrackIndices.size)

                    extractor.advance()
                }

                extractor.unselectTrack(extractorTrack)
            }

            if (cancellationCheck() || !isActive) {
                outputFile.delete()
                return@withContext false
            }

            onProgress(1f)
            true
        } catch (e: Exception) {
            Log.e(TAG, "trim failed", e)
            outputFile.delete()
            false
        } finally {
            try { muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
            extractor.release()
        }
    }
}
