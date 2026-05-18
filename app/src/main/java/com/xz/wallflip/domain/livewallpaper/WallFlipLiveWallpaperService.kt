package com.xz.wallflip.domain.livewallpaper

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.SurfaceHolder
import coil3.ImageLoader
import coil3.asImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.domain.wallpaper.WallpaperRenderer
import com.xz.wallflip.util.ImageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class WallFlipLiveWallpaperService : WallpaperService() {
    companion object {
        private const val TAG = "WallFlipLiveWallpaper"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service onCreate")
    }

    override fun onCreateEngine(): Engine {
        Log.d(TAG, "Service onCreateEngine")
        return WallFlipEngine()
    }

    override fun onDestroy() {
        Log.d(TAG, "Service onDestroy")
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        Log.d(TAG, "Service onTrimMemory: level=$level")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            WallpaperCache.clear()
        }
    }

    inner class WallFlipEngine : Engine() {
        private var lastDrawnSource: WallpaperSource? = null
        private var lastDrawnBitmap: Bitmap? = null
        private var hasDrawnSuccessfully = false

        private val updateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                Log.d(TAG, "updateReceiver: Broadcast received, action=${intent.action}")
                if (intent.action == LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED) {
                    val timestamp = intent.getLongExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, 0)
                    Log.d(TAG, "updateReceiver: Triggering wallpaper reload, timestamp=$timestamp")
                    hasDrawnSuccessfully = false
                    lastDrawnSource = null
                    lastDrawnBitmap = null
                    scope.launch { loadAndDrawWallpaper() }
                }
            }
        }

        private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        private val imageLoader = ImageLoader(this@WallFlipLiveWallpaperService)

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            Log.d(TAG, "onCreate: Engine created, Process=${android.os.Process.myPid()}")

            // 注册 BroadcastReceiver
            val filter = LiveWallpaperUpdateReceiver.createIntentFilter()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                this@WallFlipLiveWallpaperService.registerReceiver(
                    updateReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
                )
            } else {
                this@WallFlipLiveWallpaperService.registerReceiver(updateReceiver, filter)
            }
            Log.d(TAG, "onCreate: BroadcastReceiver registered")
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            Log.d(TAG, "onSurfaceCreated: Surface created")
            scope.launch { loadAndDrawWallpaper() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            Log.d(TAG, "onSurfaceChanged: format=$format, width=$width, height=$height")
            scope.launch { loadAndDrawWallpaper() }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            Log.d(TAG, "onVisibilityChanged: visible=$visible")
            if (visible) {
                if (isPreview || !hasDrawnSuccessfully) {
                    Log.d(TAG, "onVisibilityChanged: First draw or preview mode, full load")
                    scope.launch { loadAndDrawWallpaper() }
                    return
                }

                scope.launch {
                    val currentSource = withContext(Dispatchers.IO) {
                        LiveWallpaperState.getCurrentWallpaper(this@WallFlipLiveWallpaperService)
                    }

                    if (currentSource == lastDrawnSource &&
                        lastDrawnBitmap != null &&
                        !lastDrawnBitmap!!.isRecycled) {
                        Log.d(TAG, "onVisibilityChanged: Source unchanged, fast redraw")
                        drawCachedBitmap()
                    } else {
                        Log.d(TAG, "onVisibilityChanged: Source changed or cache invalid, full load")
                        loadAndDrawWallpaper()
                    }
                }
            }
        }

        override fun onDestroy() {
            Log.d(TAG, "onDestroy: Engine destroyed")
            try {
                this@WallFlipLiveWallpaperService.unregisterReceiver(updateReceiver)
                Log.d(TAG, "onDestroy: BroadcastReceiver unregistered")
            } catch (e: Exception) {
                Log.e(TAG, "onDestroy: Failed to unregister receiver", e)
            }
            scope.cancel()
            WallpaperCache.clear()
            lastDrawnSource = null
            lastDrawnBitmap = null
            hasDrawnSuccessfully = false
            super.onDestroy()
        }

        private suspend fun loadAndDrawWallpaper() {
            Log.d(TAG, "loadAndDrawWallpaper: Starting, isPreview=$isPreview")

            // 预览模式下直接画 placeholder，不走数据加载
            if (isPreview) {
                withContext(Dispatchers.Main) {
                    val holder = surfaceHolder
                    val canvas = holder.lockCanvas() ?: return@withContext
                    try {
                        drawPlaceholder(canvas)
                    } finally {
                        holder.unlockCanvasAndPost(canvas)
                    }
                }
                return
            }

            // 在 IO 线程加载图片
            val bitmap = withContext(Dispatchers.IO) {
                val source = LiveWallpaperState.getCurrentWallpaper(this@WallFlipLiveWallpaperService)

                if (source == null) {
                    Log.w(TAG, "loadAndDrawWallpaper: No wallpaper source, will draw placeholder")
                    return@withContext null
                }

                Log.d(TAG, "loadAndDrawWallpaper: Loading source=$source")

                var cachedBitmap = WallpaperCache.get(source)
                if (cachedBitmap == null) {
                    cachedBitmap = try {
                        when (source) {
                            is WallpaperSource.LocalImage -> loadLocalImage(source)
                            is WallpaperSource.NetworkImage -> loadNetworkImage(source)
                            is WallpaperSource.SolidColor -> createSolidColorBitmap(source)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "loadAndDrawWallpaper: Failed to load image", e)
                        createFallbackBitmap()
                    }
                    WallpaperCache.put(source, cachedBitmap)
                }
                cachedBitmap
            }

            // 在主线程绘制，带重试机制
            withContext(Dispatchers.Main) {
                var retryCount = 0
                val maxRetries = 3

                while (retryCount < maxRetries) {
                    val holder = surfaceHolder
                    var canvas: Canvas? = null

                    try {
                        canvas = holder.lockCanvas()
                        if (canvas == null) {
                            Log.w(TAG, "loadAndDrawWallpaper: Canvas is null, retry $retryCount/$maxRetries")
                            retryCount++
                            kotlinx.coroutines.delay(100)
                            continue
                        }

                        if (bitmap != null) {
                            drawBitmapToCanvas(canvas, bitmap)
                            Log.d(TAG, "loadAndDrawWallpaper: Drew bitmap successfully")
                        } else {
                            drawPlaceholder(canvas)
                            Log.d(TAG, "loadAndDrawWallpaper: Drew placeholder")
                        }

                        if (bitmap != null) {
                            lastDrawnSource = withContext(Dispatchers.IO) {
                                LiveWallpaperState.getCurrentWallpaper(this@WallFlipLiveWallpaperService)
                            }
                            lastDrawnBitmap = bitmap
                            hasDrawnSuccessfully = true
                            Log.d(TAG, "loadAndDrawWallpaper: Updated last drawn state")
                        }

                        return@withContext

                    } catch (e: Exception) {
                        Log.e(TAG, "loadAndDrawWallpaper: Failed to draw, retry $retryCount/$maxRetries", e)
                        retryCount++
                        kotlinx.coroutines.delay(100)
                    } finally {
                        canvas?.let {
                            try {
                                holder.unlockCanvasAndPost(it)
                            } catch (e: Exception) {
                                Log.e(TAG, "loadAndDrawWallpaper: Failed to unlock canvas", e)
                            }
                        }
                    }
                }

                Log.e(TAG, "loadAndDrawWallpaper: Failed after $maxRetries retries")
            }
        }

        private fun drawBitmapToCanvas(canvas: Canvas, bitmap: Bitmap) {
            canvas.drawColor(Color.BLACK)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val canvasWidth = canvas.width.toFloat()
            val canvasHeight = canvas.height.toFloat()
            val scale = maxOf(
                canvasWidth / bitmap.width,
                canvasHeight / bitmap.height
            )

            val scaledWidth = bitmap.width * scale
            val scaledHeight = bitmap.height * scale
            val left = (canvasWidth - scaledWidth) / 2
            val top = (canvasHeight - scaledHeight) / 2

            val destRect = RectF(left, top, left + scaledWidth, top + scaledHeight)
            canvas.drawBitmap(bitmap, null, destRect, paint)
        }

        private suspend fun drawCachedBitmap() {
            withContext(Dispatchers.Main) {
                val bitmap = lastDrawnBitmap ?: return@withContext
                if (bitmap.isRecycled) {
                    Log.w(TAG, "drawCachedBitmap: Bitmap recycled, fallback to full load")
                    loadAndDrawWallpaper()
                    return@withContext
                }

                val holder = surfaceHolder
                var canvas: Canvas? = null
                try {
                    canvas = holder.lockCanvas()
                    if (canvas == null) {
                        Log.w(TAG, "drawCachedBitmap: Canvas is null")
                        return@withContext
                    }

                    drawBitmapToCanvas(canvas, bitmap)
                    Log.d(TAG, "drawCachedBitmap: Fast redraw completed")
                } catch (e: Exception) {
                    Log.e(TAG, "drawCachedBitmap: Failed to draw", e)
                } finally {
                    canvas?.let {
                        try {
                            holder.unlockCanvasAndPost(it)
                        } catch (e: Exception) {
                            Log.e(TAG, "drawCachedBitmap: Failed to unlock canvas", e)
                        }
                    }
                }
            }
        }

        private suspend fun loadLocalImage(source: WallpaperSource.LocalImage): Bitmap {
            // 对于 Photo Picker URI，需要特殊处理权限问题
            val isPickerUri = source.uri.authority == "media" && source.uri.path?.contains("picker") == true

            // 如果是 Photo Picker URI，先复制到内部存储
            val actualUri = if (isPickerUri) {
                Log.w(TAG, "loadLocalImage: Detected Photo Picker URI, copying to internal storage: ${source.uri}")
                withContext(Dispatchers.IO) {
                    val copiedUri = ImageHelper.copyImageToInternalStorage(
                        this@WallFlipLiveWallpaperService,
                        source.uri
                    )
                    if (copiedUri != null) {
                        Log.i(TAG, "loadLocalImage: Successfully copied to internal storage: $copiedUri")
                        // TODO: 更新数据库中的 URI（需要访问 repository）
                        copiedUri
                    } else {
                        Log.e(TAG, "loadLocalImage: Failed to copy to internal storage, will try original URI")
                        source.uri
                    }
                }
            } else {
                source.uri
            }

            val request = ImageRequest.Builder(this@WallFlipLiveWallpaperService)
                .data(actualUri)
                .memoryCachePolicy(coil3.request.CachePolicy.DISABLED)  // 禁用内存缓存，避免 recycled bitmap
                .diskCachePolicy(coil3.request.CachePolicy.DISABLED)    // 禁用磁盘缓存
                .build()

            val result = imageLoader.execute(request)
            if (result is SuccessResult) {
                val rawBitmap = result.image.toBitmap()
                if (rawBitmap == null) {
                    Log.e(TAG, "loadLocalImage: Failed to convert image to bitmap")
                    throw IllegalStateException("Failed to convert image to bitmap")
                }

                Log.d(TAG, "loadLocalImage: Loaded bitmap ${rawBitmap.width}x${rawBitmap.height}, config=${rawBitmap.config}")

                // Convert hardware bitmap to software bitmap if needed
                val softwareBitmap = if (rawBitmap.config == Bitmap.Config.HARDWARE) {
                    Log.d(TAG, "loadLocalImage: Converting HARDWARE bitmap to ARGB_8888")
                    try {
                        // 使用 copy() 方法，如果失败则使用 Canvas 方法
                        rawBitmap.copy(Bitmap.Config.ARGB_8888, false)?.also {
                            // copy 成功，不需要回收原 bitmap（Coil 会管理）
                            Log.d(TAG, "loadLocalImage: Successfully copied HARDWARE bitmap")
                        } ?: run {
                            Log.w(TAG, "loadLocalImage: copy() returned null, bitmap may be recycled")
                            throw IllegalStateException("Failed to copy HARDWARE bitmap")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "loadLocalImage: Failed to copy HARDWARE bitmap", e)
                        throw e
                    }
                } else {
                    rawBitmap
                }

                val wallpaperManager = WallpaperManager.getInstance(this@WallFlipLiveWallpaperService)
                val targetWidth = wallpaperManager.desiredMinimumWidth.takeIf { it > 0 } ?: 1080
                val targetHeight = wallpaperManager.desiredMinimumHeight.takeIf { it > 0 } ?: 1920

                Log.d(TAG, "loadLocalImage: Target size ${targetWidth}x${targetHeight}")

                val isPortrait = targetHeight >= targetWidth  // 改为 >= 以支持正方形屏幕
                val transform = if (isPortrait) source.portraitTransform else source.landscapeTransform

                Log.d(TAG, "loadLocalImage: Applying transform - isPortrait=$isPortrait, scale=${transform.scale}, offsetX=${transform.offsetX}, offsetY=${transform.offsetY}, rotation=${transform.rotationDegrees}, blur=${transform.blurRadius}, brightness=${transform.brightness}")

                val renderedBitmap = WallpaperRenderer.renderBitmap(
                    source = softwareBitmap,
                    targetWidth = targetWidth,
                    targetHeight = targetHeight,
                    transform = transform
                )

                // Only recycle if renderBitmap created a new bitmap
                if (renderedBitmap !== softwareBitmap) {
                    softwareBitmap.recycle()
                    Log.d(TAG, "loadLocalImage: Recycled source bitmap after rendering")
                }

                Log.d(TAG, "loadLocalImage: Rendered bitmap ${renderedBitmap.width}x${renderedBitmap.height}")
                return renderedBitmap
            } else {
                val errorMsg = when (result) {
                    is coil3.request.ErrorResult -> {
                        val error = result.throwable
                        if (error.message?.contains("permission") == true && isPickerUri) {
                            "Photo Picker URI 权限问题。请在应用设置中使用「从相册选择」而不是「照片选择器」，或者重新选择图片。"
                        } else {
                            "Error: ${error.message}"
                        }
                    }
                    else -> "Unknown result type: ${result::class.simpleName}"
                }
                Log.e(TAG, "loadLocalImage: Failed to load image - $errorMsg")
                throw IllegalStateException("Failed to load local image: $errorMsg")
            }
        }

        private suspend fun loadNetworkImage(source: WallpaperSource.NetworkImage): Bitmap {
            val request = ImageRequest.Builder(this@WallFlipLiveWallpaperService)
                .data(source.url)
                .build()

            return withTimeout(45000L) {
                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    val rawBitmap = result.image.toBitmap()
                        ?: throw IllegalStateException("Failed to convert image to bitmap")

                    // Convert hardware bitmap to software bitmap if needed
                    if (rawBitmap.config == Bitmap.Config.HARDWARE) {
                        rawBitmap.copy(Bitmap.Config.ARGB_8888, false).also {
                            rawBitmap.recycle()
                        }
                    } else {
                        rawBitmap
                    }
                } else {
                    throw IllegalStateException("Failed to load network image")
                }
            }
        }

        private fun createSolidColorBitmap(source: WallpaperSource.SolidColor): Bitmap {
            val width = 1080
            val height = 1920
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint().apply {
                color = source.color
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            return bitmap
        }

        private fun createFallbackBitmap(): Bitmap {
            val width = 1080
            val height = 1920
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.BLACK)
            return bitmap
        }

        private fun drawPlaceholder(canvas: Canvas) {
            Log.d(TAG, "drawPlaceholder: Drawing placeholder")

            // 绘制渐变背景
            canvas.drawColor(Color.parseColor("#1A1A1A"))

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                alpha = 180
            }

            val centerX = canvas.width / 2f
            val centerY = canvas.height / 2f

            // 绘制应用名称
            paint.textSize = 72f
            canvas.drawText("WallFlip", centerX, centerY - 40, paint)

            // 绘制提示信息
            paint.textSize = 36f
            paint.alpha = 120
            canvas.drawText("Live Wallpaper", centerX, centerY + 40, paint)
            canvas.drawText("在应用中创建规则后", centerX, centerY + 100, paint)
            canvas.drawText("壁纸将自动显示在这里", centerX, centerY + 150, paint)
        }
    }
}