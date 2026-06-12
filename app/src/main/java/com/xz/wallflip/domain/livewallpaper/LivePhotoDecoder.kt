package com.xz.wallflip.domain.livewallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

object LivePhotoDecoder {
    private const val TAG = "LivePhotoDecoder"

    private const val FADE_OUT_DURATION_MS = 600L
    private const val MAX_FRAMES = 90

    data class DecodeResult(val frameCount: Int, val durationMs: Long, val lastFrame: Bitmap? = null)

    suspend fun play(
        videoFile: File,
        targetWidth: Int,
        targetHeight: Int,
        rotationDegrees: Int = 0,
        fadeOut: Boolean = true,
        maxFrames: Int = MAX_FRAMES,
        drawFrame: suspend (Bitmap, Float) -> Unit,
        onCompleted: (lastFrame: Bitmap?) -> Unit
    ): DecodeResult = withContext(Dispatchers.IO) {
        var frameCount = 0
        val startTime = System.currentTimeMillis()
        var fadeStartTime = 0L
        var lastDecodedFrame: Bitmap? = null

        try {
            val extractor = MediaExtractor()
            extractor.setDataSource(videoFile.absolutePath)

            val videoTrackIndex = findVideoTrack(extractor)
            if (videoTrackIndex < 0) {
                Log.w(TAG, "No video track found")
                extractor.release()
                onCompleted(null)
                return@withContext DecodeResult(0, 0)
            }

            extractor.selectTrack(videoTrackIndex)
            val format = extractor.getTrackFormat(videoTrackIndex)
            val width = format.getInteger(MediaFormat.KEY_WIDTH)
            val height = format.getInteger(MediaFormat.KEY_HEIGHT)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: MediaFormat.MIMETYPE_VIDEO_AVC
            var durationUs = format.getLong(MediaFormat.KEY_DURATION).takeIf { it > 0 } ?: 0L

            // Read rotation from track metadata; fall back to caller-supplied value
            val metaRotation = try {
                if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else rotationDegrees
            } catch (_: Exception) { rotationDegrees }
            val effectiveRotation = metaRotation

            Log.d(TAG, "Video: ${width}x${height}, mime=$mime, duration=${durationUs / 1000}ms, rotation=$effectiveRotation")

            // Request flexible YUV so getOutputImage() returns a readable YUV_420_888 Image
            // instead of an opaque hardware buffer (COLOR_FormatSurface) that crashes on CPU read.
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val outputWidth = if (effectiveRotation == 90 || effectiveRotation == 270) height else width
            val outputHeight = if (effectiveRotation == 90 || effectiveRotation == 270) width else height

            // Pre-allocate two reusable output Bitmaps (outputWidth × outputHeight, post-rotation).
            val bitmapPool = Array(2) { Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888) }
            var poolIndex = 0

            // Pre-allocate ARGB buffer and, for rotation, a pre-rotation staging Bitmap.
            val argbBuffer = IntArray(width * height)
            val stagingBitmap = if (effectiveRotation != 0) {
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            } else null
            val rotationMatrix = if (effectiveRotation != 0) {
                Matrix().apply { postRotate(effectiveRotation.toFloat()) }
            } else null

            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            // Wall-clock anchor for PTS-based timing
            var playbackStartWallMs = 0L
            var playbackStartPtsUs = 0L

            try {
                while (!outputDone && frameCount < maxFrames) {
                    if (!inputDone) {
                        val inputIndex = codec.dequeueInputBuffer(5000)
                        if (inputIndex >= 0) {
                            val inputBuf = codec.getInputBuffer(inputIndex) ?: continue
                            val sampleSize = extractor.readSampleData(inputBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outputIndex = codec.dequeueOutputBuffer(bufInfo, 5000)
                    when {
                        outputIndex >= 0 -> {
                            val ptsUs = bufInfo.presentationTimeUs
                            val isEndOfStream = (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0

                            if (durationUs <= 0L) durationUs = ptsUs

                            if (bufInfo.size > 0 && !isEndOfStream) {
                                val image = codec.getOutputImage(outputIndex)
                                val target = bitmapPool[poolIndex % 2]
                                poolIndex++
                                val frame = if (image != null) {
                                    try {
                                        yuvToArgb(image, width, height, argbBuffer)
                                        if (stagingBitmap != null && rotationMatrix != null) {
                                            stagingBitmap.setPixels(argbBuffer, 0, width, 0, 0, width, height)
                                            val canvas = Canvas(target)
                                            canvas.drawBitmap(stagingBitmap, rotationMatrix, null)
                                        } else {
                                            target.setPixels(argbBuffer, 0, width, 0, 0, width, height)
                                        }
                                        target
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Frame conversion failed", e)
                                        null
                                    } finally {
                                        image.close()
                                    }
                                } else null

                                codec.releaseOutputBuffer(outputIndex, false)

                                if (frame != null) {
                                    lastDecodedFrame = frame
                                    val remainingUs = durationUs - ptsUs
                                    val isFadeOut = fadeOut && remainingUs <= (FADE_OUT_DURATION_MS * 1000L)

                                    if (isFadeOut && fadeStartTime == 0L) {
                                        fadeStartTime = System.currentTimeMillis()
                                    }

                                    val alpha = if (isFadeOut && fadeStartTime > 0L) {
                                        val fadeElapsed = System.currentTimeMillis() - fadeStartTime
                                        val fadeProgress = (fadeElapsed.toFloat() / FADE_OUT_DURATION_MS).coerceIn(0f, 1f)
                                        (1.0f - fadeProgress).coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    }

                                    // PTS-based timing: anchor wall clock to first frame's PTS,
                                    // then sleep until the current frame's scheduled display time.
                                    val nowMs = System.currentTimeMillis()
                                    if (playbackStartWallMs == 0L) {
                                        playbackStartWallMs = nowMs
                                        playbackStartPtsUs = ptsUs
                                    }
                                    val scheduledMs = playbackStartWallMs + (ptsUs - playbackStartPtsUs) / 1000L
                                    val sleepMs = (scheduledMs - nowMs).coerceAtLeast(0L)
                                    if (sleepMs > 0) delay(sleepMs)

                                    drawFrame(frame, alpha)
                                    frameCount++
                                }
                            } else {
                                codec.releaseOutputBuffer(outputIndex, false)
                            }

                            if (isEndOfStream) {
                                outputDone = true
                            }
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            Log.d(TAG, "Output format changed: ${codec.outputFormat}")
                        }
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            delay(1)
                        }
                    }
                }
            } finally {
                try { codec.stop() } catch (_: Exception) {}
                codec.release()
                extractor.release()
                stagingBitmap?.recycle()
                // Copy last frame before recycling pool so callers can safely use it after play() returns.
                lastDecodedFrame = lastDecodedFrame?.let { Bitmap.createBitmap(it) }
                bitmapPool.forEach { it.recycle() }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "play: Decode error", e)
        }

        onCompleted(lastDecodedFrame)
        return@withContext DecodeResult(frameCount, System.currentTimeMillis() - startTime, lastDecodedFrame)
    }

    private fun findVideoTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/")) {
                return i
            }
        }
        return -1
    }

    /**
     * Direct YUV_420_888 → ARGB conversion with integer BT.601 math.
     * Handles arbitrary rowStride and pixelStride — no JPEG roundtrip.
     */
    private fun yuvToArgb(image: android.media.Image, width: Int, height: Int, out: IntArray) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val uvRowStride = uPlane.rowStride
        val uvPixelStride = uPlane.pixelStride

        var outIdx = 0
        for (j in 0 until height) {
            val uvRow = j / 2
            for (i in 0 until width) {
                val yIdx = j * yRowStride + i
                val uvIdx = uvRow * uvRowStride + (i / 2) * uvPixelStride

                // BT.601 limited range, integer approximation (shift 10 = ×1024)
                val y = (yBuf.get(yIdx).toInt() and 0xFF) - 16
                val u = (uBuf.get(uvIdx).toInt() and 0xFF) - 128
                val v = (vBuf.get(uvIdx).toInt() and 0xFF) - 128

                val y1192 = 1192 * y
                val r = ((y1192 + 1634 * v) shr 10).coerceIn(0, 255)
                val g = ((y1192 - 400 * u - 833 * v) shr 10).coerceIn(0, 255)
                val b = ((y1192 + 2066 * u) shr 10).coerceIn(0, 255)

                out[outIdx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }
}
