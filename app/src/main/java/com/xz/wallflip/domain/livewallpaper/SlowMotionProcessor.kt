package com.xz.wallflip.domain.livewallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.util.Log
import android.view.Surface
import com.xz.wallflip.data.model.SlowMotionMode
import com.xz.wallflip.domain.livewallpaper.gl.EglCore
import com.xz.wallflip.domain.livewallpaper.gl.GlBlendRenderer
import com.xz.wallflip.domain.livewallpaper.gl.GlFbo
import com.xz.wallflip.domain.livewallpaper.rife.GlTextureUploader
import com.xz.wallflip.domain.livewallpaper.rife.RifeInterpolator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

object SlowMotionProcessor {
    private const val TAG = "SlowMotionProcessor"

    // 减速输出时长（慢放段在成片里占据的时长）
    private const val SLOW_OUTPUT_DURATION_US = 2_500_000L
    // 慢放段消耗的源素材时长（取源视频最后这一段拉伸成 SLOW_OUTPUT_DURATION_US 播放）
    private const val SLOW_SOURCE_SPAN_US = 500_000L
    // 慢放区固定输出节拍间隔（30fps）
    private const val OUTPUT_TICK_US = 33_333L
    // 编码器输出封顶：长边 ≤ 此值
    private const val MAX_OUTPUT_LONG_EDGE = 1920

    /** 输出分辨率封顶：长边 ≤ MAX_OUTPUT_LONG_EDGE，保持宽高比，且宽高均为偶数（H.264 要求）。 */
    private fun capDimensions(w: Int, h: Int): Pair<Int, Int> {
        val longEdge = maxOf(w, h)
        if (longEdge <= MAX_OUTPUT_LONG_EDGE) return w to h
        val scale = MAX_OUTPUT_LONG_EDGE.toDouble() / longEdge
        val outW = (w * scale).toInt() and 1.inv()
        val outH = (h * scale).toInt() and 1.inv()
        return outW.coerceAtLeast(2) to outH.coerceAtLeast(2)
    }

