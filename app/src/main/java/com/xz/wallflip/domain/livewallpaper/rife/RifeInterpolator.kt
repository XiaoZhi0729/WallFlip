package com.xz.wallflip.domain.livewallpaper.rife

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.util.Log

/**
 * RIFE 神经网络光流插帧的 Kotlin 封装。
 *
 * 委托 native librife_ncnn.so（NCNN + Vulkan 后端）做插帧推理。
 * 模型文件打包在 assets/rife-v4.25/（实为 rife-v4.6 模型），由 native 层经 AAssetManager 加载。
 *
 * 生命周期：init() → 多次 interpolate() → release()，全部需在同一线程调用。
 * GPU（Vulkan）初始化失败时自动回退到 CPU 推理。
 */
class RifeInterpolator(private val context: Context) {
    private var handle: Long = 0L

    /** 初始化 RIFE 模型。useGpu=true 时优先 Vulkan，失败回退 CPU。返回是否成功。 */
    fun init(useGpu: Boolean = true): Boolean {
        val mgr: AssetManager = context.assets
        handle = nativeInit(mgr, useGpu)
        if (handle == 0L && useGpu) {
            // Vulkan 不可用，回退 CPU
            handle = nativeInit(mgr, false)
            if (handle != 0L) Log.w(TAG, "RIFE fallback to CPU")
        }
        if (handle == 0L) {
            Log.e(TAG, "RIFE init failed (useGpu=$useGpu)")
            return false
        }
        return true
    }

    /**
     * 在 prev 与 cur 之间插值生成中间帧写入 out。
     * @param timestep 插值位置 ∈ [0,1]，0=prev，1=cur。
     * 三张 Bitmap 必须同尺寸、ARGB_8888 格式。返回是否成功。
     */
    fun interpolate(prev: Bitmap, cur: Bitmap, timestep: Float, out: Bitmap): Boolean {
        if (handle == 0L) return false
        return nativeInterpolate(handle, prev, cur, timestep, out)
    }

    fun release() {
        if (handle != 0L) {
            nativeRelease(handle)
            handle = 0L
        }
    }

    private external fun nativeInit(assetMgr: AssetManager, useGpu: Boolean): Long
    private external fun nativeInterpolate(
        handle: Long, prev: Bitmap, cur: Bitmap, timestep: Float, out: Bitmap
    ): Boolean
    private external fun nativeRelease(handle: Long)

    companion object {
        private const val TAG = "RifeInterpolator"
        init { System.loadLibrary("rife_ncnn") }
    }
}
