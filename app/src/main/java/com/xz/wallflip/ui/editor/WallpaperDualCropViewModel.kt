package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.SlowMotionMode
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val MinBrightness = -0.5f
private const val MaxBrightness = 0.5f
private val BlurLevels = floatArrayOf(0f, 6f, 12f, 18f, 24f)

enum class WallpaperCropTarget {
    Portrait,
    Landscape
}

enum class DesktopSourceMode {
    FollowLock,
    Independent
}

class WallpaperDualCropViewModel(
    private val repository: RuleRepository?,
    private val scheduler: WallpaperScheduler?,
    private val ruleId: Long?,
    private val mode: WallpaperMode,
    private val draftRuleViewModel: RuleEditorViewModel?
) : ViewModel() {

    constructor(
        draftRuleViewModel: RuleEditorViewModel,
        mode: WallpaperMode
    ) : this(null, null, null, mode, draftRuleViewModel)

    data class PageEditState(
        val source: WallpaperSource?,
        val uri: Uri?,
        val portraitTransform: WallpaperTransform,
        val landscapeTransform: WallpaperTransform,
        val livePhotoVideoFileName: String? = null,
        val livePhotoEnabled: Boolean = false,
        val imageWidth: Int = 0,
        val imageHeight: Int = 0,
        val isVideoWallpaper: Boolean = false,
        val slowMotionMode: SlowMotionMode = SlowMotionMode.OPTICAL_FLOW,
    ) {
        val previewUri: Uri? get() = uri

        fun transformFor(target: WallpaperCropTarget): WallpaperTransform {
            return when (target) {
                WallpaperCropTarget.Portrait -> portraitTransform
                WallpaperCropTarget.Landscape -> landscapeTransform
            }
        }

        fun withTransform(target: WallpaperCropTarget, transform: WallpaperTransform): PageEditState {
            val updated = when (target) {
                WallpaperCropTarget.Portrait -> copy(portraitTransform = transform)
                WallpaperCropTarget.Landscape -> copy(landscapeTransform = transform)
            }
            val otherTarget = if (target == WallpaperCropTarget.Portrait) WallpaperCropTarget.Landscape else WallpaperCropTarget.Portrait
            val otherTransform = updated.transformFor(otherTarget)
            val syncedOther = otherTransform.copy(
                blurRadius = transform.blurRadius,
                brightness = transform.brightness,
                rotationDegrees = transform.rotationDegrees
            )
            return when (otherTarget) {
                WallpaperCropTarget.Portrait -> updated.copy(portraitTransform = syncedOther)
                WallpaperCropTarget.Landscape -> updated.copy(landscapeTransform = syncedOther)
            }
        }
    }

    private val _lockEditState = MutableStateFlow(
        PageEditState(source = null, uri = null, portraitTransform = WallpaperTransform.Default, landscapeTransform = WallpaperTransform.Default)
    )
    val lockEditState: StateFlow<PageEditState> = _lockEditState.asStateFlow()

    private val _desktopEditState = MutableStateFlow(
        PageEditState(source = null, uri = null, portraitTransform = WallpaperTransform.Default, landscapeTransform = WallpaperTransform.Default)
    )
    val desktopEditState: StateFlow<PageEditState> = _desktopEditState.asStateFlow()

    private val _desktopSourceMode = MutableStateFlow(DesktopSourceMode.FollowLock)
    val desktopSourceMode: StateFlow<DesktopSourceMode> = _desktopSourceMode.asStateFlow()

    private val _followLockDirty = MutableStateFlow(false)
    val followLockDirty: StateFlow<Boolean> = _followLockDirty.asStateFlow()

    private var stashedIndependentState: PageEditState? = null

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    // 一次性"播放预览"事件：仅当用户上传视频/实况壁纸时 emit，UI 收到后播放一遍。
    // 进入编辑器加载已有壁纸不会触发，从根本上区分"加载"和"用户上传"。
    // page: 0=锁屏, 1=桌面，UI 只让对应页容器播放。
    private val _playPreviewRequests = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val playPreviewRequests: SharedFlow<Int> = _playPreviewRequests.asSharedFlow()

    private var initialLockEditState: PageEditState? = null
    private var initialDesktopEditState: PageEditState? = null
    private var initialDesktopSourceMode: DesktopSourceMode? = null

    init {
        val draft = draftRuleViewModel
        if (draft != null) {
            // 从 RuleEditorScreen 进入时数据已在内存中，同步加载，首帧即可显示壁纸
            val lockSource = draft.getLockWallpaper(mode)
            val desktopSource = draft.getDesktopWallpaper(mode)
            loadFromSources(lockSource, desktopSource)
            _isInitialized.value = true
        } else if (ruleId != null) {
            viewModelScope.launch {
                repository?.getRuleById(ruleId)?.let { rule ->
                    val lockSource: WallpaperSource? = when (mode) {
                        WallpaperMode.DAY -> rule.dayLockWallpaper
                        WallpaperMode.NIGHT -> rule.nightLockWallpaper
                    }
                    val desktopSource: WallpaperSource? = when (mode) {
                        WallpaperMode.DAY -> rule.dayDesktopWallpaper
                        WallpaperMode.NIGHT -> rule.nightDesktopWallpaper
                    }
                    loadFromSources(lockSource, desktopSource)
                }
                _isInitialized.value = true
            }
        } else {
            _isInitialized.value = true
        }
    }

    private fun loadFromSources(lockSource: WallpaperSource?, desktopSource: WallpaperSource?) {
        val lockState = lockSource?.toPageEditState()
        val desktopState = desktopSource?.toPageEditState()

        lockState?.let { _lockEditState.value = it }

        if (desktopState != null && lockState != null && desktopSource == lockSource) {
            _desktopEditState.value = _lockEditState.value.copy()
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
        } else if (desktopState != null && lockState != null && desktopState.uri == lockState.uri) {
            _desktopEditState.value = desktopState
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
            _followLockDirty.value = true
        } else if (desktopState != null) {
            _desktopEditState.value = desktopState
            _desktopSourceMode.value = DesktopSourceMode.Independent
            stashedIndependentState = _desktopEditState.value
        } else {
            _desktopEditState.value = _lockEditState.value.copy()
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
        }

        saveInitialState()
    }

    private fun saveInitialState() {
        initialLockEditState = _lockEditState.value.copy()
        initialDesktopEditState = _desktopEditState.value.copy()
        initialDesktopSourceMode = _desktopSourceMode.value
    }

    fun syncTopIsLockToParent(isLock: Boolean) {
        draftRuleViewModel?.let {
            when (mode) {
                WallpaperMode.DAY -> it.updateDayTopIsLock(isLock)
                WallpaperMode.NIGHT -> it.updateNightTopIsLock(isLock)
            }
        }
    }

    fun hasChanges(): Boolean {
        val initLock = initialLockEditState ?: return false
        val initDesktop = initialDesktopEditState ?: return false
        val initMode = initialDesktopSourceMode ?: return false
        return _lockEditState.value != initLock ||
            _desktopEditState.value != initDesktop ||
            _desktopSourceMode.value != initMode
    }

    fun updateLockTransform(target: WallpaperCropTarget, transform: WallpaperTransform) {
        _lockEditState.value = _lockEditState.value.withTransform(target, transform)
        syncDesktopIfFollowing()
    }

    fun updateDesktopTransform(target: WallpaperCropTarget, transform: WallpaperTransform) {
        _desktopEditState.value = _desktopEditState.value.withTransform(target, transform)
        updateFollowLockDirty()
    }

    fun toggleBlur(currentPage: Int, target: WallpaperCropTarget) {
        val current = if (currentPage == 0) {
            _lockEditState.value.transformFor(target)
        } else {
            _desktopEditState.value.transformFor(target)
        }
        updateBlurLevel(currentPage, target, nextBlurRadius(current.blurRadius))
    }

    fun updateBlurLevel(currentPage: Int, target: WallpaperCropTarget, blurRadius: Float) {
        if (currentPage == 0) {
            val current = _lockEditState.value.transformFor(target)
            _lockEditState.value = _lockEditState.value.withTransform(
                target, current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
            syncDesktopIfFollowing()
        } else {
            val current = _desktopEditState.value.transformFor(target)
            _desktopEditState.value = _desktopEditState.value.withTransform(
                target, current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
            updateFollowLockDirty()
        }
    }

    fun updateBrightness(currentPage: Int, target: WallpaperCropTarget, brightness: Float) {
        if (currentPage == 0) {
            val current = _lockEditState.value.transformFor(target)
            _lockEditState.value = _lockEditState.value.withTransform(
                target, current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
            )
            syncDesktopIfFollowing()
        } else {
            val current = _desktopEditState.value.transformFor(target)
            _desktopEditState.value = _desktopEditState.value.withTransform(
                target, current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
            )
            updateFollowLockDirty()
        }
    }

    fun copyFromOtherPage(currentPage: Int) {
        if (currentPage == 0) {
            _lockEditState.value = _desktopEditState.value.copy()
        } else {
            _desktopEditState.value = _lockEditState.value.copy()
        }
    }

    fun replaceLockImage(
        uri: Uri,
        livePhotoVideoFileName: String? = null,
        imageWidth: Int = 0,
        imageHeight: Int = 0,
        isVideoWallpaper: Boolean = false,
        slowMotionMode: SlowMotionMode = SlowMotionMode.OPTICAL_FLOW,
    ) {
        val newState = _lockEditState.value.copy(
            source = null,
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f),
            livePhotoVideoFileName = livePhotoVideoFileName,
            livePhotoEnabled = livePhotoVideoFileName != null,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            isVideoWallpaper = isVideoWallpaper,
            slowMotionMode = slowMotionMode,
        )
        _lockEditState.value = newState
        if (_desktopSourceMode.value == DesktopSourceMode.FollowLock) {
            _desktopEditState.value = newState.copy()
            _followLockDirty.value = false
        } else if (_desktopEditState.value.uri == null) {
            _desktopEditState.value = _desktopEditState.value.copy(
                source = null,
                uri = uri,
                portraitTransform = WallpaperTransform(scale = 1f),
                landscapeTransform = WallpaperTransform(scale = 1f),
                livePhotoVideoFileName = livePhotoVideoFileName,
                livePhotoEnabled = livePhotoVideoFileName != null,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                isVideoWallpaper = isVideoWallpaper,
                slowMotionMode = slowMotionMode,
            )
        }
        // 用户上传视频/实况：请求锁屏页播放一遍
        if (isVideoWallpaper && livePhotoVideoFileName != null) {
            _playPreviewRequests.tryEmit(0)
        }
    }

    fun toggleLockLivePhoto() {
        _lockEditState.value = _lockEditState.value.copy(
            livePhotoEnabled = !_lockEditState.value.livePhotoEnabled
        )
        syncDesktopIfFollowing()
    }

    fun toggleDesktopLivePhoto() {
        _desktopEditState.value = _desktopEditState.value.copy(
            livePhotoEnabled = !_desktopEditState.value.livePhotoEnabled
        )
        updateFollowLockDirty()
    }

    fun replaceDesktopImage(uri: Uri, imageWidth: Int = 0, imageHeight: Int = 0) {
        val newState = _desktopEditState.value.copy(
            source = null,
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )
        _desktopEditState.value = newState
        if (_lockEditState.value.uri == null) {
            _lockEditState.value = _lockEditState.value.copy(
                source = null,
                uri = uri,
                portraitTransform = WallpaperTransform(scale = 1f),
                landscapeTransform = WallpaperTransform(scale = 1f),
                imageWidth = imageWidth,
                imageHeight = imageHeight,
            )
        }
    }

    fun switchToFollowLock() {
        if (_desktopSourceMode.value == DesktopSourceMode.Independent) {
            stashedIndependentState = _desktopEditState.value
        }
        _desktopEditState.value = _lockEditState.value.copy()
        _desktopSourceMode.value = DesktopSourceMode.FollowLock
        _followLockDirty.value = false
    }

    fun selectIndependentDesktop(
        uri: Uri,
        livePhotoVideoFileName: String? = null,
        imageWidth: Int = 0,
        imageHeight: Int = 0,
        isVideoWallpaper: Boolean = false,
        slowMotionMode: SlowMotionMode = SlowMotionMode.OPTICAL_FLOW,
    ) {
        val newState = PageEditState(
            source = null,
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f),
            livePhotoVideoFileName = livePhotoVideoFileName,
            livePhotoEnabled = livePhotoVideoFileName != null,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            isVideoWallpaper = isVideoWallpaper,
            slowMotionMode = slowMotionMode,
        )
        _desktopEditState.value = newState
        stashedIndependentState = newState
        _desktopSourceMode.value = DesktopSourceMode.Independent
        _followLockDirty.value = false
        // 用户上传视频/实况：请求桌面页播放一遍
        if (isVideoWallpaper && livePhotoVideoFileName != null) {
            _playPreviewRequests.tryEmit(1)
        }
    }

    fun resetDesktopToLock() {
        if (_desktopSourceMode.value == DesktopSourceMode.FollowLock) {
            _desktopEditState.value = _lockEditState.value.copy()
            _followLockDirty.value = false
        }
    }

    fun restoreIndependent(): Boolean {
        val stashed = stashedIndependentState
        if (stashed != null && stashed.uri != null) {
            _desktopEditState.value = stashed
            _desktopSourceMode.value = DesktopSourceMode.Independent
            _followLockDirty.value = false
            return true
        }
        return false
    }

    fun hasStashedIndependent(): Boolean {
        return stashedIndependentState != null && stashedIndependentState!!.uri != null
    }

    fun getStashedIndependentUri(): Uri? = stashedIndependentState?.uri
    fun getStashedIndependentPreviewUri(): Uri? = stashedIndependentState?.previewUri

    private fun updateFollowLockDirty() {
        if (_desktopSourceMode.value == DesktopSourceMode.FollowLock) {
            _followLockDirty.value = _desktopEditState.value != _lockEditState.value
        }
    }

    private fun syncDesktopIfFollowing() {
        if (_desktopSourceMode.value == DesktopSourceMode.FollowLock && !_followLockDirty.value) {
            _desktopEditState.value = _lockEditState.value.copy()
        }
    }

    suspend fun saveChanges(context: android.content.Context, screenWidth: Int, screenHeight: Int) {
        val slotPrefix = when (mode) {
            WallpaperMode.DAY -> "day"
            WallpaperMode.NIGHT -> "night"
        }
        val lockSource = _lockEditState.value.toWallpaperSourceWithCache(context, screenWidth, screenHeight, ruleId, "${slotPrefix}_lock")
        val desktopSource = _desktopEditState.value.toWallpaperSourceWithCache(context, screenWidth, screenHeight, ruleId, "${slotPrefix}_desktop")

        draftRuleViewModel?.let { draft ->
            when (mode) {
                WallpaperMode.DAY -> {
                    lockSource?.let { draft.updateDayLockWallpaper(it) }
                    desktopSource?.let { draft.updateDayDesktopWallpaper(it) }
                }
                WallpaperMode.NIGHT -> {
                    lockSource?.let { draft.updateNightLockWallpaper(it) }
                    desktopSource?.let { draft.updateNightDesktopWallpaper(it) }
                }
            }
        }

        if (ruleId == null) return

        val repository = repository ?: return
        repository.getRuleById(ruleId)?.let { rule ->
            val updatedRule = when (mode) {
                WallpaperMode.DAY -> rule.copy(
                    dayLockWallpaper = lockSource ?: rule.dayLockWallpaper,
                    dayDesktopWallpaper = desktopSource ?: rule.dayDesktopWallpaper
                )
                WallpaperMode.NIGHT -> rule.copy(
                    nightLockWallpaper = lockSource ?: rule.nightLockWallpaper,
                    nightDesktopWallpaper = desktopSource ?: rule.nightDesktopWallpaper
                )
            }
            repository.updateRule(updatedRule)
            draftRuleViewModel?.syncSavedWallpapers(
                dayLock = updatedRule.dayLockWallpaper,
                dayDesktop = updatedRule.dayDesktopWallpaper,
                nightLock = updatedRule.nightLockWallpaper,
                nightDesktop = updatedRule.nightDesktopWallpaper
            )
            if (updatedRule.enabled) {
                scheduler?.scheduleRule(updatedRule, applyImmediately = true)
            }
        }
    }
}

