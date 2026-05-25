package com.xz.wallflip.domain.livewallpaper

import android.app.KeyguardManager
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume

class WallFlipLiveWallpaperService : WallpaperService() {
    companion object {
        private const val TAG = "WallFlipLiveWallpaper"
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service onCreate")
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        Log.d(TAG, "onConfigurationChanged: New config received")

        val isDarkMode = (newConfig.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

        CoroutineScope(Dispatchers.Main + SupervisorJob()).launch {
            try {
                val app = applicationContext as com.xz.wallflip.WallFlipApp
                val repository = app.repository
                val scheduler = app.scheduler

                // 如果检测到屏幕旋转或系统配置变化，重新应用所有已启用的规则
                // 这样可以确保根据新的屏幕尺寸选择正确的 portrait/landscape 变换，以及响应深色模式变化
                withContext(Dispatchers.IO) {
                    repository.getEnabledRules()
                        .forEach { scheduler.scheduleRule(it, applyImmediately = true, isDarkOverride = isDarkMode) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "onConfigurationChanged: Failed to update wallpaper", e)
            }
        }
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
        private var renderJob: kotlinx.coroutines.Job? = null

        @Volatile
        private var isLockScreenVisible = false

        @Volatile
        private var cachedLockSource: WallpaperSource? = null
        @Volatile
        private var cachedDesktopSource: WallpaperSource? = null

        private fun startRender(providedSource: WallpaperSource? = null) {
            renderJob?.cancel()
            renderJob = scope.launch { loadAndDrawWallpaper(providedSource) }
        }

        private fun startRenderForCurrentSurface() {
            renderJob?.cancel()
            renderJob = scope.launch {
                val source = if (isLockScreenVisible) {
                    cachedLockSource
                        ?: LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
                } else {
                    cachedDesktopSource
                        ?: LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
                }
                loadAndDrawWallpaper(source)
            }
        }

        private val updateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                Log.d(TAG, "updateReceiver: Broadcast received, action=${intent.action}")
                if (intent.action == LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED) {
                    val timestamp = intent.getLongExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, 0)
                    val desktopJson = intent.getStringExtra(LiveWallpaperUpdateReceiver.EXTRA_WALLPAPER_SOURCE_JSON)
                    val lockJson = intent.getStringExtra(LiveWallpaperUpdateReceiver.EXTRA_LOCK_WALLPAPER_SOURCE_JSON)
                    Log.d(TAG, "updateReceiver: timestamp=$timestamp, hasDesktop=${desktopJson != null}, hasLock=${lockJson != null}")

                    if (desktopJson != null) {
                        try { cachedDesktopSource = json.decodeFromString<WallpaperSource>(desktopJson) } catch (_: Exception) {}
                    }
                    if (lockJson != null) {
                        try { cachedLockSource = json.decodeFromString<WallpaperSource>(lockJson) } catch (_: Exception) {}
                    }

                    startRenderForCurrentSurface()
                }
            }
        }

