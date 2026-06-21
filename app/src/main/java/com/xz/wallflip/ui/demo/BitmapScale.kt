package com.xz.wallflip.ui.demo

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** 把 ImageBitmap 缩放到指定尺寸（用于 AdaptiveLuminance 采样平均亮度）。 */
fun ImageBitmap.scaleTo(width: Int, height: Int): ImageBitmap {
    return Bitmap.createScaledBitmap(this.asAndroidBitmap(), width, height, false)
        .copy(Bitmap.Config.ARGB_8888, false)
        .asImageBitmap()
}
