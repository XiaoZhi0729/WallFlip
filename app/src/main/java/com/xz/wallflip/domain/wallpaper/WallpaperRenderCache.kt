package com.xz.wallflip.domain.wallpaper

import android.content.Context
import android.graphics.Bitmap
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.util.ImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object WallpaperRenderCache {

    fun getCacheFile(context: Context, key: String): File =
        File(context.filesDir, "wallpaper_renders/$key")

    suspend fun ensureLocalImageCaches(
        context: Context,
        source: WallpaperSource.LocalImage,
        ruleIdOrHash: String,
        slot: String,
        portraitWidth: Int,
        portraitHeight: Int,
        landscapeWidth: Int,
        landscapeHeight: Int
    ): WallpaperSource.LocalImage {
        val portraitTransform = source.portraitTransform
        val landscapeTransform = source.landscapeTransform
        val sourceBitmap by lazy { ImageHelper.decodeBitmapFromUri(context, source.uri) }

        val portraitCachePath = ensureCachePath(
            context = context,
            source = sourceBitmap,
            existingPath = source.renderedCachePath,
            ruleIdOrHash = ruleIdOrHash,
            slot = slot,
            transform = portraitTransform,
            isPortrait = true,
            targetWidth = portraitWidth,
            targetHeight = portraitHeight
        )

        val landscapeCachePath = ensureCachePath(
            context = context,
            source = sourceBitmap,
            existingPath = source.renderedLandscapeCachePath,
            ruleIdOrHash = ruleIdOrHash,
            slot = slot,
            transform = landscapeTransform,
            isPortrait = false,
            targetWidth = landscapeWidth,
            targetHeight = landscapeHeight
        )

        return source.copy(
            renderedCachePath = portraitCachePath,
            renderedLandscapeCachePath = landscapeCachePath
        )
    }

    private suspend fun ensureCachePath(
        context: Context,
        source: Bitmap?,
        existingPath: String?,
        ruleIdOrHash: String,
        slot: String,
        transform: WallpaperTransform,
        isPortrait: Boolean,
        targetWidth: Int,
        targetHeight: Int
    ): String? {
        if (transform.blurRadius <= 0f) return null

        val existingFile = existingPath?.let(::File)
        if (existingFile?.exists() == true) return existingFile.absolutePath

        val key = buildCacheKey(ruleIdOrHash, slot, transform, isPortrait)
        val file = getCacheFile(context, key)
        if (!file.exists() && source != null) {
            renderAndSave(context, source, targetWidth, targetHeight, transform, key)
        }
        return file.takeIf { it.exists() }?.absolutePath
    }

    /**
     * 渲染并写入磁盘，返回缓存文件路径
     */
    suspend fun renderAndSave(
        context: Context,
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        transform: WallpaperTransform,
        key: String
    ): File = withContext(Dispatchers.IO) {
        val cacheFile = getCacheFile(context, key)
        cacheFile.parentFile?.mkdirs()

        val density = context.resources.displayMetrics.density
        val rendered = WallpaperRenderer.renderBitmap(source, targetWidth, targetHeight, transform, density)

        cacheFile.outputStream().use { out ->
            // 使用 JPEG 95 质量，兼顾体积与画质
            rendered.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        rendered.recycle()
        cacheFile
    }

    /** 
     * 删除某条规则的全部缓存（规则删除时调用） 
     */
    fun evict(context: Context, ruleId: Long) {
        val dir = File(context.filesDir, "wallpaper_renders")
        if (!dir.exists()) return
        dir.listFiles { f -> f.name.startsWith("rendered_${ruleId}_") }
            ?.forEach { it.delete() }
    }

    /**
     * 生成缓存 Key
     */
    fun buildCacheKey(ruleIdOrHash: String, slot: String, transform: WallpaperTransform, isPortrait: Boolean): String {
        val orientation = if (isPortrait) "port" else "land"
        val hash = (transform.scale.toBits() xor
                    transform.offsetX.toBits() xor
                    transform.offsetY.toBits() xor
                    transform.blurRadius.toBits() xor
                    transform.brightness.toBits() xor
                    transform.rotationDegrees.toBits()).toString(16)
        return "rendered_${ruleIdOrHash}_${slot}_${orientation}_$hash.jpg"
    }
}
