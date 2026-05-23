package com.xz.wallflip.domain.livewallpaper

import android.graphics.Bitmap
import android.util.LruCache
import com.xz.wallflip.data.model.WallpaperSource

object WallpaperCache {
    // 增加缓存容量到 2，这样在切换动画时，新旧两张壁纸都能在内存中
    private val cache = object : LruCache<WallpaperSource, Bitmap>(2) {
        override fun entryRemoved(evicted: Boolean, key: WallpaperSource, oldValue: Bitmap, newValue: Bitmap?) {
            // 只有被真正挤出缓存且不再被使用时才回收
            // 注意：如果 oldValue 正在被渲染引擎使用，这里回收会有风险
            // 但因为我们设置容量为 2，切换时旧的还在缓存中，直到下下次切换才会被挤出
            if (evicted) {
                oldValue.recycle()
            }
        }
    }

    fun get(source: WallpaperSource): Bitmap? {
        val bitmap = cache.get(source)
        return if (bitmap != null && !bitmap.isRecycled) bitmap else null
    }

    fun put(source: WallpaperSource, bitmap: Bitmap) {
        cache.put(source, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}
