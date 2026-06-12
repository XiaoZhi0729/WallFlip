package com.xz.wallflip.domain.livewallpaper

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.domain.livewallpaper.gl.EglCore
import com.xz.wallflip.domain.livewallpaper.gl.GlImageRenderer
import com.xz.wallflip.domain.livewallpaper.gl.GlVideoRenderer
import com.xz.wallflip.domain.livewallpaper.gl.VideoTransformMatrix

private data class SecondaryTarget(
    val surfaceHandle: Int,
    val width: Int,
    val height: Int,
    val mvp: FloatArray,
    val texRotMatrix: FloatArray,
    val brightness: Float
)

/**
 * 壁纸 GL 线程：持有 EGL context，串行执行所有绘制指令。
 * Surface 全生命周期只被 EGL 连接，永不调用 lockCanvas。
 */
class WallpaperGlThread {
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var eglCore: EglCore? = null
    private var imageRenderer: GlImageRenderer? = null
    private var videoRenderer: GlVideoRenderer? = null
    private var surfaceTexture: SurfaceTexture? = null
    private var videoInputSurface: Surface? = null

    @Volatile var isReady = false
        private set

    private var surfaceWidth = 0
    private var surfaceHeight = 0

    // Secondary render targets (fullscreen overlay etc.)
    private val secondaryTargets = mutableMapOf<Int, SecondaryTarget>()
    private var nextTargetId = 1

    // 最近一帧视频参数缓存，供新 secondary surface 立即补画一帧（消除接入空窗闪帧）
    private var lastStMatrix: FloatArray? = null
    private var lastTexRotMatrix: FloatArray? = null
    private var lastBrightness = 0f
    @Volatile private var hasLastFrame = false

    // 视频帧回调锁
    private val frameLock = Object()
    @Volatile private var frameAvailable = false

    fun start(surface: Surface, width: Int, height: Int) {
        val ht = HandlerThread("WallpaperGL").apply { start() }
        handlerThread = ht
        handler = Handler(ht.looper)

        post {
            try {
                val egl = EglCore(surface)
                eglCore = egl
                surfaceWidth = width
                surfaceHeight = height
                GLES20.glViewport(0, 0, width, height)
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

                val imgRenderer = GlImageRenderer()
                imgRenderer.setup()
                imageRenderer = imgRenderer

                val vidRenderer = GlVideoRenderer()
                val oesId = vidRenderer.setup()
                videoRenderer = vidRenderer

                val st = SurfaceTexture(oesId)
                st.setDefaultBufferSize(width, height)
                st.setOnFrameAvailableListener {
                    synchronized(frameLock) {
                        frameAvailable = true
                        frameLock.notifyAll()
                    }
                }
                surfaceTexture = st
                videoInputSurface = Surface(st)

                isReady = true
                Log.i(TAG, "GL thread ready: ${width}x${height}")
            } catch (e: Exception) {
                Log.e(TAG, "GL init failed", e)
            }
        }
    }

    fun release() {
        isReady = false
        post {
            for ((_, target) in secondaryTargets) {
                try { eglCore?.destroyWindowSurface(target.surfaceHandle) } catch (_: Exception) {}
            }
            secondaryTargets.clear()
            try { videoInputSurface?.release() } catch (_: Exception) {}
            try { surfaceTexture?.setOnFrameAvailableListener(null) } catch (_: Exception) {}
            try { surfaceTexture?.release() } catch (_: Exception) {}
            try { videoRenderer?.release() } catch (_: Exception) {}
            try { imageRenderer?.release() } catch (_: Exception) {}
            try { eglCore?.release() } catch (_: Exception) {}
            videoInputSurface = null
            surfaceTexture = null
            videoRenderer = null
            imageRenderer = null
            eglCore = null
            Log.d(TAG, "GL resources released")
        }
        handlerThread?.quitSafely()
        try { handlerThread?.join(2000) } catch (_: InterruptedException) {}
        handlerThread = null
        handler = null
    }

    /** Surface 尺寸变化时更新 viewport（视频容器放大动画期间逐帧 resize）。返回最新尺寸供重算 MVP。 */
    fun updateViewport(width: Int, height: Int) {
        post {
            surfaceWidth = width
            surfaceHeight = height
            GLES20.glViewport(0, 0, width, height)
        }
    }
    fun currentSurfaceWidth(): Int = surfaceWidth
    fun currentSurfaceHeight(): Int = surfaceHeight

    /** 给视频解码器的 Surface（MediaCodec 输出到这里） */
    fun getVideoInputSurface(): Surface? = videoInputSurface

    /** 给视频解码器的 SurfaceTexture buffer size 设置 */
    fun setVideoSize(codedW: Int, codedH: Int) {
        post { surfaceTexture?.setDefaultBufferSize(codedW, codedH) }
    }

