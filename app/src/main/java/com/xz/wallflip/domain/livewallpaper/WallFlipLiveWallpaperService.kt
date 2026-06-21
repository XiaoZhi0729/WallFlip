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
import android.media.MediaPlayer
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume

internal fun hasPlayableVideoWallpaperFields(
    isVideoWallpaper: Boolean,
    livePhotoEnabled: Boolean,
    livePhotoVideoFileName: String?
): Boolean = isVideoWallpaper && livePhotoEnabled && livePhotoVideoFileName != null

internal fun WallpaperSource?.isPlayableVideoWallpaper(): Boolean =
    this is WallpaperSource.LocalImage &&
        hasPlayableVideoWallpaperFields(isVideoWallpaper, livePhotoEnabled, livePhotoVideoFileName)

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
        private var skipTransitionOnNextDraw = false
        @Volatile private var activeJob: kotlinx.coroutines.Job? = null
        @Volatile private var livePhotoJob: kotlinx.coroutines.Job? = null

        @Volatile private var isVideoPlaying: Boolean = false
        @Volatile private var shouldPlayLivePhoto: Boolean = false
        @Volatile private var currentStaticBitmap: Bitmap? = null
        @Volatile private var isLockScreenVisible = false
        @Volatile private var isFinishingLockPhotoOnDesktop: Boolean = false
        // 标识本次亮屏已由 onVisibilityChanged(true)（同步、必达）接管渲染+播放，
        // SCREEN_ON 广播（异步后到）据此跳过重复渲染，避免 cancel 正在播放的视频再重画尾帧封面。
        @Volatile private var wakeHandledByVisibility = false
        @Volatile private var cachedLockSource: WallpaperSource? = null
        @Volatile private var cachedDesktopSource: WallpaperSource? = null

        private val engineId = Integer.toHexString(System.identityHashCode(this))
        @Volatile private var wallpaperFlags: Int = 0
        @Volatile private var keyguardPollJob: kotlinx.coroutines.Job? = null

        private var mediaPlayer: MediaPlayer? = null
        @Volatile private var videoGlPlayer: VideoGlPlayer? = null
        private var glThread: WallpaperGlThread? = null

        private fun flagsStr(): String =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                getWallpaperFlags().toString() else "n/a"

        // true = 锁屏 surface, false = 桌面 surface, null = 合并/未知 → 回退 keyguard
        private fun effectiveLockSurface(): Boolean? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
            val f = wallpaperFlags.takeIf { it != 0 } ?: getWallpaperFlags()
            val lock = f and WallpaperManager.FLAG_LOCK != 0
            val sys = f and WallpaperManager.FLAG_SYSTEM != 0
            return when {
                lock && !sys -> true
                sys && !lock -> false
                else -> null            // 同时含两 flag，或 0/未知
            }
        }

        private fun resolveIsLock(): Boolean = effectiveLockSurface() ?: isLockScreenVisible

        // 设备是否处于「安全锁定」态（设置了 PIN/图案/密码/生物且尚未解锁）。
        // 与 isKeyguardLocked 的区别：
        //  - isKeyguardLocked 在不安全滑动锁/无锁屏设备上、以及亮屏解锁瞬间会瞬时返回 true，
        //    据此渲染会先闪一帧锁屏壁纸再纠正为桌面；
        //  - isDeviceLocked 仅在「真正需要凭据解锁、锁屏会持续呈现给用户」时为 true，无此瞬时假阳性。
        // 用于亮屏/可见时判定是否应渲染锁屏壁纸：非安全锁定 → 直接渲染桌面，消除闪现。
        private fun isDeviceSecurelyLocked(): Boolean {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            // 🌟 核心优化：结合 isKeyguardLocked 和 isDeviceLocked。
            // 在指纹解锁瞬间，isDeviceLocked 会率先变为 false，而 Keyguard 视图可能还在消失过程中（isKeyguardLocked 为 true）。
            // 此时判定为「非安全锁定」并立即显示桌面壁纸，可以实现“直接进入桌面”的视觉效果。
            return km.isKeyguardLocked && km.isDeviceLocked
        }

        // 设备是否配置了安全锁（PIN/图案/密码/生物）。这是稳定的「配置级」信号，
        // 不随当前是否已锁定而瞬时抖动（区别于 isKeyguardLocked / isDeviceLocked）。
        // 用于息屏时预测「下次亮屏是否会先呈现锁屏」：安全设备亮屏必先显示锁屏，
        // 故息屏时即便此刻尚未锁定，也应把锁屏壁纸预渲染进 surface 缓冲，
        // 否则亮屏先显示旧桌面缓冲 → 出现「桌面壁纸过渡到锁屏壁纸」的闪屏。
        private fun isDeviceSecure(): Boolean {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            return km.isDeviceSecure
        }

        // ColorOS 直接滑动解锁时不发 USER_PRESENT 也不触发 onVisibilityChanged，
        // 此轮询在亮屏+锁屏期间以 ~300ms 间隔检测 keyguard 变化，一旦解锁立即切桌面壁纸。
        // 正常收到 USER_PRESENT 的设备（如小米）先走广播路径并 stop 轮询，不会重复渲染。
        private fun startKeyguardPolling() {
            keyguardPollJob?.cancel()
            keyguardPollJob = scope.launch {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                // 上限 ~2 分钟（400 次）防止用户长时间停留锁屏 / AOD 时无限轮询耗电；
                // 正常息屏 (SCREEN_OFF) 或解锁会更早停止。
                var remaining = 400
                while (isActive && remaining-- > 0) {
                    kotlinx.coroutines.delay(300)
                    if (!km.isKeyguardLocked) {
                        Log.d(TAG, "[$engineId] keyguardPoll: unlock detected!")
                        handleUnlockToDesktop()
                        return@launch
                    }
                }
                Log.d(TAG, "[$engineId] keyguardPoll: stopped (timeout or cancelled)")
            }
        }

        private fun stopKeyguardPolling() {
            keyguardPollJob?.cancel()
            keyguardPollJob = null
        }

        // 解锁进桌面的统一入口，被 USER_PRESENT 广播与 keyguard 轮询共享。
        private fun handleUnlockToDesktop() {
            stopKeyguardPolling()
            // 恢复状态门槛，防止重复渲染（解决壁纸连续切换两次的问题）
            if (!isLockScreenVisible) return
            
            Log.d(TAG, "[$engineId] handleUnlockToDesktop: Definitive desktop transition")
            isLockScreenVisible = false
            wakeHandledByVisibility = true 
            // 🌟 找回动画：不再强制跳过过度动画。解锁时将通过 loadAndDrawWallpaper
            // 正常触发 400ms 的淡入淡出，确保视觉连贯性。
            startRenderForCurrentSurface(playLivePhoto = true)
        }

        private fun startRender(providedSource: WallpaperSource? = null) {
            val jobToWait = livePhotoJob
            activeJob?.cancel()
            livePhotoJob?.cancel()
            livePhotoJob = null
            activeJob = scope.launch {
                jobToWait?.join()
                if (!coroutineContext.isActive) return@launch
                isVideoPlaying = false
                currentStaticBitmap = null
                loadAndDrawWallpaper(providedSource)
            }
        }

        private fun startRenderForCurrentSurface(playLivePhoto: Boolean = false) {
            isFinishingLockPhotoOnDesktop = false
            if (playLivePhoto) shouldPlayLivePhoto = true
            val jobToWait = livePhotoJob
            activeJob?.cancel()
            livePhotoJob?.cancel()
            livePhotoJob = null
            activeJob = scope.launch {
                jobToWait?.join()
                if (!coroutineContext.isActive) return@launch
                isVideoPlaying = false
                currentStaticBitmap = null
                val source = if (resolveIsLock()) {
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
                val lockSurface = effectiveLockSurface()
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        Log.d(TAG, "[$engineId f=${flagsStr()}] screenStateReceiver: SCREEN_OFF (lockSurface=$lockSurface)")
                        stopKeyguardPolling()
                        isFinishingLockPhotoOnDesktop = false  // 强制切换，清除收尾状态
                        // 桌面专属引擎：屏幕灭时桌面 surface 不可见，无需重绘
                        if (lockSurface == false) {
                            isLockScreenVisible = true
                            return
                        }
                        // 专属锁屏 surface 恒为锁；合并引擎按「设备是否配置安全锁」决定亮屏后是否进锁屏。
                        // 注意：此处不能用 isDeviceSecurelyLocked()——在桌面按电源键息屏的瞬间设备尚未锁定，
                        // 它会返回 false 而跳过预渲染，导致亮屏先显示旧桌面缓冲再过渡到锁屏（闪屏）。
                        // isDeviceSecure() 是稳定的配置级信号：安全设备亮屏必先进锁屏，故应预渲染锁屏壁纸。
                        val willLockOnWake = lockSurface == true || isDeviceSecure()
                        isLockScreenVisible = willLockOnWake

                        // 必须在息屏时预渲染锁屏壁纸，把它「烘焙」进 surface 缓冲。
                        // 否则下次亮屏时系统会先显示旧缓冲（桌面壁纸），造成桌面→锁屏的闪屏。
                        if (!willLockOnWake) return
                        startRenderForCurrentSurface()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        // 如果 onVisibilityChanged 已经处理了本次亮屏，不要用可能滞后的系统状态覆盖它，
                        // 否则会导致 isLockScreenVisible 被错误设回 true，进而引发重复渲染。
                        if (!wakeHandledByVisibility) {
                            isLockScreenVisible = isDeviceSecurelyLocked()
                        }
                        // 实况只在锁屏 surface 播放；合并/旧设备回退 keyguard
                        val playLivePhoto = lockSurface ?: isLockScreenVisible
                        Log.d(TAG, "[$engineId f=${flagsStr()}] screenStateReceiver: SCREEN_ON -> isLocked=$isLockScreenVisible, lockSurface=$lockSurface, playLivePhoto=$playLivePhoto, wakeHandledByVisibility=$wakeHandledByVisibility")
                        
                        if (!wakeHandledByVisibility) {
                            startRenderForCurrentSurface(playLivePhoto = playLivePhoto)
                        }
                        // 无论谁处理的亮屏，只要判定为锁屏，就开始轮询解锁状态
                        if (isLockScreenVisible) {
                            startKeyguardPolling()
                        }
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        Log.d(TAG, "[$engineId f=${flagsStr()}] screenStateReceiver: USER_PRESENT (lockSurface=$lockSurface)")
                        handleUnlockToDesktop()
                    }
                }
            }
        }

        private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        private val imageLoader = ImageLoader(this@WallFlipLiveWallpaperService)

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                wallpaperFlags = getWallpaperFlags()
            }
            Log.d(TAG, "[$engineId f=${flagsStr()}] onCreate: Engine created, Process=${android.os.Process.myPid()}")

            // 初始化锁屏状态（与亮屏判定一致，用安全锁定态而非 isKeyguardLocked）
            isLockScreenVisible = isDeviceSecurelyLocked()
            Log.d(TAG, "[$engineId f=${flagsStr()}] onCreate: initial isLockScreenVisible=$isLockScreenVisible")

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
            // GL thread initialized in onSurfaceChanged (needs width/height)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            Log.d(TAG, "onSurfaceChanged: format=$format, width=$width, height=$height")
            glThread?.release()
            glThread = WallpaperGlThread().also { it.start(holder.surface, width, height) }
            startRenderForCurrentSurface()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            stopVideoPlayback()
            releaseMediaPlayer()
            glThread?.release()
            glThread = null
            super.onSurfaceDestroyed(holder)
        }

        // API 34+：系统在 surface 身份（锁屏/桌面）确定或变化时回调。
        // 拿到确定的 flags 后立即按正确身份重绘，不再依赖 keyguard 猜测。
        override fun onWallpaperFlagsChanged(which: Int) {
            super.onWallpaperFlagsChanged(which)
            val old = wallpaperFlags
            wallpaperFlags = which
            Log.d(TAG, "[$engineId] onWallpaperFlagsChanged: $old -> $which")
            startRenderForCurrentSurface()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            Log.d(TAG, "[$engineId f=${flagsStr()}] onVisibilityChanged: visible=$visible")
            if (!visible) {
                wakeHandledByVisibility = false
                if (!isFinishingLockPhotoOnDesktop) {
                    val jobToWait = livePhotoJob
                    activeJob?.cancel()
                    livePhotoJob?.cancel()
                    livePhotoJob = null
                    activeJob = scope.launch {
                        jobToWait?.join()
                        if (!isActive) return@launch
                        isVideoPlaying = false
                        currentStaticBitmap = null
                    }
                }
            }
            if (visible) {
                wakeHandledByVisibility = true

                // 实时查询锁屏状态，不依赖广播中缓存的旧值
                val wasLockAtVisibilityCall = resolveIsLock()
                val wasLockVisibleAtVisibilityCall = isLockScreenVisible
                
                // 🚀 针对指纹解锁从熄屏直接进桌面的竞态条件。
                val jobToWait = livePhotoJob
                activeJob?.cancel()
                livePhotoJob?.cancel()
                livePhotoJob = null
                activeJob = scope.launch {
                    jobToWait?.join()
                    if (!isActive) return@launch
                    
                    val isLocked = isDeviceSecurelyLocked()

                    // 唤醒瞬绘当前正确壁纸，不做 crossfade。否则会拿「息屏前最后画的桌面位图」
                    // 与「现在的锁屏位图」做淡入淡出 → 肉眼可见的桌面壁纸渐变成锁屏壁纸（即用户报告的「过渡」）。
                    // 解锁→桌面的 400ms 动画走 handleUnlockToDesktop 路径，不受此处影响。
                    skipTransitionOnNextDraw = true
                    isLockScreenVisible = isLocked
                    val nowLock = resolveIsLock()
                    val surfaceSwitched = wasLockAtVisibilityCall != nowLock
                    
                    Log.d(TAG, "[$engineId f=${flagsStr()}] onVisibilityChanged: visible=true, resolveIsLock=$nowLock (switched=$surfaceSwitched)")

                    // 只要判定为锁屏，就开始轮询解锁状态
                    if (isLocked) {
                        startKeyguardPolling()
                    }

                    // 恢复全量渲染路径，确保过渡动画生效
                    isVideoPlaying = false
                    currentStaticBitmap = null
                    
                    val currentSource = if (nowLock) {
                        cachedLockSource ?: withContext(Dispatchers.IO) {
                            LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
                        }
                    } else {
                        cachedDesktopSource ?: withContext(Dispatchers.IO) {
                            LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
                        }
                    }
                    if (!isActive) return@launch
                    
                    loadAndDrawWallpaper(currentSource)
                }
            }
        }

        override fun onDestroy() {
            Log.d(TAG, "onDestroy: Engine destroyed")
            activeJob?.cancel()
            livePhotoJob?.cancel()
            videoGlPlayer?.release()
            videoGlPlayer = null
            try {
                this@WallFlipLiveWallpaperService.unregisterReceiver(updateReceiver)
            } catch (_: Exception) {}
            try {
                this@WallFlipLiveWallpaperService.unregisterReceiver(screenStateReceiver)
            } catch (_: Exception) {}
            Log.d(TAG, "onDestroy: BroadcastReceivers unregistered")
            scope.cancel()
            // 不调用 WallpaperCache.clear()：双引擎下会回收另一引擎仍在用的 bitmap。
            // 缓存清理交给 Service.onTrimMemory 在内存吃紧时统一处理。
            lastDrawnSource = null
            lastDrawnBitmap = null
            hasDrawnSuccessfully = false
            isLockScreenVisible = false
            cachedLockSource = null
            cachedDesktopSource = null
            super.onDestroy()
        }

        private suspend fun loadAndDrawWallpaper(providedSource: WallpaperSource? = null) {
            if (isVideoPlaying) {
                Log.d(TAG, "loadAndDrawWallpaper: Skipping - video playing")
                return
            }
            Log.d(TAG, "[$engineId f=${flagsStr()}] loadAndDrawWallpaper: Starting, isPreview=$isPreview, resolveIsLock=${resolveIsLock()}, hasProvidedSource=${providedSource != null}")

            // Consume the live photo trigger flag here to avoid stale triggers
            val playLivePhoto = shouldPlayLivePhoto
            shouldPlayLivePhoto = false

            // Resolve source once so it's accessible in both IO and Main blocks
            val resolvedSource: WallpaperSource? = providedSource ?: if (resolveIsLock()) {
                cachedLockSource ?: LiveWallpaperState.getLockWallpaper(this@WallFlipLiveWallpaperService)
            } else {
                cachedDesktopSource ?: LiveWallpaperState.getDesktopWallpaper(this@WallFlipLiveWallpaperService)
            }

            // 在 IO 线程加载图片
            val bitmap = withContext(Dispatchers.IO) {
                val source = resolvedSource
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
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        // 🚀 核心修复：如果是协程取消（如快速切屏），直接向上抛出，
                        // 不进入下面的 catch 块绘制灰色兜底图。这样屏幕会保持上一帧，不会闪现灰色。
                        throw e
                    } catch (e: Exception) {
                        val sourceType = source::class.simpleName
                        val detail = when (source) {
                            is WallpaperSource.LocalImage -> "uri=${source.uri}"
                            is WallpaperSource.NetworkImage -> "url=${source.url}"
                            is WallpaperSource.SolidColor -> "color=#${Integer.toHexString(source.color)}"
                        }
                        Log.e(TAG, "loadAndDrawWallpaper: Failed to load $sourceType ($detail): ${e::class.simpleName} - ${e.message}", e)
                        // 只有真正的加载失败（如文件丢失、格式错误）才使用灰色兜底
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
                val canAnimate = !skipTransitionOnNextDraw &&
                               oldBitmap != null && !oldBitmap.isRecycled &&
                               oldBitmap != bitmap && bitmap != null && isVisible
                skipTransitionOnNextDraw = false

                if (bitmap == null) {
                    val fallback = lastDrawnBitmap
                    // 视频壁纸不绘制静态帧，Surface 保留硬件解码器最后一帧
                    val isVideoSource = resolvedSource.isPlayableVideoWallpaper()
                    if (!isVideoSource) {
                        if (fallback != null && !fallback.isRecycled) {
                            Log.d(TAG, "loadAndDrawWallpaper: No new bitmap, redrawing last frame")
                            drawSingleFrame(fallback)
                        } else {
                            drawSingleFrame(null)
                        }
                    }
                    return@withContext
                }

                val isVideoWallpaper = resolvedSource.isPlayableVideoWallpaper()

                if (isVideoWallpaper) {
                    // 视频壁纸：先画一帧静态封面占位（防止解码器首帧到达前灰屏），
                    // 再由 triggerLivePhotoPlayback → playVideoWithCodec 启动视频覆盖。
                    Log.d(TAG, "loadAndDrawWallpaper: Video wallpaper, drawing cover frame first")
                    drawSingleFrame(bitmap)
                } else {
                    // 非视频源：先释放视频播放器（若有），再通过 GL 绘制静态帧
                    videoGlPlayer?.release()
                    videoGlPlayer = null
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
                }

                if (bitmap != null) {
                    lastDrawnSource = resolvedSource
                    lastDrawnBitmap = bitmap
                    hasDrawnSuccessfully = true
                    Log.d(TAG, "loadAndDrawWallpaper: Updated last drawn state")

                    // Try live photo / video playback after drawing static frame
                    when (resolvedSource) {
                        is WallpaperSource.LocalImage -> {
                            if (playLivePhoto || resolvedSource.isPlayableVideoWallpaper()) {
                                triggerLivePhotoPlayback(resolvedSource, bitmap)
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        private suspend fun triggerLivePhotoPlayback(source: WallpaperSource?, staticBitmap: Bitmap?) {
            if (source !is WallpaperSource.LocalImage) return
            if (!source.livePhotoEnabled) return
            if (source.livePhotoVideoFileName == null) return

            val videoPath = java.io.File(filesDir, "live_photos/${source.livePhotoVideoFileName}")
            if (!videoPath.exists() || videoPath.length() == 0L) {
                Log.w(TAG, "triggerLivePhotoPlayback: Video file not found or empty")
                return
            }

            val oldJob = livePhotoJob
            oldJob?.cancel()
            oldJob?.join()
            currentCoroutineContext().ensureActive()

            if (source.isVideoWallpaper) {
                playVideoWithCodec(source, videoPath, staticBitmap)
            } else {
                playLivePhotoWithDecoder(source, videoPath, staticBitmap)
            }
        }

        private fun playVideoWithCodec(
            source: WallpaperSource.LocalImage,
            videoPath: java.io.File,
            staticBitmap: Bitmap?
        ) {
            Log.i(TAG, "playVideoWithCodec: START ${videoPath.name}")
            isVideoPlaying = true
            currentStaticBitmap = staticBitmap

            // 释放上一个 GPU 播放器（若有），避免两个 EGL 抢占同一 Surface
            videoGlPlayer?.release()
            videoGlPlayer = null

            val gt = glThread ?: run {
                Log.e(TAG, "playVideoWithCodec: GL thread not available")
                isVideoPlaying = false
                return
            }

            lateinit var thisJob: kotlinx.coroutines.Job
            thisJob = scope.launch {
                val surfaceFrame = surfaceHolder.surfaceFrame
                val surfW = surfaceFrame.width().takeIf { it > 0 } ?: 1080
                val surfH = surfaceFrame.height().takeIf { it > 0 } ?: 1920
                // 根据屏幕方向选择 transform（与图片渲染逻辑保持一致）
                val isPortrait = surfH >= surfW
                val videoTransform = if (isPortrait) source.portraitTransform else source.landscapeTransform

                val player = VideoGlPlayer()
                videoGlPlayer = player
                try {
                    // 用可取消挂起把「自管理线程的 GPU 播放器」桥接到协程生命周期：
                    // livePhotoJob 被 cancel 时 → invokeOnCancellation → player.release()（停线程）
                    suspendCancellableCoroutine<Unit> { cont ->
                        cont.invokeOnCancellation { player.release() }
                        player.start(
                            glThread = gt,
                            videoFile = videoPath,
                            targetW = surfW,
                            targetH = surfH,
                            transform = videoTransform,
                            onCompleted = {
                                if (cont.isActive) cont.resume(Unit)
                            }
                        )
                    }
                    // 正常 EOS：保持 player 不释放（EGL 定格最后一帧），仅翻标志
                    if (livePhotoJob === thisJob) {
                        Log.i(TAG, "playVideoWithCodec: COMPLETED, frozen last frame")
                        isVideoPlaying = false
                        currentStaticBitmap = null
                        isFinishingLockPhotoOnDesktop = false
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    Log.d(TAG, "playVideoWithCodec: CANCELLED")
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "playVideoWithCodec: ERROR", e)
                    player.release()
                    if (videoGlPlayer === player) videoGlPlayer = null
                    if (livePhotoJob === thisJob) {
                        isVideoPlaying = false
                        currentStaticBitmap = null
                        isFinishingLockPhotoOnDesktop = false
                    }
                }
            }
            livePhotoJob = thisJob
        }

        private fun releaseMediaPlayer() {
            try {
                mediaPlayer?.stop()
            } catch (_: Exception) {}
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
        }

        private fun extractLastFrame(videoPath: java.io.File): Bitmap? {
            return try {
                android.media.MediaMetadataRetriever().use { r ->
                    r.setDataSource(videoPath.absolutePath)
                    val durMs = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
                    val frameUs = (durMs - 50L).coerceAtLeast(0L) * 1000L
                    r.getFrameAtTime(frameUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                }
            } catch (e: Exception) {
                Log.e(TAG, "extractLastFrame: Failed", e)
                null
            }
        }

        private suspend fun playLivePhotoWithDecoder(
            source: WallpaperSource.LocalImage,
            videoPath: java.io.File,
            staticBitmap: Bitmap?
        ) {
            Log.i(TAG, "playLivePhotoWithDecoder: Starting, isLockScreenVisible=$isLockScreenVisible")
            isVideoPlaying = true
            currentStaticBitmap = staticBitmap

            val surfaceFrame = surfaceHolder.surfaceFrame
            val targetWidth = surfaceFrame.width().takeIf { it > 0 } ?: 1080
            val targetHeight = surfaceFrame.height().takeIf { it > 0 } ?: 1920
            val isPortrait = targetHeight >= targetWidth
            val videoTransform = if (isPortrait) source.portraitTransform else source.landscapeTransform

            lateinit var thisJob: kotlinx.coroutines.Job
            thisJob = scope.launch {
                try {
                    LivePhotoDecoder.play(
                        videoFile = videoPath,
                        targetWidth = targetWidth,
                        targetHeight = targetHeight,
                        fadeOut = true,
                        maxFrames = 90,
                        drawFrame = { frameBitmap, alpha ->
                            if (isVideoPlaying && coroutineContext.isActive) {
                                drawVideoFrame(frameBitmap, alpha, videoTransform, targetWidth, targetHeight)
                            }
                        },
                        onCompleted = { _ ->
                            Log.d(TAG, "LivePhotoDecoder: Playback completed")
                            scope.launch(Dispatchers.Main) {
                                if (livePhotoJob !== thisJob) return@launch
                                isVideoPlaying = false
                                currentStaticBitmap = null
                                isFinishingLockPhotoOnDesktop = false
                                startRenderForCurrentSurface(playLivePhoto = false)
                            }
                        }
                    )
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "LivePhotoDecoder: Error - ${e.message}", e)
                    scope.launch(Dispatchers.Main) {
                        if (livePhotoJob !== thisJob) return@launch
                        isVideoPlaying = false
                        currentStaticBitmap = null
                        isFinishingLockPhotoOnDesktop = false
                    }
                }
            }
            livePhotoJob = thisJob
        }

        private fun stopVideoPlayback() {
            releaseMediaPlayer()
            videoGlPlayer?.release()
            videoGlPlayer = null
            livePhotoJob?.cancel()
            livePhotoJob = null
            isVideoPlaying = false
            currentStaticBitmap = null
            isFinishingLockPhotoOnDesktop = false
        }

        /**
         * Draw a LivePhoto frame (raw video frame + raw static bitmap) through the GL thread.
         * Both bitmaps are raw decoder/source sizes, so the real WallpaperTransform IS applied here.
         */
        private fun drawVideoFrame(
            bitmap: Bitmap,
            alpha: Float = 1f,
            transform: com.xz.wallflip.data.model.WallpaperTransform = com.xz.wallflip.data.model.WallpaperTransform.Default,
            targetWidth: Int = 1080,
            targetHeight: Int = 1920
        ) {
            if (!isVideoPlaying) return
            val gt = glThread ?: return
            if (!gt.isReady) return
            gt.postAndWait {
                gt.drawLivePhotoFrame(bitmap, alpha, currentStaticBitmap, transform)
            }
        }

        private suspend fun drawSingleFrame(bitmap: Bitmap?) {
            if (isVideoPlaying) {
                Log.d(TAG, "drawSingleFrame: Skipping - video playing")
                return
            }
            val gt = glThread ?: return
            if (bitmap == null || bitmap.isRecycled) {
                gt.clearAndSwap()
                return
            }
            suspendCancellableCoroutine<Unit> { cont ->
                gt.drawImage(bitmap, bitmap.width, bitmap.height, com.xz.wallflip.data.model.WallpaperTransform.Default) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }

        private suspend fun animateTransition(oldBitmap: Bitmap, newBitmap: Bitmap) {
            val gt = glThread ?: return
            suspendCancellableCoroutine<Unit> { cont ->
                gt.crossfade(
                    oldBitmap = oldBitmap, oldSrcW = oldBitmap.width, oldSrcH = oldBitmap.height,
                    oldTransform = com.xz.wallflip.data.model.WallpaperTransform.Default,
                    newBitmap = newBitmap, newSrcW = newBitmap.width, newSrcH = newBitmap.height,
                    newTransform = com.xz.wallflip.data.model.WallpaperTransform.Default,
                    durationMs = 400L,
                    onDone = { if (cont.isActive) cont.resume(Unit) }
                )
            }
        }

        private suspend fun drawCachedBitmap() {
            if (isVideoPlaying) return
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
    }
}