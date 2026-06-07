package com.xz.wallflip.domain.livewallpaper

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.opengl.Matrix
import android.util.Log
import android.view.Surface
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.domain.livewallpaper.gl.VideoTransformMatrix
import java.io.File

/**
 * GPU 视频壁纸播放器：MediaCodec 硬解 → WallpaperGlThread 的 SurfaceTexture(OES) → GL 渲染。
 *
 * 只负责解码循环 + PTS 时钟同步。EGL/GL 资源由外部 WallpaperGlThread 持有。
 */
class VideoGlPlayer {
    @Volatile private var released = false
    private var thread: Thread? = null

    fun start(
        glThread: WallpaperGlThread,
        videoFile: File,
        targetW: Int,
        targetH: Int,
        transform: WallpaperTransform,
        onCompleted: () -> Unit
    ) {
        released = false
        val t = Thread {
            runPlayback(glThread, videoFile, targetW, targetH, transform, onCompleted)
        }.apply { name = "VideoGlPlayer-Decode" }
        thread = t
        t.start()
    }

    fun release() {
        released = true
        thread?.interrupt()
        try { thread?.join(2000) } catch (_: InterruptedException) {}
        thread = null
    }

    private fun runPlayback(
        glThread: WallpaperGlThread,
        videoFile: File,
        targetW: Int,
        targetH: Int,
        transform: WallpaperTransform,
        onCompleted: () -> Unit
    ) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var frameCount = 0
        val startMs = System.currentTimeMillis()

        try {
            // 解析视频轨道
            extractor.setDataSource(videoFile.absolutePath)
            val videoTrack = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: run {
                Log.w(TAG, "No video track")
                onCompleted()
                return
            }
            extractor.selectTrack(videoTrack)
            val format = extractor.getTrackFormat(videoTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: MediaFormat.MIMETYPE_VIDEO_AVC
            val codedW = format.getInteger(MediaFormat.KEY_WIDTH)
            val codedH = format.getInteger(MediaFormat.KEY_HEIGHT)

            val rotation = readRotation(format, videoFile)
            val rotated90 = rotation == 90 || rotation == 270
            val displayW = if (rotated90) codedH else codedW
            val displayH = if (rotated90) codedW else codedH

            if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                format.setInteger(MediaFormat.KEY_ROTATION, 0)
            }

            Log.i(TAG, "start: mime=$mime coded=${codedW}x${codedH} rotation=$rotation display=${displayW}x${displayH} target=${targetW}x${targetH}")

            // 设置 SurfaceTexture buffer 大小
            glThread.setVideoSize(codedW, codedH)

            // 获取解码输出 Surface
            val inputSurface: Surface = glThread.getVideoInputSurface()
                ?: run {
                    Log.e(TAG, "Video input surface not available")
                    onCompleted()
                    return
                }

            // 计算 MVP + 纹理旋转矩阵（一次性，整个视频不变）
            val mvp = VideoTransformMatrix.build(displayW, displayH, targetW, targetH, transform)
            val texRotMatrix = FloatArray(16)
            Matrix.setIdentityM(texRotMatrix, 0)
            if (rotation != 0) {
                Matrix.translateM(texRotMatrix, 0, 0.5f, 0.5f, 0f)
                Matrix.rotateM(texRotMatrix, 0, -rotation.toFloat(), 0f, 0f, 1f)
                Matrix.translateM(texRotMatrix, 0, -0.5f, -0.5f, 0f)
            }
            val brightness = transform.brightness.coerceIn(-0.5f, 0.5f)

            // 配置解码器
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, inputSurface, null, 0)
            codec.start()

            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var playbackStartMs = 0L
            var firstPtsUs = 0L

            while (!outputDone && !released && !Thread.currentThread().isInterrupted) {
                // 喂输入
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                // 取输出
                val outIdx = codec.dequeueOutputBuffer(bufInfo, 5000)
                when {
                    outIdx >= 0 -> {
                        val ptsUs = bufInfo.presentationTimeUs
                        val isEos = (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        val doRender = bufInfo.size > 0 && !isEos

                        if (doRender && ptsUs >= 0) {
                            val nowMs = System.currentTimeMillis()
                            if (playbackStartMs == 0L) {
                                playbackStartMs = nowMs
                                firstPtsUs = ptsUs
                            }
                            val scheduledMs = playbackStartMs + (ptsUs - firstPtsUs) / 1000L
                            val sleepMs = scheduledMs - nowMs
                            if (sleepMs > 0) Thread.sleep(sleepMs)
                        }

                        // render=true 把帧送到 SurfaceTexture
                        codec.releaseOutputBuffer(outIdx, doRender)

                        if (doRender) {
                            // 等待 SurfaceTexture 的 onFrameAvailable
                            if (glThread.awaitVideoFrame()) {
                                // 在 GL 线程更新纹理并绘制
                                glThread.postAndWait {
                                    val stMatrix = glThread.updateTexImage()
                                    if (stMatrix != null) {
                                        glThread.drawVideoFrame(stMatrix, texRotMatrix, mvp, brightness)
                                    }
                                }
                                frameCount++
                            }
                        }

                        if (isEos) outputDone = true
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        Log.d(TAG, "output format changed: ${codec.outputFormat}")
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {}
                }
            }

            val elapsedMs = System.currentTimeMillis() - startMs
            Log.i(TAG, "finished frames=$frameCount elapsed=${elapsedMs}ms released=$released")

            if (outputDone && !released) {
                onCompleted()
            }
        } catch (e: InterruptedException) {
            Log.d(TAG, "interrupted (release)")
        } catch (e: Exception) {
            Log.e(TAG, "playback error", e)
            if (!released) onCompleted()
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
            Log.d(TAG, "cleanup done")
        }
    }

    private fun readRotation(format: MediaFormat, videoFile: File): Int {
        try {
            if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                return format.getInteger(MediaFormat.KEY_ROTATION)
            }
        } catch (_: Exception) {}
        return try {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(videoFile.absolutePath)
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            }
        } catch (_: Exception) { 0 }
    }

    companion object {
        private const val TAG = "VideoGlPlayer"
    }
}