private suspend fun WallpaperDualCropViewModel.PageEditState.toWallpaperSourceWithCache(
    context: android.content.Context,
    screenWidth: Int,
    screenHeight: Int,
    ruleId: Long?,
    slot: String
): WallpaperSource? {
    return toLocalImageWithCache(context, screenWidth, screenHeight, ruleId, slot)
}

private suspend fun WallpaperDualCropViewModel.PageEditState.toLocalImageWithCache(
    context: android.content.Context,
    screenWidth: Int,
    screenHeight: Int,
    ruleId: Long?,
    slot: String
): WallpaperSource.LocalImage? {
    val currentUri = uri ?: return null
    val ruleIdOrHash = ruleId?.toString() ?: currentUri.toString().hashCode().toString()

    val portraitTransform = portraitTransform.clampForSave()
    val landscapeTransform = landscapeTransform.clampForSave()

    val localImage = WallpaperSource.LocalImage(
        uri = currentUri,
        portraitTransform = portraitTransform,
        landscapeTransform = landscapeTransform,
        livePhotoVideoFileName = livePhotoVideoFileName,
        livePhotoEnabled = livePhotoEnabled,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        isVideoWallpaper = isVideoWallpaper,
        slowMotionMode = slowMotionMode,
    )

    val shortSide = minOf(screenWidth, screenHeight)
    val longSide = maxOf(screenWidth, screenHeight)
    return com.xz.wallflip.domain.wallpaper.WallpaperRenderCache.ensureLocalImageCaches(
        context = context,
        source = localImage,
        ruleIdOrHash = ruleIdOrHash,
        slot = slot,
        portraitWidth = shortSide,
        portraitHeight = longSide,
        landscapeWidth = longSide,
        landscapeHeight = shortSide
    )
}

