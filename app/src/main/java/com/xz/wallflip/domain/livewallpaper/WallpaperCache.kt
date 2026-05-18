package com.xz.wallflip.domain.livewallpaper

import android.graphics.Bitmap
import com.xz.wallflip.data.model.WallpaperSource

object WallpaperCache {
    private var cachedBitmap: Bitmap? = null
    private var cachedSource: WallpaperSource? = null

    fun get(source: WallpaperSource): Bitmap? {
        return if (source == cachedSource) cachedBitmap else null
    }

    fun put(source: WallpaperSource, bitmap: Bitmap) {
        clear()
        cachedSource = source
        cachedBitmap = bitmap
    }

    fun clear() {
        cachedBitmap?.recycle()
        cachedBitmap = null
        cachedSource = null
    }
}
