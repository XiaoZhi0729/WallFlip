package com.xz.wallflip.domain.livewallpaper

import android.graphics.Bitmap
import android.util.LruCache
import com.xz.wallflip.data.model.WallpaperSource

object WallpaperCache {
    // 容量 4：双引擎（锁屏 + 桌面）各自持有「当前 + 切换中的上一张」共 4 张，
    // 避免切换动画期间因 LRU 挤出回收掉另一引擎仍在引用的 bitmap，导致黑屏/崩溃
    private val cache = object : LruCache<WallpaperSource, Bitmap>(4) {
        override fun entryRemoved(evicted: Boolean, key: WallpaperSource, oldValue: Bitmap, newValue: Bitmap?) {
            // 只有被真正挤出缓存且不再被使用时才回收
            // 注意：如果 oldValue 正在被渲染引擎使用，这里回收会有风险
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
