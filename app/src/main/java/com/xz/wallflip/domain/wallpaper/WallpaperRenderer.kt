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
        transform: WallpaperTransform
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
            val blurred = current.applyBlur(transform.blurRadius)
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

    // 注意：如果创建新 Bitmap，调用者负责回收原 Bitmap
    private fun Bitmap.applyBlur(radius: Float): Bitmap {
        val safeRadius = radius.roundToInt().coerceIn(0, 300)
        if (safeRadius <= 0) return this

        // 自适应降采样：根据模糊半径选择缩放比例
        // 半径越大，降采样越激进，性能提升越明显
        val scale = when {
            safeRadius > 50 -> 0.25f  // 大模糊：缩小到 1/4（16 倍性能提升）
            safeRadius > 25 -> 0.5f   // 中模糊：缩小到 1/2（4 倍性能提升）
            else -> 1f                // 小模糊：不降采样
        }

        // 如果需要降采样，先缩小图片
        val workingBitmap = if (scale < 1f) {
            val smallWidth = (width * scale).toInt().coerceAtLeast(1)
            val smallHeight = (height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(this, smallWidth, smallHeight, true)
        } else {
            this
        }

        // 在缩小后的图片上执行模糊（像素数减少 4-16 倍）
        val smallWidth = workingBitmap.width
        val smallHeight = workingBitmap.height
        val adjustedRadius = (safeRadius * scale).roundToInt().coerceAtLeast(1)

        val input = IntArray(smallWidth * smallHeight)
        val output = IntArray(smallWidth * smallHeight)
        workingBitmap.getPixels(input, 0, smallWidth, 0, 0, smallWidth, smallHeight)

        repeat(3) {
            boxBlurHorizontal(input, output, smallWidth, smallHeight, adjustedRadius)
            boxBlurVertical(output, input, smallWidth, smallHeight, adjustedRadius)
        }

        workingBitmap.setPixels(input, 0, smallWidth, 0, 0, smallWidth, smallHeight)

        // 如果降采样了，放大回原尺寸
        val blurred = if (scale < 1f) {
            val result = Bitmap.createScaledBitmap(workingBitmap, width, height, true)
            workingBitmap.recycle()
            result
        } else {
            workingBitmap
        }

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