private fun WallpaperSource.toPageEditState(): WallpaperDualCropViewModel.PageEditState? {
    return when (this) {
        is WallpaperSource.LocalImage -> WallpaperDualCropViewModel.PageEditState(
            source = this,
            uri = uri,
            portraitTransform = portraitTransform.copy(scale = portraitTransform.scale.coerceAtLeast(1f)),
            landscapeTransform = landscapeTransform.copy(scale = landscapeTransform.scale.coerceAtLeast(1f)),
            livePhotoVideoFileName = livePhotoVideoFileName,
            livePhotoEnabled = livePhotoEnabled,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            isVideoWallpaper = isVideoWallpaper,
            slowMotionMode = slowMotionMode,
        )
        is WallpaperSource.NetworkImage,
        is WallpaperSource.SolidColor -> null
    }
}

private fun nextBlurRadius(currentBlur: Float): Float {
    val currentIndex = BlurLevels.indexOfFirst { kotlin.math.abs(it - currentBlur) < 0.5f }
        .takeIf { it >= 0 }
        ?: when {
            currentBlur <= BlurLevels.first() -> 0
            currentBlur >= BlurLevels.last() -> BlurLevels.lastIndex
            else -> BlurLevels.indices.minBy { kotlin.math.abs(BlurLevels[it] - currentBlur) }
        }
    val nextIndex = (currentIndex + 1) % BlurLevels.size
    return BlurLevels[nextIndex]
}

private fun WallpaperTransform.clampForSave(): WallpaperTransform {
    val boundedScale = scale.coerceIn(1f, 5f)
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-2f, 2f),
        offsetY = offsetY.coerceIn(-2f, 2f),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}