        private val screenStateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        Log.d(TAG, "screenStateReceiver: SCREEN_OFF -> lock screen")
                        isLockScreenVisible = true
                        startRenderForCurrentSurface()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                        isLockScreenVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            km.isKeyguardLocked
                        } else {
                            @Suppress("DEPRECATION")
                            km.isKeyguardLocked
                        }
                        Log.d(TAG, "screenStateReceiver: SCREEN_ON -> isLocked=$isLockScreenVisible")
                        startRenderForCurrentSurface()
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        Log.d(TAG, "screenStateReceiver: USER_PRESENT -> desktop")
                        isLockScreenVisible = false
                        startRenderForCurrentSurface()
                    }
                }
            }
        }

        private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        private val imageLoader = ImageLoader(this@WallFlipLiveWallpaperService)
        private val sharedPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            Log.d(TAG, "onCreate: Engine created, Process=${android.os.Process.myPid()}")

            // 初始化锁屏状态
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            isLockScreenVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                km.isKeyguardLocked
            } else {
                @Suppress("DEPRECATION")
                km.isKeyguardLocked
            }
            Log.d(TAG, "onCreate: initial isLockScreenVisible=$isLockScreenVisible")

            // 注册 wallpaper update BroadcastReceiver
            val updateFilter = LiveWallpaperUpdateReceiver.createIntentFilter()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                this@WallFlipLiveWallpaperService.registerReceiver(
                    updateReceiver, updateFilter, Context.RECEIVER_NOT_EXPORTED
                )
            } else {
                this@WallFlipLiveWallpaperService.registerReceiver(updateReceiver, updateFilter)
            }

            // 注册屏幕状态 BroadcastReceiver
            val screenFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                this@WallFlipLiveWallpaperService.registerReceiver(
                    screenStateReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED
                )
            } else {
                this@WallFlipLiveWallpaperService.registerReceiver(screenStateReceiver, screenFilter)
            }
            Log.d(TAG, "onCreate: BroadcastReceivers registered")
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            Log.d(TAG, "onSurfaceCreated: Surface created")
            startRenderForCurrentSurface()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            Log.d(TAG, "onSurfaceChanged: format=$format, width=$width, height=$height")
            startRenderForCurrentSurface()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            Log.d(TAG, "onVisibilityChanged: visible=$visible")
            if (visible) {
                // 清除上一次的缓存 bitmap，确保亮屏第一帧瞬间绘制，不播放过渡动画。
                // 熄屏时 loadAndDrawWallpaper 因 !isVisible 跳过了绘制，
                // lastDrawnBitmap 仍残留着熄屏前的旧图（如桌面壁纸），
                // 亮屏时新旧图不同会触发 1000ms 渐变，用户看到闪烁。
                lastDrawnBitmap = null

                // 实时查询 KeyguardManager，不依赖广播中缓存的旧值
                // 广播投递是异步的，onVisibilityChanged 作为同步回调总是先到达，
                // 等待广播更新 isLockScreenVisible 会导致渲染错误的壁纸（闪烁）
                val wasLockScreen = isLockScreenVisible
                val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                isLockScreenVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    km.isKeyguardLocked
                } else {
                    @Suppress("DEPRECATION")
                    km.isKeyguardLocked
                }
                val surfaceSwitched = wasLockScreen != isLockScreenVisible
                Log.d(TAG, "onVisibilityChanged: isLockScreenVisible=$isLockScreenVisible (was=$wasLockScreen, switched=$surfaceSwitched)")

                if (isPreview || !hasDrawnSuccessfully || surfaceSwitched) {
                    Log.d(TAG, "onVisibilityChanged: Full load (preview=$isPreview, first=${!hasDrawnSuccessfully}, switched=$surfaceSwitched)")
                    startRenderForCurrentSurface()
                    return
                }

                renderJob?.cancel()
                renderJob = scope.launch {
                    val currentSource = withContext(Dispatchers.IO) {
                        if (isLockScreenVisible) {
                            cachedLockSource
                                ?: LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
                        } else {
                            cachedDesktopSource
                                ?: LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
                        }
                    }

                    if (currentSource == lastDrawnSource &&
                        lastDrawnBitmap != null &&
                        !lastDrawnBitmap!!.isRecycled) {
                        Log.d(TAG, "onVisibilityChanged: Source unchanged, fast redraw")
                        drawCachedBitmap()
                    } else {
                        Log.d(TAG, "onVisibilityChanged: Source changed or cache invalid, full load")
                        loadAndDrawWallpaper(currentSource)
                    }
                }
            }
        }

        override fun onDestroy() {
            Log.d(TAG, "onDestroy: Engine destroyed")
            try {
                this@WallFlipLiveWallpaperService.unregisterReceiver(updateReceiver)
            } catch (_: Exception) {}
            try {
                this@WallFlipLiveWallpaperService.unregisterReceiver(screenStateReceiver)
            } catch (_: Exception) {}
            Log.d(TAG, "onDestroy: BroadcastReceivers unregistered")
            scope.cancel()
            WallpaperCache.clear()
            lastDrawnSource = null
            lastDrawnBitmap = null
            hasDrawnSuccessfully = false
            isLockScreenVisible = false
            cachedLockSource = null
            cachedDesktopSource = null
            super.onDestroy()
        }

        private suspend fun loadAndDrawWallpaper(providedSource: WallpaperSource? = null) {
            Log.d(TAG, "loadAndDrawWallpaper: Starting, isPreview=$isPreview, hasProvidedSource=${providedSource != null}")

            // 在 IO 线程加载图片
            val bitmap = withContext(Dispatchers.IO) {
                val source = providedSource ?: if (isLockScreenVisible) {
                    cachedLockSource ?: LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
                } else {
                    cachedDesktopSource ?: LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
                }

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
                        val sourceType = source::class.simpleName
                        val detail = when (source) {
                            is WallpaperSource.LocalImage -> "uri=${source.uri}"
                            is WallpaperSource.NetworkImage -> "url=${source.url}"
                            is WallpaperSource.SolidColor -> "color=#${Integer.toHexString(source.color)}"
                        }
                        Log.e(TAG, "loadAndDrawWallpaper: Failed to load $sourceType ($detail): ${e::class.simpleName} - ${e.message}", e)
                        createFallbackBitmap()
                    }
                    WallpaperCache.put(source, cachedBitmap)
                }
                cachedBitmap
            }

            // 在主线程绘制
            withContext(Dispatchers.Main) {
                if (!isVisible && hasDrawnSuccessfully) {
                    Log.d(TAG, "loadAndDrawWallpaper: Engine is hidden, skipping draw to preserve animation state for later.")
                    return@withContext
                }

                val oldBitmap = lastDrawnBitmap
                val canAnimate = oldBitmap != null && !oldBitmap.isRecycled && 
                               oldBitmap != bitmap && bitmap != null && isVisible

                if (canAnimate) {
                    try {
                        Log.d(TAG, "loadAndDrawWallpaper: Starting transition animation from $oldBitmap to $bitmap")
                        animateTransition(oldBitmap!!, bitmap!!)
                        Log.d(TAG, "loadAndDrawWallpaper: Transition animation completed")
                    } catch (e: Exception) {
                        Log.e(TAG, "loadAndDrawWallpaper: Animation failed, falling back to instant draw", e)
                        drawSingleFrame(bitmap)
                    }
                } else {
                    Log.d(TAG, "loadAndDrawWallpaper: Instant draw (no animation needed or not visible). isVisible=$isVisible, hasOld=${oldBitmap != null}")
                    drawSingleFrame(bitmap)
                }

                if (bitmap != null) {
                    lastDrawnSource = providedSource ?: withContext(Dispatchers.IO) {
                        if (isLockScreenVisible) {
                            cachedLockSource
                                ?: LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
                        } else {
                            cachedDesktopSource
                                ?: LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
                        }
                    }
                    lastDrawnBitmap = bitmap
                    hasDrawnSuccessfully = true
                    Log.d(TAG, "loadAndDrawWallpaper: Updated last drawn state")
                }
            }
        }

        private suspend fun drawSingleFrame(bitmap: Bitmap?) {
            var retryCount = 0
            val maxRetries = 3

            while (retryCount < maxRetries) {
                val holder = surfaceHolder
                var canvas: Canvas? = null

                try {
                    canvas = holder.lockCanvas()
                    if (canvas == null) {
                        retryCount++
                        kotlinx.coroutines.delay(100)
                        continue
                    }

                    if (bitmap != null) {
                        drawBitmapToCanvas(canvas, bitmap)
                    } else {
                        drawPlaceholder(canvas)
                    }
                    return
                } catch (e: Exception) {
                    Log.e(TAG, "drawSingleFrame: Failed to draw, retry $retryCount/$maxRetries", e)
                    retryCount++
                    kotlinx.coroutines.delay(100)
                } finally {
                    canvas?.let {
                        try {
                            holder.unlockCanvasAndPost(it)
                        } catch (e: Exception) {
                            Log.e(TAG, "drawSingleFrame: Failed to unlock canvas", e)
                        }
                    }
                }
            }
        }

        private suspend fun animateTransition(oldBitmap: Bitmap, newBitmap: Bitmap) = suspendCancellableCoroutine<Unit> { continuation ->
            val holder = surfaceHolder
            val canvasWidth = holder.surfaceFrame.width().toFloat()
            val canvasHeight = holder.surfaceFrame.height().toFloat()

            if (canvasWidth <= 0 || canvasHeight <= 0) {
                if (continuation.isActive) continuation.resume(Unit)
                return@suspendCancellableCoroutine
            }

            // 预先计算位置，避免在循环中计算
            val oldRect = calculateFitRect(canvasWidth, canvasHeight, oldBitmap.width.toFloat(), oldBitmap.height.toFloat())
            val newRect = calculateFitRect(canvasWidth, canvasHeight, newBitmap.width.toFloat(), newBitmap.height.toFloat())

            val animator = android.animation.ValueAnimator.ofInt(0, 255)
            animator.duration = 1000L // 延长到 1s，方便观察
            animator.interpolator = android.view.animation.DecelerateInterpolator()

            animator.addUpdateListener { anim ->
                val alpha = anim.animatedValue as Int
                if (alpha % 50 == 0) Log.v(TAG, "animateTransition: alpha=$alpha")
                var canvas: Canvas? = null
                try {
                    // 对于 Live Wallpaper，lockCanvas 更加可靠
                    canvas = holder.lockCanvas()

                    if (canvas != null) {
                        // 1. 清底
                        canvas.drawColor(Color.BLACK)

                        // 2. 画旧图 (不透明)
                        sharedPaint.alpha = 255
                        canvas.drawBitmap(oldBitmap, null, oldRect, sharedPaint)

                        // 3. 画新图 (渐变)
                        sharedPaint.alpha = alpha
                        canvas.drawBitmap(newBitmap, null, newRect, sharedPaint)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "animateTransition: Failed to draw frame", e)
                } finally {
                    canvas?.let {
                        try {
                            holder.unlockCanvasAndPost(it)
                        } catch (e: Exception) {
                            // ignore
                        }
                    }
                }
            }

            animator.addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
            })

            continuation.invokeOnCancellation {
                animator.cancel()
            }

            animator.start()
        }

        private fun calculateFitRect(canvasWidth: Float, canvasHeight: Float, bitmapWidth: Float, bitmapHeight: Float): RectF {
            val scale = maxOf(canvasWidth / bitmapWidth, canvasHeight / bitmapHeight)
            val scaledWidth = bitmapWidth * scale
            val scaledHeight = bitmapHeight * scale
            val left = (canvasWidth - scaledWidth) / 2
            val top = (canvasHeight - scaledHeight) / 2
            return RectF(left, top, left + scaledWidth, top + scaledHeight)
        }

        private fun drawBitmapToCanvas(canvas: Canvas, bitmap: Bitmap, clearBackground: Boolean = true, alpha: Int = 255) {
            if (clearBackground) {
                canvas.drawColor(Color.BLACK)
            }
            sharedPaint.alpha = alpha

            val canvasWidth = canvas.width.toFloat()
            val canvasHeight = canvas.height.toFloat()
            val rect = calculateFitRect(canvasWidth, canvasHeight, bitmap.width.toFloat(), bitmap.height.toFloat())

            canvas.drawBitmap(bitmap, null, rect, sharedPaint)
        }
        private suspend fun drawCachedBitmap() {
            withContext(Dispatchers.Main) {
                val bitmap = lastDrawnBitmap ?: return@withContext
                if (bitmap.isRecycled) {
                    Log.w(TAG, "drawCachedBitmap: Bitmap recycled, fallback to full load")
                    loadAndDrawWallpaper()
                    return@withContext
                }
                drawSingleFrame(bitmap)
                Log.d(TAG, "drawCachedBitmap: Fast redraw completed")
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

                // 优先用 surface 实际尺寸判断方向，比 desiredMinimumWidth/Height 更可靠（平板横屏时后者可能仍返回竖屏值）
                val surfaceFrame = surfaceHolder.surfaceFrame
                val surfaceWidth = surfaceFrame.width().takeIf { it > 0 }
                val surfaceHeight = surfaceFrame.height().takeIf { it > 0 }
                val wallpaperManager = WallpaperManager.getInstance(this@WallFlipLiveWallpaperService)
                val targetWidth = surfaceWidth ?: wallpaperManager.desiredMinimumWidth.takeIf { it > 0 } ?: 1080
                val targetHeight = surfaceHeight ?: wallpaperManager.desiredMinimumHeight.takeIf { it > 0 } ?: 1920

                Log.d(TAG, "loadLocalImage: Target size ${targetWidth}x${targetHeight} (surface=${surfaceWidth}x${surfaceHeight})")

                val isPortrait = targetHeight >= targetWidth
                val transform = if (isPortrait) source.portraitTransform else source.landscapeTransform
                
                // 🌟 核心优化：优先检查是否有对应的磁盘渲染缓存
                val cachePath = if (isPortrait) source.renderedCachePath else source.renderedLandscapeCachePath
                if (!cachePath.isNullOrBlank()) {
                    val cacheFile = java.io.File(cachePath)
                    if (cacheFile.exists()) {
                        Log.i(TAG, "loadLocalImage: Cache hit! Loading rendered bitmap from $cachePath")
                        try {
                            android.graphics.BitmapFactory.decodeFile(cachePath)?.let { cachedBitmap ->
                                // 已经渲染好的图不需要再次 renderBitmap，源图可以回收
                                if (softwareBitmap !== rawBitmap) {
                                    softwareBitmap.recycle()
                                }
                                rawBitmap.recycle()
                                return cachedBitmap
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "loadLocalImage: Failed to load cache file, falling back to renderer", e)
                        }
                    }
                }

                Log.d(TAG, "loadLocalImage: Cache miss, starting renderer. Transform: blur=${transform.blurRadius}, brightness=${transform.brightness}")

                val density = resources.displayMetrics.density
                val renderedBitmap = WallpaperRenderer.renderBitmap(
                    source = softwareBitmap,
                    targetWidth = targetWidth,
                    targetHeight = targetHeight,
                    transform = transform,
                    density = density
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
            canvas.drawColor(Color.parseColor("#1A1A1A"))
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