    /** 画静态图：上传 bitmap + 立即绘制一帧 */
    fun drawImage(bitmap: Bitmap, srcW: Int, srcH: Int, transform: WallpaperTransform, onDone: (() -> Unit)? = null) {
        post {
            val renderer = imageRenderer
            if (renderer == null) {
                onDone?.invoke()
                return@post
            }
            renderer.uploadBitmap(bitmap)
            val mvp = VideoTransformMatrix.build(srcW, srcH, surfaceWidth, surfaceHeight, transform)
            renderer.setMvp(mvp)
            renderer.setAlpha(1f)

            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            renderer.drawFrame()
            eglCore?.swapBuffers()
            onDone?.invoke()
        }
    }

    /** 交叉淡入淡出动画：old → new */
    fun crossfade(
        oldBitmap: Bitmap, oldSrcW: Int, oldSrcH: Int, oldTransform: WallpaperTransform,
        newBitmap: Bitmap, newSrcW: Int, newSrcH: Int, newTransform: WallpaperTransform,
        durationMs: Long = 400L,
        onDone: () -> Unit
    ) {
        post {
            val renderer = imageRenderer
            if (renderer == null) {
                onDone()
                return@post
            }
            val oldMvp = VideoTransformMatrix.build(oldSrcW, oldSrcH, surfaceWidth, surfaceHeight, oldTransform)
            val newMvp = VideoTransformMatrix.build(newSrcW, newSrcH, surfaceWidth, surfaceHeight, newTransform)

            val startMs = System.currentTimeMillis()
            val totalFrames = (durationMs / 16L).toInt().coerceAtLeast(1)

            for (i in 0..totalFrames) {
                val elapsed = System.currentTimeMillis() - startMs
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)

                GLES20.glClearColor(0f, 0f, 0f, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

                // Draw old with fading alpha
                renderer.uploadBitmap(oldBitmap)
                renderer.setMvp(oldMvp)
                renderer.setAlpha(1f - progress)
                renderer.drawFrame()

                // Draw new with increasing alpha
                renderer.uploadBitmap(newBitmap)
                renderer.setMvp(newMvp)
                renderer.setAlpha(progress)
                renderer.drawFrame()

                eglCore?.swapBuffers()

                if (progress >= 1f) break
                val sleepMs = 16L - (System.currentTimeMillis() - startMs - elapsed)
                if (sleepMs > 0) Thread.sleep(sleepMs)
            }
            onDone()
        }
    }