    /**
     * 线性混合两张等尺寸 Bitmap 写入 dst：dst = lo*(1-phase) + hi*phase。
     * 用于慢放尾段（两帧近乎静止）替代 RIFE 光流——phase→1 时精确收敛到 hi，
     * 与定格帧无缝衔接，避免光流在端点相位产生形变伪影导致的"闪现"。
     */
    private fun blendBitmaps(lo: Bitmap, hi: Bitmap, phase: Float, dst: Bitmap) {
        val w = dst.width
        val h = dst.height
        val n = w * h
        val pLo = IntArray(n)
        val pHi = IntArray(n)
        val out = IntArray(n)
        lo.getPixels(pLo, 0, w, 0, 0, w, h)
        hi.getPixels(pHi, 0, w, 0, 0, w, h)
        val a = (phase.coerceIn(0f, 1f) * 256f).toInt()
        val ia = 256 - a
        for (i in 0 until n) {
            val c0 = pLo[i]
            val c1 = pHi[i]
            val r = ((c0 ushr 16 and 0xFF) * ia + (c1 ushr 16 and 0xFF) * a) shr 8
            val g = ((c0 ushr 8 and 0xFF) * ia + (c1 ushr 8 and 0xFF) * a) shr 8
            val b = ((c0 and 0xFF) * ia + (c1 and 0xFF) * a) shr 8
            out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        dst.setPixels(out, 0, w, 0, 0, w, h)
    }

    /**
     * 给定慢放区输出刻度 outPts，求其对应的源时刻。
     *
     * 位移曲线 f(g) = 1 - (1-g)³（g 为慢放输出进度 0→1）。
     * 速度曲线 f'(g) = 3(1-g)²，单调减速、终点"双零"贴停（quintic ease-out 的三次形态）：
     *   - f'(g) ≥ 0 全程单调，源时间不回放；
     *   - f'(1)=0 且 f''(1)=0，终点速度与加速度都归零，最后绵绵贴到静止，消除"卡一下"；
     *   - f'(0)=3，配源 0.5s / 输出 2.5s 的比例，入口约 0.6x（A 方案：放弃严格 1x 换单调贴停）；
     *   - f(1)=1，慢放最后一帧落在源视频最后一帧，定格帧 = 滑行尾帧。
     */
    private fun invMapToSrc(outPts: Long, slowStartUs: Long, srcConsumedUs: Long): Long {
        val g = ((outPts - slowStartUs).toDouble() / SLOW_OUTPUT_DURATION_US).coerceIn(0.0, 1.0)
        val omg = 1.0 - g
        val f = 1.0 - omg * omg * omg
        return slowStartUs + (f * srcConsumedUs).toLong()
    }

    suspend fun process(
        context: Context,
        srcFile: File,
        outFile: File,
        mode: SlowMotionMode,
        onProgress: (Float) -> Unit = {},
        cancellationCheck: () -> Boolean = { false }
    ): Boolean = withContext(Dispatchers.Default) {
        when (mode) {
            SlowMotionMode.OPTICAL_FLOW -> {
                val ok = processOpticalFlow(context, srcFile, outFile, onProgress, cancellationCheck)
                if (!ok) Log.w(TAG, "OPTICAL_FLOW failed")
                ok
            }
        }
    }

    private fun processOpticalFlow(
        context: Context,
        srcFile: File,
        outFile: File,
        onProgress: (Float) -> Unit,
        cancellationCheck: () -> Boolean
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var eglCore: EglCore? = null
        var uploader: GlTextureUploader? = null
        var renderer: GlBlendRenderer? = null
        var decoderSurface: Surface? = null
        var surfaceTexture: SurfaceTexture? = null
        var rife: RifeInterpolator? = null
        var prevBitmap: Bitmap? = null
        var outBitmap: Bitmap? = null
        val slowFrames = ArrayList<Pair<Long, Bitmap>>()

        try {
            // --- 初始化 RIFE（Vulkan GPU 推理）；失败则返回 false，导入中断 ---
            rife = RifeInterpolator(context)
            if (!rife.init(useGpu = true)) {
                Log.e(TAG, "RIFE init failed")
                return false
            }

            extractor.setDataSource(srcFile.absolutePath)
            val videoTrack = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("video/") == true
            } ?: run {
                Log.e(TAG, "No video track in $srcFile")
                return false
            }
            extractor.selectTrack(videoTrack)
            val srcFormat = extractor.getTrackFormat(videoTrack)
            val mime = srcFormat.getString(MediaFormat.KEY_MIME) ?: MediaFormat.MIMETYPE_VIDEO_AVC
            val codedW = srcFormat.getInteger(MediaFormat.KEY_WIDTH)
            val codedH = srcFormat.getInteger(MediaFormat.KEY_HEIGHT)
            val (outW, outH) = capDimensions(codedW, codedH)

            val rotation = readRotation(srcFormat, srcFile)
            if (srcFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                srcFormat.setInteger(MediaFormat.KEY_ROTATION, 0)
            }

            val durationUs = srcFormat.getLong(MediaFormat.KEY_DURATION)
            val estimatedFrameRate = if (srcFormat.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                srcFormat.getInteger(MediaFormat.KEY_FRAME_RATE)
            } else 30
            val estimatedTotalFrames = (durationUs * estimatedFrameRate / 1_000_000L).toInt().coerceAtLeast(1)

            val srcConsumedUs = SLOW_SOURCE_SPAN_US
            val slowStartUs = (durationUs - srcConsumedUs).coerceAtLeast(0L)

            // --- 编码器 ---
            val bitRate = (outW * outH * 30 * 0.15).toInt().coerceIn(4_000_000, 20_000_000)
            val encFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val encoderInputSurface = encoder.createInputSurface()
            encoder.start()

            // --- EGL + GL ---
            eglCore = EglCore(encoderInputSurface, recordable = true)
            uploader = GlTextureUploader().also { it.setup() }
            renderer = GlBlendRenderer().also { it.setup() }

            val oesTexIds = IntArray(1)
            GLES20.glGenTextures(1, oesTexIds, 0)
            val oesTexId = oesTexIds[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

            surfaceTexture = SurfaceTexture(oesTexId)
            surfaceTexture.setDefaultBufferSize(codedW, codedH)
            val frameAvailable = AtomicBoolean(false)
            surfaceTexture.setOnFrameAvailableListener { frameAvailable.set(true) }
            decoderSurface = Surface(surfaceTexture)

            // --- 解码器 ---
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(srcFormat, decoderSurface, null, 0)
            decoder.start()

            // --- Muxer ---
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotation != 0) muxer.setOrientationHint(rotation)
            var muxerTrack = -1
            var muxerStarted = false

            GLES20.glViewport(0, 0, outW, outH)
            val stMatrix = FloatArray(16)

            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var decodedFrames = 0
            var ptsA = -1L
            var lastEmittedPtsUs = -1L

            val pixelBuf = ByteBuffer.allocateDirect(outW * outH * 4).order(ByteOrder.nativeOrder())
            outBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)

            val enc = encoder
            val mux = muxer
            val drainInfo = MediaCodec.BufferInfo()
            fun drainEncoder() {
                while (true) {
                    val encIdx = enc.dequeueOutputBuffer(drainInfo, 2000)
                    if (encIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            muxerTrack = mux.addTrack(enc.outputFormat)
                            mux.start()
                            muxerStarted = true
                        }
                        continue
                    }
                    if (encIdx < 0) continue
                    if (drainInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        enc.releaseOutputBuffer(encIdx, false)
                        continue
                    }
                    val encBuf = enc.getOutputBuffer(encIdx) ?: continue
                    if (drainInfo.size > 0 && muxerStarted) {
                        mux.writeSampleData(muxerTrack, encBuf, drainInfo)
                    }
                    enc.releaseOutputBuffer(encIdx, false)
                    if (drainInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }

            fun emitFrame(outPtsUs: Long, drawAction: () -> Unit) {
                val safePts = if (outPtsUs <= lastEmittedPtsUs) lastEmittedPtsUs + 1 else outPtsUs
                lastEmittedPtsUs = safePts
                GLES20.glViewport(0, 0, outW, outH)
                drawAction()
                eglCore!!.setPresentationTime(safePts * 1000L)
                eglCore!!.swapBuffers()
                drainEncoder()
            }

            // 把当前 OES 帧绘到编码器面，再从 framebuffer 读回 Bitmap（RIFE 输入需要 CPU 像素）
            fun readOesToBitmap(): Bitmap {
                GLES20.glViewport(0, 0, outW, outH)
                renderer!!.drawOes(oesTexId, stMatrix)
                pixelBuf.position(0)
                GLES20.glReadPixels(0, 0, outW, outH, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixelBuf)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                pixelBuf.position(0)
                bmp.copyPixelsFromBuffer(pixelBuf)
                return bmp
            }

            while (!outputDone && !cancellationCheck()) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val size = extractor.readSampleData(buf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(bufInfo, 10_000)
                when {
                    outIdx >= 0 -> {
                        val isEos = (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        val render = bufInfo.size > 0 && !isEos

                        if (render) {
                            decoder.releaseOutputBuffer(outIdx, true)
                            awaitFrame(frameAvailable)
                            surfaceTexture.updateTexImage()
                            surfaceTexture.getTransformMatrix(stMatrix)

                            val srcPts = bufInfo.presentationTimeUs

                            if (srcPts < slowStartUs) {
                                // 正常区：OES passthrough
                                emitFrame(srcPts) { renderer!!.drawOes(oesTexId, stMatrix) }
                                ptsA = srcPts
                            } else {
                                // 慢放区：只缓存源帧为关键帧，解码完成后统一用曲线驱动输出
                                slowFrames.add(srcPts to readOesToBitmap())
                            }

                            decodedFrames++
                            // 解码缓存是快阶段，只占进度前 15%；慢的 RIFE 阶段占后 85%
                            onProgress(0.15f * (decodedFrames.toFloat() / estimatedTotalFrames.coerceAtLeast(1)))
                        } else {
                            decoder.releaseOutputBuffer(outIdx, false)
                        }

                        if (isEos) outputDone = true
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {}
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {}
                }
            }

            if (cancellationCheck()) {
                outFile.delete()
                return false
            }

            // === iOS 抽帧光流：用减速曲线完整驱动慢放区输出 ===
            // 关键帧已全部缓存在 slowFrames。遍历每个输出 tick，用曲线算源时刻，
            // 从关键帧里取夹住它的两帧按相位 RIFE 插值；终点 bit-exact 落在最后一帧。
            if (slowFrames.isNotEmpty()) {
                val firstKeyPts = slowFrames.first().first
                val lastKeyPts = slowFrames.last().first
                val keySpan = (lastKeyPts - firstKeyPts).coerceAtLeast(1L)

                // RIFE 是整个流程最耗时的阶段，进度占 0.15→1.0；逐 tick 上报使进度条平滑推进
                val totalTicks = (SLOW_OUTPUT_DURATION_US / OUTPUT_TICK_US + 1).toInt().coerceAtLeast(1)
                var tick = 0
                while (true) {
                    val outPts = slowStartUs + tick * OUTPUT_TICK_US
                    if (outPts - slowStartUs > SLOW_OUTPUT_DURATION_US) break

                    // 曲线 f(g)∈[0,1] → 慢放区内的源进度 → 实际源时刻
                    val g = ((outPts - slowStartUs).toDouble() / SLOW_OUTPUT_DURATION_US).coerceIn(0.0, 1.0)
                    val f = 1.0 - (1.0 - g) * (1.0 - g) * (1.0 - g)
                    val srcTarget = firstKeyPts + (f * keySpan).toLong()

                    // 找夹住 srcTarget 的两个关键帧 [idx, idx+1]
                    var idx = 0
                    while (idx < slowFrames.size - 1 && slowFrames[idx + 1].first <= srcTarget) idx++
                    val (ptsLo, bmpLo) = slowFrames[idx]
                    val hi = (idx + 1).coerceAtMost(slowFrames.size - 1)
                    val (ptsHi, bmpHi) = slowFrames[hi]

                    if (hi == idx) {
                        // 已到最后一帧：bit-exact 定格帧，无合成
                        emitFrame(outPts) { uploader!!.draw(bmpLo, outW, outH) }
                    } else {
                        val pairSpan = (ptsHi - ptsLo).coerceAtLeast(1L)
                        val phase = ((srcTarget - ptsLo).toDouble() / pairSpan).toFloat().coerceIn(0f, 1f)
                        // 最后一对关键帧：尾段长时间停留于此，逐步逼近端点。
                        // 若在 phase 阈值处从"RIFE 合成帧"切到"纯源帧"，两者来源不同
                        // （RIFE 端点 warp 有几像素位移误差 vs 源真帧位置），会"位置跳一下"。
                        // 故端点也走 RIFE 同一管线，phase 钳到 [0.02,0.98] 防止 RIFE 在
                        // timestep=0/1 处内部直接返回纯源帧 —— 使尾段与定格帧同源、位置连续。
                        val isLastPair = hi == slowFrames.size - 1
                        if (!isLastPair && phase < 0.01f) {
                            emitFrame(outPts) { uploader!!.draw(bmpLo, outW, outH) }
                        } else if (!isLastPair && phase > 0.99f) {
                            emitFrame(outPts) { uploader!!.draw(bmpHi, outW, outH) }
                        } else {
                            val rifePhase = if (isLastPair) phase.coerceIn(0.02f, 0.98f) else phase
                            val ok = rife.interpolate(bmpLo, bmpHi, rifePhase, outBitmap!!)
                            if (ok) {
                                emitFrame(outPts) { uploader!!.draw(outBitmap!!, outW, outH) }
                            } else {
                                emitFrame(outPts) { uploader!!.draw(bmpHi, outW, outH) }
                            }
                        }
                    }
                    tick++
                    onProgress(0.15f + 0.85f * (tick.toFloat() / totalTicks).coerceIn(0f, 1f))
                }
            }

            encoder.signalEndOfInputStream()
            val info = MediaCodec.BufferInfo()
            var drainCount = 0
            while (drainCount < 100) {
                val encIdx = encoder.dequeueOutputBuffer(info, 10_000)
                if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        muxerTrack = muxer!!.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    continue
                }
                if (encIdx < 0) { drainCount++; continue }
                val encBuf = encoder.getOutputBuffer(encIdx) ?: run {
                    encoder.releaseOutputBuffer(encIdx, false); continue
                }
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                    encoder.releaseOutputBuffer(encIdx, false); continue
                }
                if (info.size > 0 && muxerStarted) {
                    muxer!!.writeSampleData(muxerTrack, encBuf, info)
                }
                val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                encoder.releaseOutputBuffer(encIdx, false)
                if (eos) break
                drainCount++
            }

            onProgress(1f)
            Log.i(TAG, "OPTICAL_FLOW done: frames=$decodedFrames out=${outFile.name}")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "OPTICAL_FLOW failed", e)
            outFile.delete()
            return false
        } finally {
            try { decoder?.stop() } catch (_: Exception) {}
            try { decoder?.release() } catch (_: Exception) {}
            try { encoder?.stop() } catch (_: Exception) {}
            try { encoder?.release() } catch (_: Exception) {}
            try { if (muxer != null) muxer.stop() } catch (_: Exception) {}
            try { if (muxer != null) muxer.release() } catch (_: Exception) {}
            renderer?.release()
            uploader?.release()
            decoderSurface?.release()
            surfaceTexture?.release()
            eglCore?.release()
            rife?.release()
            prevBitmap?.recycle()
            outBitmap?.recycle()
            slowFrames.forEach { it.second.recycle() }
        }
    }

    private fun processBlend(
        srcFile: File,
        outFile: File,
        onProgress: (Float) -> Unit,
        cancellationCheck: () -> Boolean
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var eglCore: EglCore? = null
        var renderer: GlBlendRenderer? = null
        var fbo: GlFbo? = null
        var decoderSurface: Surface? = null
        var surfaceTexture: SurfaceTexture? = null

        try {
            extractor.setDataSource(srcFile.absolutePath)
            val videoTrack = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("video/") == true
            } ?: run {
                Log.e(TAG, "No video track in $srcFile")
                return false
            }
            extractor.selectTrack(videoTrack)
            val srcFormat = extractor.getTrackFormat(videoTrack)
            val mime = srcFormat.getString(MediaFormat.KEY_MIME) ?: MediaFormat.MIMETYPE_VIDEO_AVC
            val codedW = srcFormat.getInteger(MediaFormat.KEY_WIDTH)
            val codedH = srcFormat.getInteger(MediaFormat.KEY_HEIGHT)
            // 编码器/FBO/viewport 用封顶后的尺寸；解码器仍按源分辨率，GL 绘制时降采样
            val (outW, outH) = capDimensions(codedW, codedH)

            val rotation = readRotation(srcFormat, srcFile)
            if (srcFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                srcFormat.setInteger(MediaFormat.KEY_ROTATION, 0)
            }

            val durationUs = srcFormat.getLong(MediaFormat.KEY_DURATION)
            val estimatedFrameRate = if (srcFormat.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                srcFormat.getInteger(MediaFormat.KEY_FRAME_RATE)
            } else 30
            val estimatedTotalFrames = (durationUs * estimatedFrameRate / 1_000_000L).toInt().coerceAtLeast(1)

            val srcConsumedUs = SLOW_SOURCE_SPAN_US
            val slowStartUs = (durationUs - srcConsumedUs).coerceAtLeast(0L)

            // --- 编码器 ---
            val bitRate = (outW * outH * 30 * 0.15).toInt().coerceIn(4_000_000, 20_000_000)
            val encFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val encoderInputSurface = encoder.createInputSurface()
            encoder.start()

            // --- EGL on encoder surface ---
            eglCore = EglCore(encoderInputSurface, recordable = true)

            // --- GL setup ---
            renderer = GlBlendRenderer().also { it.setup() }
            fbo = GlFbo().also { it.create(outW, outH) }

            val oesTexIds = IntArray(1)
            GLES20.glGenTextures(1, oesTexIds, 0)
            val oesTexId = oesTexIds[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

            surfaceTexture = SurfaceTexture(oesTexId)
            surfaceTexture.setDefaultBufferSize(codedW, codedH)
            val frameAvailable = AtomicBoolean(false)
            surfaceTexture.setOnFrameAvailableListener { frameAvailable.set(true) }
            decoderSurface = Surface(surfaceTexture)

            // --- 解码器 ---
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(srcFormat, decoderSurface, null, 0)
            decoder.start()

            // --- Muxer ---
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotation != 0) muxer.setOrientationHint(rotation)
            var muxerTrack = -1
            var muxerStarted = false

            GLES20.glViewport(0, 0, outW, outH)
            val stMatrix = FloatArray(16)

            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var decodedFrames = 0
            var ptsA = -1L
            var nextTickIdx = 0
            var lastEmittedPtsUs = -1L

            val enc = encoder
            val mux = muxer
            val drainInfo = MediaCodec.BufferInfo()
            fun drainEncoder() {
                while (true) {
                    val encIdx = enc.dequeueOutputBuffer(drainInfo, 2000)
                    if (encIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            muxerTrack = mux.addTrack(enc.outputFormat)
                            mux.start()
                            muxerStarted = true
                        }
                        continue
                    }
                    if (encIdx < 0) continue
                    // codec-config（SPS/PPS）已随 outputFormat 交给 muxer，勿当普通帧再写一次
                    if (drainInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                        enc.releaseOutputBuffer(encIdx, false)
                        continue
                    }
                    val encBuf = enc.getOutputBuffer(encIdx) ?: continue
                    if (drainInfo.size > 0 && muxerStarted) {
                        mux.writeSampleData(muxerTrack, encBuf, drainInfo)
                    }
                    enc.releaseOutputBuffer(encIdx, false)
                    if (drainInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }

            // 渲染一帧到编码器面：drawAction 在已绑定窗口面的前提下绘制，随后设 PTS + swap + drain。
            // PTS 严格递增保护：曲线尾部斜率趋零时相邻帧可能映射到相同 PTS，编码器/Muxer 会拒绝非递增时间戳。
            fun emitFrame(outPtsUs: Long, drawAction: () -> Unit) {
                val safePts = if (outPtsUs <= lastEmittedPtsUs) lastEmittedPtsUs + 1 else outPtsUs
                lastEmittedPtsUs = safePts
                GLES20.glViewport(0, 0, outW, outH)
                drawAction()
                eglCore!!.setPresentationTime(safePts * 1000L)
                eglCore!!.swapBuffers()
                drainEncoder()
            }

            // 把当前 OES 帧拷贝进 FBO(texPrev)，供下一轮融合采样
            fun copyOesToPrev() {
                fbo!!.bindForWrite()
                renderer.drawOes(oesTexId, stMatrix)
                fbo!!.unbind()
                GLES20.glViewport(0, 0, outW, outH)
            }

            while (!outputDone && !cancellationCheck()) {
                // Feed input
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val size = extractor.readSampleData(buf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                // Drain output
                val outIdx = decoder.dequeueOutputBuffer(bufInfo, 10_000)
                when {
                    outIdx >= 0 -> {
                        val isEos = (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        val render = bufInfo.size > 0 && !isEos

                        if (render) {
                            decoder.releaseOutputBuffer(outIdx, true)
                            awaitFrame(frameAvailable)
                            surfaceTexture.updateTexImage()
                            surfaceTexture.getTransformMatrix(stMatrix)

                            val srcPts = bufInfo.presentationTimeUs

                            if (srcPts < slowStartUs) {
                                // 正常区：原样输出，PTS 不变，并烘焙进 fboA 供交界融合
                                emitFrame(srcPts) { renderer.drawOes(oesTexId, stMatrix) }
                                copyOesToPrev()
                                ptsA = srcPts
                            } else {
                                // 慢放区：固定 30fps 节拍驱动重采样。
                                // frameA = fboA（上一源帧，ptsA），frameB = 当前 OES（ptsB）。
                                // 对每个 srcTarget 落在 (ptsA, ptsB] 内的输出刻度，按比例融合发一帧。
                                // 开头速度 1x（无缝衔接）→ 尾部趋于静止（冻结）。
                                val ptsB = srcPts
                                while (true) {
                                    val outPts = slowStartUs + nextTickIdx * OUTPUT_TICK_US
                                    if (outPts - slowStartUs > SLOW_OUTPUT_DURATION_US) break
                                    val srcTarget = invMapToSrc(outPts, slowStartUs, srcConsumedUs)
                                    if (srcTarget > ptsB) break
                                    val span = (ptsB - ptsA).coerceAtLeast(1L)
                                    val alpha = ((srcTarget - ptsA).toDouble() / span)
                                        .toFloat().coerceIn(0f, 1f)
                                    emitFrame(outPts) {
                                        renderer.drawBlend(oesTexId, fbo!!.textureId, stMatrix, alpha)
                                    }
                                    nextTickIdx++
                                }
                                copyOesToPrev()
                                ptsA = ptsB
                            }

                            decodedFrames++
                            onProgress(decodedFrames.toFloat() / estimatedTotalFrames.coerceAtLeast(1))
                        } else {
                            decoder.releaseOutputBuffer(outIdx, false)
                        }

                        if (isEos) outputDone = true
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {}
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {}
                }
            }

            if (cancellationCheck()) {
                outFile.delete()
                return false
            }

            // EOS 收尾：最后一对源帧之后曲线尾部还有刻度未覆盖，用最后一帧（OES 仍持有）冻结补满
            if (ptsA >= slowStartUs) {
                while (true) {
                    val outPts = slowStartUs + nextTickIdx * OUTPUT_TICK_US
                    if (outPts - slowStartUs > SLOW_OUTPUT_DURATION_US) break
                    emitFrame(outPts) { renderer.drawOes(oesTexId, stMatrix) }
                    nextTickIdx++
                }
            }

            // Signal EOS to encoder and drain remaining
            encoder.signalEndOfInputStream()
            val info = MediaCodec.BufferInfo()
            var drainCount = 0
            while (drainCount < 100) {
                val encIdx = encoder.dequeueOutputBuffer(info, 10_000)
                if (encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        muxerTrack = muxer!!.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    continue
                }
                if (encIdx < 0) { drainCount++; continue }
                val encBuf = encoder.getOutputBuffer(encIdx) ?: run {
                    encoder.releaseOutputBuffer(encIdx, false); continue
                }
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                    encoder.releaseOutputBuffer(encIdx, false); continue
                }
                if (info.size > 0 && muxerStarted) {
                    muxer!!.writeSampleData(muxerTrack, encBuf, info)
                }
                val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                encoder.releaseOutputBuffer(encIdx, false)
                if (eos) break
                drainCount++
            }

            onProgress(1f)
            Log.i(TAG, "BLEND done: frames=$decodedFrames out=${outFile.name}")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "BLEND failed", e)
            outFile.delete()
            return false
        } finally {
            try { decoder?.stop() } catch (_: Exception) {}
            try { decoder?.release() } catch (_: Exception) {}
            try { encoder?.stop() } catch (_: Exception) {}
            try { encoder?.release() } catch (_: Exception) {}
            try { if (muxer != null) muxer.stop() } catch (_: Exception) {}
            try { if (muxer != null) muxer.release() } catch (_: Exception) {}
            fbo?.release()
            renderer?.release()
            decoderSurface?.release()
            surfaceTexture?.release()
            eglCore?.release()
        }
    }

    private fun awaitFrame(frameAvailable: AtomicBoolean) {
        val deadline = System.nanoTime() + 2_000_000_000L
        while (!frameAvailable.getAndSet(false)) {
            if (System.nanoTime() > deadline) {
                Log.w(TAG, "awaitFrame timeout")
                return
            }
            Thread.sleep(1)
        }
    }

    private fun readRotation(format: MediaFormat, file: File): Int {
        try {
            if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                return format.getInteger(MediaFormat.KEY_ROTATION)
            }
        } catch (_: Exception) {}
        return try {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(file.absolutePath)
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            }
        } catch (_: Exception) { 0 }
    }
}
