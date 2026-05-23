package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

class WallpaperDualCropViewModel(
    private val repository: RuleRepository?,
    private val scheduler: WallpaperScheduler?,
    private val ruleId: Long?,
    private val draftRuleViewModel: RuleEditorViewModel?
) : ViewModel() {

    constructor(
        draftRuleViewModel: RuleEditorViewModel
    ) : this(null, null, null, draftRuleViewModel)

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
            return when (target) {
                WallpaperCropTarget.Portrait -> copy(portraitTransform = transform)
                WallpaperCropTarget.Landscape -> copy(landscapeTransform = transform)
            }
        }
    }

    private val _dayEditState = MutableStateFlow(
        PageEditState(
            uri = null,
            portraitTransform = WallpaperTransform.Default,
            landscapeTransform = WallpaperTransform.Default
        )
    )
    val dayEditState: StateFlow<PageEditState> = _dayEditState.asStateFlow()

    private val _nightEditState = MutableStateFlow(
        PageEditState(
            uri = null,
            portraitTransform = WallpaperTransform.Default,
            landscapeTransform = WallpaperTransform.Default
        )
    )
    val nightEditState: StateFlow<PageEditState> = _nightEditState.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    init {
        viewModelScope.launch {
            val draft = draftRuleViewModel
            if (draft != null) {
                // 优先从草稿中加载，因为草稿包含用户最新选择但尚未保存到数据库的图片
                loadFromSources(draft.dayWallpaper.value, draft.nightWallpaper.value)
            } else if (ruleId != null) {
                repository?.getRuleById(ruleId)?.let { rule ->
                    loadFromSources(rule.dayWallpaper, rule.nightWallpaper)
                }
            }
            _isInitialized.value = true
        }
    }

    private fun loadFromSources(
        dayWallpaper: WallpaperSource?,
        nightWallpaper: WallpaperSource?
    ) {
        (dayWallpaper as? WallpaperSource.LocalImage)?.let { img ->
            _dayEditState.value = PageEditState(
                uri = img.uri,
                portraitTransform = img.portraitTransform.copy(scale = img.portraitTransform.scale.coerceAtLeast(1f)),
                landscapeTransform = img.landscapeTransform.copy(scale = img.landscapeTransform.scale.coerceAtLeast(1f))
            )
        }
        (nightWallpaper as? WallpaperSource.LocalImage)?.let { img ->
            _nightEditState.value = PageEditState(
                uri = img.uri,
                portraitTransform = img.portraitTransform.copy(scale = img.portraitTransform.scale.coerceAtLeast(1f)),
                landscapeTransform = img.landscapeTransform.copy(scale = img.landscapeTransform.scale.coerceAtLeast(1f))
            )
        }
    }

    fun updateDayTransform(target: WallpaperCropTarget, transform: WallpaperTransform) {
        _dayEditState.value = _dayEditState.value.withTransform(target, transform)
    }

    fun updateNightTransform(target: WallpaperCropTarget, transform: WallpaperTransform) {
        _nightEditState.value = _nightEditState.value.withTransform(target, transform)
    }

    fun toggleBlur(currentPage: Int, target: WallpaperCropTarget) {
        val current = if (currentPage == 0) {
            _dayEditState.value.transformFor(target)
        } else {
            _nightEditState.value.transformFor(target)
        }
        updateBlurLevel(currentPage, target, nextBlurRadius(current.blurRadius))
    }

    fun updateBlurLevel(currentPage: Int, target: WallpaperCropTarget, blurRadius: Float) {
        if (currentPage == 0) {
            val current = _dayEditState.value.transformFor(target)
            _dayEditState.value = _dayEditState.value.withTransform(
                target,
                current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
        } else {
            val current = _nightEditState.value.transformFor(target)
            _nightEditState.value = _nightEditState.value.withTransform(
                target,
                current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
        }
    }

    fun updateBrightness(currentPage: Int, target: WallpaperCropTarget, brightness: Float) {
        if (currentPage == 0) {
            val current = _dayEditState.value.transformFor(target)
            _dayEditState.value = _dayEditState.value.withTransform(
                target,
                current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
            )
        } else {
            val current = _nightEditState.value.transformFor(target)
            _nightEditState.value = _nightEditState.value.withTransform(
                target,
                current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
            )
        }
    }

    fun copyFromOtherPage(currentPage: Int) {
        if (currentPage == 0) {
            _dayEditState.value = _nightEditState.value.copy()
        } else {
            _nightEditState.value = _dayEditState.value.copy()
        }
    }

    fun replaceDayImage(uri: Uri) {
        _dayEditState.value = _dayEditState.value.copy(
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f)
        )
    }

    fun replaceNightImage(uri: Uri) {
        _nightEditState.value = _nightEditState.value.copy(
            uri = uri,
            portraitTransform = WallpaperTransform(scale = 1f),
            landscapeTransform = WallpaperTransform(scale = 1f)
        )
    }

    suspend fun saveChanges(context: android.content.Context, screenWidth: Int, screenHeight: Int) {
        val dayImage = _dayEditState.value.toLocalImageWithCache(context, screenWidth, screenHeight, ruleId, "day")
        val nightImage = _nightEditState.value.toLocalImageWithCache(context, screenWidth, screenHeight, ruleId, "night")

        // 无论是否是新规则，都更新草稿 ViewModel，确保返回 RuleEditorScreen 时状态一致
        draftRuleViewModel?.let { draft ->
            dayImage?.let { draft.updateDayWallpaper(it) }
            nightImage?.let { draft.updateNightWallpaper(it) }
        }

        if (ruleId == null) return

        val repository = repository ?: return

        repository.getRuleById(ruleId)?.let { rule ->
            val updatedRule = rule.copy(
                dayWallpaper = dayImage ?: rule.dayWallpaper,
                nightWallpaper = nightImage ?: rule.nightWallpaper
            )
            repository.updateRule(updatedRule)
            draftRuleViewModel?.syncSavedWallpapers(updatedRule.dayWallpaper, updatedRule.nightWallpaper)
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
    
    // 🌟 修正点：即使 ruleId 为空（新规则草稿阶段），也使用 URI 的 Hash 作为标识符进行写盘缓存
    // 这样在 RuleEditorScreen 预览时也能吃到渲染好的图片，且点击「保存规则」后，renderedCachePath 已经就绪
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
            else -> {
                BlurLevels.indices.minBy { index ->
                    kotlin.math.abs(BlurLevels[index] - currentBlur)
                }
            }
        }
    val nextIndex = (currentIndex + 1) % BlurLevels.size
    return BlurLevels[nextIndex]
}

private fun WallpaperTransform.clampForSave(): WallpaperTransform {
    val boundedScale = scale.coerceIn(1f, 5f)
    // 允许较大范围的平移，最终由渲染器根据实际图片比例进行二次裁剪
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-2f, 2f),
        offsetY = offsetY.coerceIn(-2f, 2f),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}
