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
        val safeRadius = radius.roundToInt().coerceIn(0, 100)
        if (safeRadius <= 0) return this

        val input = IntArray(width * height)
        val output = IntArray(width * height)
        getPixels(input, 0, width, 0, 0, width, height)

        repeat(3) {
            boxBlurHorizontal(input, output, width, height, safeRadius)
            boxBlurVertical(output, input, width, height, safeRadius)
        }

        val blurred = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        blurred.setPixels(input, 0, width, 0, 0, width, height)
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
