package com.xz.wallflip.domain.livewallpaper.gl

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.util.Log
import android.view.Surface

/**
 * EGL14 上下文封装：把一块壁纸 Surface 绑定为 GL window surface。
 *
 * 生命周期固定在调用它的那个线程（GL 线程）上：
 * - 构造时初始化 display/context/surface 并 makeCurrent
 * - swapBuffers 把当前帧推到 Surface
 * - release 时按相反顺序销毁
 */
class EglCore(surface: Surface, recordable: Boolean = false) {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var primarySurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private val secondarySurfaces = mutableMapOf<Int, EGLSurface>()
    private var nextHandle = 1

    init {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display === EGL14.EGL_NO_DISPLAY) {
            throw RuntimeException("eglGetDisplay failed")
        }
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
            display = EGL14.EGL_NO_DISPLAY
            throw RuntimeException("eglInitialize failed")
        }

        val configAttribs = if (recordable) {
            intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                0x3142, 1,
                EGL14.EGL_NONE
            )
        } else {
            intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_NONE
            )
        }
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
            || numConfigs[0] <= 0) {
            throw RuntimeException("eglChooseConfig failed")
        }
        config = configs[0]!!

        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE
        )
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        checkEglError("eglCreateContext")
        if (context === EGL14.EGL_NO_CONTEXT) {
            throw RuntimeException("eglCreateContext returned EGL_NO_CONTEXT")
        }

        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        primarySurface = EGL14.eglCreateWindowSurface(display, config, surface, surfaceAttribs, 0)
        checkEglError("eglCreateWindowSurface")
        if (primarySurface === EGL14.EGL_NO_SURFACE) {
            throw RuntimeException("eglCreateWindowSurface returned EGL_NO_SURFACE")
        }

        makeCurrent()
    }

    fun makeCurrent() {
        if (!EGL14.eglMakeCurrent(display, primarySurface, primarySurface, context)) {
            throw RuntimeException("eglMakeCurrent failed")
        }
    }

    fun swapBuffers(): Boolean {
        return EGL14.eglSwapBuffers(display, primarySurface)
    }

    fun setPresentationTime(nsecs: Long) {
        android.opengl.EGLExt.eglPresentationTimeANDROID(display, primarySurface, nsecs)
    }

    fun isValid(): Boolean = display !== EGL14.EGL_NO_DISPLAY && primarySurface !== EGL14.EGL_NO_SURFACE

    /** 创建额外的窗口 Surface，返回 handle */
    fun createWindowSurface(surface: Surface): Int {
        val attribs = intArrayOf(EGL14.EGL_NONE)
        val eglSurface = EGL14.eglCreateWindowSurface(display, config, surface, attribs, 0)
        checkEglError("createWindowSurface(secondary)")
        if (eglSurface === EGL14.EGL_NO_SURFACE) {
            Log.e(TAG, "Failed to create secondary window surface")
            return -1
        }
        val handle = nextHandle++
        secondarySurfaces[handle] = eglSurface
        return handle
    }

    /** 销毁指定的 secondary surface */
    fun destroyWindowSurface(handle: Int) {
        val eglSurface = secondarySurfaces.remove(handle) ?: return
        EGL14.eglDestroySurface(display, eglSurface)
    }

    /** 切换当前渲染目标到指定 secondary surface */
    fun makeCurrentSurface(handle: Int) {
        val eglSurface = secondarySurfaces[handle] ?: return
        if (!EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)) {
            Log.e(TAG, "eglMakeCurrent failed for handle $handle")
        }
    }

    /** Swap 指定 secondary surface */
    fun swapBuffersSurface(handle: Int): Boolean {
        val eglSurface = secondarySurfaces[handle] ?: return false
        return EGL14.eglSwapBuffers(display, eglSurface)
    }

    fun release() {
        if (display !== EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(
                display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT
            )
            for ((_, surface) in secondarySurfaces) {
                EGL14.eglDestroySurface(display, surface)
            }
            secondarySurfaces.clear()
            if (primarySurface !== EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(display, primarySurface)
            }
            if (context !== EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(display, context)
            }
            EGL14.eglTerminate(display)
            EGL14.eglReleaseThread()
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        primarySurface = EGL14.EGL_NO_SURFACE
        config = null
    }

    private fun checkEglError(op: String) {
        val error = EGL14.eglGetError()
        if (error != EGL14.EGL_SUCCESS) {
            Log.e(TAG, "$op: EGL error 0x${Integer.toHexString(error)}")
        }
    }

    companion object {
        private const val TAG = "EglCore"
    }
}
