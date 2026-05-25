package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
        val uri: Uri?,
        val portraitTransform: WallpaperTransform,
        val landscapeTransform: WallpaperTransform
    ) {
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
        PageEditState(uri = null, portraitTransform = WallpaperTransform.Default, landscapeTransform = WallpaperTransform.Default)
    )
    val lockEditState: StateFlow<PageEditState> = _lockEditState.asStateFlow()

    private val _desktopEditState = MutableStateFlow(
        PageEditState(uri = null, portraitTransform = WallpaperTransform.Default, landscapeTransform = WallpaperTransform.Default)
    )
    val desktopEditState: StateFlow<PageEditState> = _desktopEditState.asStateFlow()

    private val _desktopSourceMode = MutableStateFlow(DesktopSourceMode.FollowLock)
    val desktopSourceMode: StateFlow<DesktopSourceMode> = _desktopSourceMode.asStateFlow()

    private val _followLockDirty = MutableStateFlow(false)
    val followLockDirty: StateFlow<Boolean> = _followLockDirty.asStateFlow()

    private var stashedIndependentState: PageEditState? = null

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    init {
        viewModelScope.launch {
            val draft = draftRuleViewModel
            if (draft != null) {
                val lockSource = draft.getLockWallpaper(mode)
                val desktopSource = draft.getDesktopWallpaper(mode)
                loadFromSources(lockSource, desktopSource)
            } else if (ruleId != null) {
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
            }
            _isInitialized.value = true
        }
    }

    private fun loadFromSources(lockSource: WallpaperSource?, desktopSource: WallpaperSource?) {
        val lockImg = lockSource as? WallpaperSource.LocalImage
        val desktopImg = desktopSource as? WallpaperSource.LocalImage

        lockImg?.let { img ->
            _lockEditState.value = PageEditState(
                uri = img.uri,
                portraitTransform = img.portraitTransform.copy(scale = img.portraitTransform.scale.coerceAtLeast(1f)),
                landscapeTransform = img.landscapeTransform.copy(scale = img.landscapeTransform.scale.coerceAtLeast(1f))
            )
        }

        if (desktopImg != null && lockImg != null && desktopImg == lockImg) {
            _desktopEditState.value = _lockEditState.value.copy()
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
        } else if (desktopImg != null && lockImg != null && desktopImg.uri == lockImg.uri) {
            _desktopEditState.value = PageEditState(
                uri = desktopImg.uri,
                portraitTransform = desktopImg.portraitTransform.copy(scale = desktopImg.portraitTransform.scale.coerceAtLeast(1f)),
                landscapeTransform = desktopImg.landscapeTransform.copy(scale = desktopImg.landscapeTransform.scale.coerceAtLeast(1f))
            )
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
            _followLockDirty.value = true
        } else if (desktopImg != null) {
            _desktopEditState.value = PageEditState(
                uri = desktopImg.uri,
                portraitTransform = desktopImg.portraitTransform.copy(scale = desktopImg.portraitTransform.scale.coerceAtLeast(1f)),
                landscapeTransform = desktopImg.landscapeTransform.copy(scale = desktopImg.landscapeTransform.scale.coerceAtLeast(1f))
            )
            _desktopSourceMode.value = DesktopSourceMode.Independent
            stashedIndependentState = _desktopEditState.value
        } else {
            _desktopEditState.value = _lockEditState.value.copy()
            _desktopSourceMode.value = DesktopSourceMode.FollowLock
        }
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

    fun replaceLockImage(uri: Uri) {
        val newState = _lockEditState.value.copy(
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f)
        )
        _lockEditState.value = newState
        if (_desktopSourceMode.value == DesktopSourceMode.FollowLock) {
            _desktopEditState.value = newState.copy()
            _followLockDirty.value = false
        } else if (_desktopEditState.value.uri == null) {
            _desktopEditState.value = _desktopEditState.value.copy(
                uri = uri,
                portraitTransform = WallpaperTransform(scale = 1f),
                landscapeTransform = WallpaperTransform(scale = 1f)
            )
        }
    }

    fun replaceDesktopImage(uri: Uri) {
        val newState = _desktopEditState.value.copy(
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f)
        )
        _desktopEditState.value = newState
        if (_lockEditState.value.uri == null) {
            _lockEditState.value = _lockEditState.value.copy(
                uri = uri,
                portraitTransform = WallpaperTransform(scale = 1f),
                landscapeTransform = WallpaperTransform(scale = 1f)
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

    fun selectIndependentDesktop(uri: Uri) {
        val newState = PageEditState(
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f)
        )
        _desktopEditState.value = newState
        stashedIndependentState = newState
        _desktopSourceMode.value = DesktopSourceMode.Independent
        _followLockDirty.value = false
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
        val lockImage = _lockEditState.value.toLocalImageWithCache(context, screenWidth, screenHeight, ruleId, "${slotPrefix}_lock")
        val desktopImage = _desktopEditState.value.toLocalImageWithCache(context, screenWidth, screenHeight, ruleId, "${slotPrefix}_desktop")

        draftRuleViewModel?.let { draft ->
            when (mode) {
                WallpaperMode.DAY -> {
                    lockImage?.let { draft.updateDayLockWallpaper(it) }
                    desktopImage?.let { draft.updateDayDesktopWallpaper(it) }
                }
                WallpaperMode.NIGHT -> {
                    lockImage?.let { draft.updateNightLockWallpaper(it) }
                    desktopImage?.let { draft.updateNightDesktopWallpaper(it) }
                }
            }
        }

        if (ruleId == null) return

        val repository = repository ?: return
        repository.getRuleById(ruleId)?.let { rule ->
            val updatedRule = when (mode) {
                WallpaperMode.DAY -> rule.copy(
                    dayLockWallpaper = lockImage ?: rule.dayLockWallpaper,
                    dayDesktopWallpaper = desktopImage ?: rule.dayDesktopWallpaper
                )
                WallpaperMode.NIGHT -> rule.copy(
                    nightLockWallpaper = lockImage ?: rule.nightLockWallpaper,
                    nightDesktopWallpaper = desktopImage ?: rule.nightDesktopWallpaper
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
        landscapeTransform = landscapeTransform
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
