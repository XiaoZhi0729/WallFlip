package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.data.repository.RuleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val MinBrightness = -0.5f
private const val MaxBrightness = 0.5f
private val BlurLevels = floatArrayOf(0f, 6f, 12f, 18f, 24f)

class WallpaperDualCropViewModel(
    private val repository: RuleRepository?,
    private val ruleId: Long?,
    private val draftRuleViewModel: RuleEditorViewModel?
) : ViewModel() {

    constructor(
        repository: RuleRepository,
        ruleId: Long
    ) : this(repository, ruleId, null)

    constructor(
        draftRuleViewModel: RuleEditorViewModel
    ) : this(null, null, draftRuleViewModel)

    data class PageEditState(
        val uri: Uri?,
        val transform: WallpaperTransform
    )

    private val _dayEditState = MutableStateFlow(PageEditState(null, WallpaperTransform.Default))
    val dayEditState: StateFlow<PageEditState> = _dayEditState.asStateFlow()

    private val _nightEditState = MutableStateFlow(PageEditState(null, WallpaperTransform.Default))
    val nightEditState: StateFlow<PageEditState> = _nightEditState.asStateFlow()

    init {
        if (ruleId != null) {
            loadRule(ruleId)
        } else {
            loadDraft()
        }
    }

    private fun loadRule(ruleId: Long) {
        viewModelScope.launch {
            repository?.getRuleById(ruleId)?.let { rule ->
                loadFromSources(rule.dayWallpaper, rule.nightWallpaper)
            }
        }
    }

    private fun loadDraft() {
        draftRuleViewModel?.let { draft ->
            loadFromSources(draft.dayWallpaper.value, draft.nightWallpaper.value)
        }
    }

    private fun loadFromSources(
        dayWallpaper: WallpaperSource?,
        nightWallpaper: WallpaperSource?
    ) {
        (dayWallpaper as? WallpaperSource.LocalImage)?.let { img ->
            _dayEditState.value = PageEditState(
                uri = img.uri,
                transform = img.portraitTransform
            )
        }
        (nightWallpaper as? WallpaperSource.LocalImage)?.let { img ->
            _nightEditState.value = PageEditState(
                uri = img.uri,
                transform = img.portraitTransform
            )
        }
    }

    fun updateDayTransform(transform: WallpaperTransform) {
        _dayEditState.value = _dayEditState.value.copy(transform = transform)
    }

    fun updateNightTransform(transform: WallpaperTransform) {
        _nightEditState.value = _nightEditState.value.copy(transform = transform)
    }

    fun toggleBlur(currentPage: Int) {
        val current = if (currentPage == 0) {
            _dayEditState.value.transform
        } else {
            _nightEditState.value.transform
        }
        updateBlurLevel(currentPage, nextBlurRadius(current.blurRadius))
    }

    fun updateBlurLevel(currentPage: Int, blurRadius: Float) {
        if (currentPage == 0) {
            val current = _dayEditState.value.transform
            _dayEditState.value = _dayEditState.value.copy(
                transform = current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
        } else {
            val current = _nightEditState.value.transform
            _nightEditState.value = _nightEditState.value.copy(
                transform = current.copy(blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()))
            )
        }
    }

    fun updateBrightness(currentPage: Int, brightness: Float) {
        if (currentPage == 0) {
            val current = _dayEditState.value.transform
            _dayEditState.value = _dayEditState.value.copy(
                transform = current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
            )
        } else {
            val current = _nightEditState.value.transform
            _nightEditState.value = _nightEditState.value.copy(
                transform = current.copy(brightness = brightness.coerceIn(MinBrightness, MaxBrightness))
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
            transform = WallpaperTransform.Default
        )
    }

    fun replaceNightImage(uri: Uri) {
        _nightEditState.value = _nightEditState.value.copy(
            uri = uri,
            transform = WallpaperTransform.Default
        )
    }

    suspend fun saveChanges() {
        draftRuleViewModel?.let { draft ->
            _dayEditState.value.toLocalImage()?.let { draft.updateDayWallpaper(it) }
            _nightEditState.value.toLocalImage()?.let { draft.updateNightWallpaper(it) }
            return
        }

        val ruleId = ruleId ?: return
        val repository = repository ?: return

        val dayImage = _dayEditState.value.toLocalImage()
        val nightImage = _nightEditState.value.toLocalImage()

        repository.getRuleById(ruleId)?.let { rule ->
            repository.updateRule(
                rule.copy(
                    dayWallpaper = dayImage ?: rule.dayWallpaper,
                    nightWallpaper = nightImage ?: rule.nightWallpaper
                )
            )
        }
    }
}

private fun WallpaperDualCropViewModel.PageEditState.toLocalImage(): WallpaperSource.LocalImage? {
    return uri?.let {
        WallpaperSource.LocalImage(
            uri = it,
            portraitTransform = transform.clampForSave()
        )
    }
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
    val maxOffset = ((boundedScale - 1f) / 2f).coerceAtLeast(0f)
    return copy(
        scale = boundedScale,
        offsetX = offsetX.coerceIn(-maxOffset, maxOffset),
        offsetY = offsetY.coerceIn(-maxOffset, maxOffset),
        blurRadius = blurRadius.coerceIn(BlurLevels.first(), BlurLevels.last()),
        brightness = brightness.coerceIn(MinBrightness, MaxBrightness)
    )
}
