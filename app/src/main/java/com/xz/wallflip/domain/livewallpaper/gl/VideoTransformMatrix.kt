package com.xz.wallflip.domain.livewallpaper.gl

import android.opengl.Matrix
import com.xz.wallflip.data.model.WallpaperTransform
import kotlin.math.max

/**
 * 把 WallpaperRenderer 的 center-crop-fill 数学翻译成 GL MVP 矩阵。
 *
 * 约定：全屏四边形顶点在 NDC [-1,1]²，GL viewport == 壁纸 Surface 尺寸。
 * MVP 把四边形放大到覆盖（并溢出）视口，溢出部分被视口自动裁剪 → 实现 center-crop-fill。
 * 纹理坐标 [0,1]² 由 SurfaceTexture.getTransformMatrix() 处理方向/裁剪。
 */
object VideoTransformMatrix {

    /**
     * @param srcW  视频显示宽（已考虑 rotation metadata 后的宽度）
     * @param srcH  视频显示高
     * @param targetW  壁纸 Surface 宽
     * @param targetH  壁纸 Surface 高
     * @param transform  用户裁切参数
     * @return 4x4 列主序 MVP 矩阵
     */
    fun build(
        srcW: Int,
        srcH: Int,
        targetW: Int,
        targetH: Int,
        transform: WallpaperTransform
    ): FloatArray {
        val videoAspect = srcW.toFloat() / srcH.toFloat()
        val screenAspect = targetW.toFloat() / targetH.toFloat()

        val userScale = transform.scale.coerceIn(1f, 5f)

        // center-crop-fill: 按较大轴缩放，另一轴溢出
        val sx = max(videoAspect / screenAspect, 1f) * userScale
        val sy = max(screenAspect / videoAspect, 1f) * userScale

        // 偏移量上限（与 WallpaperRenderer 一致）
        val maxOffsetX = ((sx - 1f) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((sy - 1f) / 2f).coerceAtLeast(0f)
        // NDC 偏移：归一化 offset * 2（NDC 范围是 [-1,1] = 2 个单位）
        val ndcOffX = transform.offsetX.coerceIn(-maxOffsetX, maxOffsetX) * 2f
        // Canvas Y 向下、NDC Y 向上 → 取负
        val ndcOffY = -(transform.offsetY.coerceIn(-maxOffsetY, maxOffsetY) * 2f)

        val mvp = FloatArray(16)
        Matrix.setIdentityM(mvp, 0)

        // 构造顺序（列主序，后乘 = 先应用）：Scale → Rotate → Translate
        // 先缩放
        Matrix.scaleM(mvp, 0, sx, sy, 1f)

        // 旋转（绕 Z 轴）— Canvas rotate(θ) 顺时针 = NDC rotate(-θ)
        if (transform.rotationDegrees != 0f) {
            // 旋转在 NDC 空间需要修正纵横比，否则非正方形视口中旋转会变形
            // 先把空间拉成正方形 → 旋转 → 拉回
            val aspect = targetW.toFloat() / targetH.toFloat()
            val rot = FloatArray(16)
            Matrix.setIdentityM(rot, 0)
            Matrix.scaleM(rot, 0, 1f / aspect, 1f, 1f)
            Matrix.rotateM(rot, 0, -transform.rotationDegrees, 0f, 0f, 1f)
            Matrix.scaleM(rot, 0, aspect, 1f, 1f)
            val temp = FloatArray(16)
            Matrix.multiplyMM(temp, 0, rot, 0, mvp, 0)
            System.arraycopy(temp, 0, mvp, 0, 16)
        }

        // 最后平移
        val translated = FloatArray(16)
        Matrix.setIdentityM(translated, 0)
        Matrix.translateM(translated, 0, ndcOffX, ndcOffY, 0f)
        val result = FloatArray(16)
        Matrix.multiplyMM(result, 0, translated, 0, mvp, 0)

        return result
    }
}