    fun attachSecondarySurface(
        surface: Surface,
        width: Int,
        height: Int,
        brightness: Float,
        displayW: Int,
        displayH: Int,
        rotation: Int
    ): Int {
        var targetId = -1
        postAndWait {
            val egl = eglCore ?: return@postAndWait
            val handle = egl.createWindowSurface(surface)
            if (handle < 0) return@postAndWait
            // 与卡片一致：GL 内不做裁切（identity transform），仅 aspect-fill + 亮度。
            val identityTransform = WallpaperTransform(brightness = brightness)
            val mvp = VideoTransformMatrix.build(displayW, displayH, width, height, identityTransform)
            val texRotMatrix = FloatArray(16)
            Matrix.setIdentityM(texRotMatrix, 0)
            if (rotation != 0) {
                Matrix.translateM(texRotMatrix, 0, 0.5f, 0.5f, 0f)
                Matrix.rotateM(texRotMatrix, 0, rotation.toFloat(), 0f, 0f, 1f)
                Matrix.translateM(texRotMatrix, 0, -0.5f, -0.5f, 0f)
            }
            val id = nextTargetId++
            val target = SecondaryTarget(
                surfaceHandle = handle,
                width = width,
                height = height,
                mvp = mvp,
                texRotMatrix = texRotMatrix,
                brightness = brightness.coerceIn(-0.5f, 0.5f)
            )
            secondaryTargets[id] = target
            targetId = id
            Log.d(TAG, "attached secondary target $id: ${width}x${height}")

            // 立即用最近一帧补画到新 surface，消除接入空窗（否则会闪一帧旧/垃圾内容）
            val renderer = videoRenderer
            val st = lastStMatrix
            if (hasLastFrame && renderer != null && st != null) {
                egl.makeCurrentSurface(handle)
                GLES20.glViewport(0, 0, width, height)
                val secCombined = FloatArray(16)
                Matrix.multiplyMM(secCombined, 0, st, 0, target.texRotMatrix, 0)
                renderer.setMvp(target.mvp)
                renderer.setBrightness(target.brightness)
                GLES20.glClearColor(0f, 0f, 0f, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
                renderer.drawFrame(secCombined)
                egl.swapBuffersSurface(handle)
                egl.makeCurrent()
                GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
            }
        }
        return targetId
    }

    fun detachSecondarySurface(targetId: Int) {
        post {
            val target = secondaryTargets.remove(targetId) ?: return@post
            eglCore?.destroyWindowSurface(target.surfaceHandle)
            eglCore?.makeCurrent()
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
            Log.d(TAG, "detached secondary target $targetId")
        }
    }

    /** secondary surface 尺寸变化时（展开动画期间容器 resize）重算 viewport/MVP */
    fun updateSecondaryTarget(
        targetId: Int,
        width: Int,
        height: Int,
        brightness: Float,
        displayW: Int,
        displayH: Int,
        rotation: Int
    ) {
        post {
            val old = secondaryTargets[targetId] ?: return@post
            val identityTransform = WallpaperTransform(brightness = brightness)
            val mvp = VideoTransformMatrix.build(displayW, displayH, width, height, identityTransform)
            secondaryTargets[targetId] = old.copy(width = width, height = height, mvp = mvp)
        }
    }

    /** 更新视频 OES 纹理并绘制一帧（primary + all secondary targets） */
    fun drawVideoFrame(stMatrix: FloatArray, texRotMatrix: FloatArray, mvp: FloatArray, brightness: Float) {
        val renderer = videoRenderer ?: return
        val egl = eglCore ?: return

        // 缓存最近一帧参数，供新 secondary surface attach 时立即补画，消除接入空窗
        lastStMatrix = stMatrix.copyOf()
        lastTexRotMatrix = texRotMatrix.copyOf()
        lastBrightness = brightness
        hasLastFrame = true

        val combined = FloatArray(16)
        Matrix.multiplyMM(combined, 0, stMatrix, 0, texRotMatrix, 0)

        // Primary target
        renderer.setMvp(mvp)
        renderer.setBrightness(brightness)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        renderer.drawFrame(combined)
        egl.swapBuffers()

        // Secondary targets
        if (secondaryTargets.isNotEmpty()) {
            for ((_, target) in secondaryTargets) {
                egl.makeCurrentSurface(target.surfaceHandle)
                GLES20.glViewport(0, 0, target.width, target.height)
                val secCombined = FloatArray(16)
                Matrix.multiplyMM(secCombined, 0, stMatrix, 0, target.texRotMatrix, 0)
                renderer.setMvp(target.mvp)
                renderer.setBrightness(target.brightness)
                GLES20.glClearColor(0f, 0f, 0f, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
                renderer.drawFrame(secCombined)
                egl.swapBuffersSurface(target.surfaceHandle)
            }
            // Restore primary
            egl.makeCurrent()
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        }
    }

    /** 在 GL 线程更新 SurfaceTexture，返回 stMatrix */
    fun updateTexImage(): FloatArray? {
        val st = surfaceTexture ?: return null
        st.updateTexImage()
        val stMatrix = FloatArray(16)
        st.getTransformMatrix(stMatrix)
        return stMatrix
    }

    /** 等待视频帧可用 */
    fun awaitVideoFrame(timeoutMs: Long = 2500L): Boolean {
        synchronized(frameLock) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!frameAvailable) {
                val remaining = deadline - System.currentTimeMillis()
                if (remaining <= 0) return false
                frameLock.wait(remaining)
            }
            frameAvailable = false
            return true
        }
    }

    /** LivePhoto 帧渲染：静态底图 + 视频帧（带 alpha） */
    fun drawLivePhotoFrame(
        frameBitmap: Bitmap,
        alpha: Float,
        staticBitmap: Bitmap?,
        transform: WallpaperTransform
    ) {
        val renderer = imageRenderer ?: return
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        if (staticBitmap != null && !staticBitmap.isRecycled) {
            renderer.uploadBitmap(staticBitmap)
            renderer.setMvp(VideoTransformMatrix.build(staticBitmap.width, staticBitmap.height, surfaceWidth, surfaceHeight, transform))
            renderer.setAlpha(1f)
            renderer.drawFrame()
        }

        renderer.uploadBitmap(frameBitmap)
        renderer.setMvp(VideoTransformMatrix.build(frameBitmap.width, frameBitmap.height, surfaceWidth, surfaceHeight, transform))
        renderer.setAlpha(alpha)
        renderer.drawFrame()

        eglCore?.swapBuffers()
    }

    /** 清屏并 swap */
    fun clearAndSwap() {
        post {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            eglCore?.swapBuffers()
        }
    }

    fun post(block: () -> Unit) {
        handler?.post(block) ?: Log.w(TAG, "post: handler is null, GL thread not started")
    }

    fun postAndWait(block: () -> Unit) {
        if (Thread.currentThread() == handlerThread) {
            block()
            return
        }
        val latch = java.util.concurrent.CountDownLatch(1)
        handler?.post {
            block()
            latch.countDown()
        } ?: return
        latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
    }

    companion object {
        private const val TAG = "WallpaperGlThread"
    }
}
