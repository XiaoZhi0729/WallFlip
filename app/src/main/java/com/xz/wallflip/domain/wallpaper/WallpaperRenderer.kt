package com.xz.wallflip.domain.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.xz.wallflip.data.model.WallpaperTransform
import kotlin.math.max
import kotlin.math.roundToInt

object WallpaperRenderer {
    fun renderBitmap(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        transform: WallpaperTransform,
        density: Float
    ): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        val baseScale = max(
            targetWidth.toFloat() / source.width.toFloat(),
            targetHeight.toFloat() / source.height.toFloat()
        )
        val scale = baseScale * transform.scale.coerceIn(1f, 5f)
        val drawnWidth = source.width * scale
        val drawnHeight = source.height * scale
        val maxOffsetX = ((drawnWidth - targetWidth) / (2f * targetWidth)).coerceAtLeast(0f)
        val maxOffsetY = ((drawnHeight - targetHeight) / (2f * targetHeight)).coerceAtLeast(0f)
        val centerX = targetWidth / 2f + transform.offsetX.coerceIn(-maxOffsetX, maxOffsetX) * targetWidth
        val centerY = targetHeight / 2f + transform.offsetY.coerceIn(-maxOffsetY, maxOffsetY) * targetHeight

        canvas.drawColor(Color.BLACK)
        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.rotate(transform.rotationDegrees)
        canvas.scale(scale, scale)
        canvas.drawBitmap(source, -source.width / 2f, -source.height / 2f, paint)
        canvas.restore()

        var current = output
        try {
            val blurred = current.applyBlur(transform.blurRadius, density)
            if (blurred !== current) {
                current.recycle()
                current = blurred
            }

            val adjusted = current.applyBrightness(transform.brightness.coerceIn(-0.5f, 0.5f))
            if (adjusted !== current) {
                current.recycle()
                current = adjusted
            }

            return current
        } catch (e: Exception) {
            current.recycle()
            throw e
        }
    }

    private fun Bitmap.applyBlur(radius: Float, density: Float): Bitmap {
        // 🌟 修正点 1：转换为安全整型，杜绝浮点数精度匹配失效
        val safeRadius = radius.roundToInt().coerceIn(0, 300)
        if (safeRadius <= 0) return this

        // 🎯 档位对齐：与 UI 层的 6dp, 16dp, 28dp, 48dp 绝对同步
        val (targetWidth, blurDp) = when {
            safeRadius <= 6  -> 300 to 6f
            safeRadius <= 12 -> 150 to 16f
            safeRadius <= 18 -> 80 to 28f
            else             -> 40 to 48f
        }

        val ratio = height.toFloat() / width.toFloat()
        val smallWidth = targetWidth.coerceAtMost(width)
        val smallHeight = (smallWidth * ratio).roundToInt().coerceAtLeast(1)

        // 计算物理像素半径：(blurDp * density) 是全屏基准，再按比例投影到降维画布
        val cpuBlurRadius = (blurDp * density * (smallWidth.toFloat() / width.toFloat())).roundToInt().coerceAtLeast(1)

        // 📝 真实数据验证日志 1：后台壁纸实际服务层
        android.util.Log.d(
            "WallFlipBlur", 
            "[Renderer 底层实际桌面] 壁纸原图物理宽: ${width}px, 高: ${height}px | " +
            "降维画布宽: ${smallWidth}px, 高: ${smallHeight}px | " +
            "计算出的物理模糊半径: ${cpuBlurRadius}px (对应: ${blurDp}dp)"
        )

        val workingBitmap = Bitmap.createScaledBitmap(this, smallWidth, smallHeight, true)

        val input = IntArray(smallWidth * smallHeight)
        val output = IntArray(smallWidth * smallHeight)
        workingBitmap.getPixels(input, 0, smallWidth, 0, 0, smallWidth, smallHeight)

        repeat(2) {
            boxBlurHorizontal(input, output, smallWidth, smallHeight, cpuBlurRadius)
            boxBlurVertical(output, input, smallWidth, smallHeight, cpuBlurRadius)
        }

        // 🌟 修正点 2：彻底消灭 Bug！第4个参数起始 x 坐标必须是 0
        workingBitmap.setPixels(input, 0, smallWidth, 0, 0, smallWidth, smallHeight)

        val blurred = Bitmap.createScaledBitmap(workingBitmap, width, height, true)
        workingBitmap.recycle()

        return blurred
    }

    // 注意：如果创建新 Bitmap，调用者负责回收原 Bitmap
    private fun Bitmap.applyBrightness(brightness: Float): Bitmap {
        if (brightness == 0f) return this

        val adjusted = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val offset = brightness * 255f
        val colorMatrix = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, offset,
                0f, 1f, 0f, 0f, offset,
                0f, 0f, 1f, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        Canvas(adjusted).drawBitmap(this, 0f, 0f, paint)
        return adjusted
    }

    private fun boxBlurHorizontal(
        input: IntArray,
        output: IntArray,
        width: Int,
        height: Int,
        radius: Int
    ) {
        val windowSize = radius * 2 + 1
        for (y in 0 until height) {
            val rowStart = y * width
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (i in -radius..radius) {
                val color = input[rowStart + i.coerceIn(0, width - 1)]
                aSum += color ushr 24
                rSum += (color ushr 16) and 0xFF
                gSum += (color ushr 8) and 0xFF
                bSum += color and 0xFF
            }

            for (x in 0 until width) {
                output[rowStart + x] =
                    ((aSum / windowSize) shl 24) or
                        ((rSum / windowSize) shl 16) or
                        ((gSum / windowSize) shl 8) or
                        (bSum / windowSize)

                val remove = input[rowStart + (x - radius).coerceIn(0, width - 1)]
                val add = input[rowStart + (x + radius + 1).coerceIn(0, width - 1)]
                aSum += (add ushr 24) - (remove ushr 24)
                rSum += ((add ushr 16) and 0xFF) - ((remove ushr 16) and 0xFF)
                gSum += ((add ushr 8) and 0xFF) - ((remove ushr 8) and 0xFF)
                bSum += (add and 0xFF) - (remove and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(
        input: IntArray,
        output: IntArray,
        width: Int,
        height: Int,
        radius: Int
    ) {
        val windowSize = radius * 2 + 1
        for (x in 0 until width) {
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (i in -radius..radius) {
                val color = input[i.coerceIn(0, height - 1) * width + x]
                aSum += color ushr 24
                rSum += (color ushr 16) and 0xFF
                gSum += (color ushr 8) and 0xFF
                bSum += color and 0xFF
            }

            for (y in 0 until height) {
                output[y * width + x] =
                    ((aSum / windowSize) shl 24) or
                        ((rSum / windowSize) shl 16) or
                        ((gSum / windowSize) shl 8) or
                        (bSum / windowSize)

                val remove = input[(y - radius).coerceIn(0, height - 1) * width + x]
                val add = input[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                aSum += (add ushr 24) - (remove ushr 24)
                rSum += ((add ushr 16) and 0xFF) - ((remove ushr 16) and 0xFF)
                gSum += ((add ushr 8) and 0xFF) - ((remove ushr 8) and 0xFF)
                bSum += (add and 0xFF) - (remove and 0xFF)
            }
        }
    }
}
