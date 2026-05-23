package com.xz.wallflip.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalTime

class RuleEditorViewModel(
    private val repository: RuleRepository,
    private val scheduler: WallpaperScheduler,
    val ruleId: Long?
) : ViewModel() {
    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _triggerType = MutableStateFlow(TriggerType.SYSTEM_THEME)
    val triggerType: StateFlow<TriggerType> = _triggerType.asStateFlow()

    private val _fixedTime = MutableStateFlow(LocalTime.of(8, 0))
    val fixedTime: StateFlow<LocalTime> = _fixedTime.asStateFlow()

    private val _dayWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val dayWallpaper: StateFlow<WallpaperSource?> = _dayWallpaper.asStateFlow()

    private val _nightWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val nightWallpaper: StateFlow<WallpaperSource?> = _nightWallpaper.asStateFlow()

    private var loadedDayWallpaper: WallpaperSource? = null
    private var loadedNightWallpaper: WallpaperSource? = null

    private val _lockScreenChangeEnabled = MutableStateFlow(false)
    val lockScreenChangeEnabled: StateFlow<Boolean> = _lockScreenChangeEnabled.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    init {
        if (ruleId != null) {
            loadRule(ruleId)
        }
    }

    private fun loadRule(id: Long) {
        viewModelScope.launch {
            repository.getRuleById(id)?.let { rule ->
                _name.value = rule.name
                _dayWallpaper.value = rule.dayWallpaper
                _nightWallpaper.value = rule.nightWallpaper
                loadedDayWallpaper = rule.dayWallpaper
                loadedNightWallpaper = rule.nightWallpaper
                _lockScreenChangeEnabled.value = rule.lockScreenChangeEnabled

                when (val trigger = rule.trigger) {
                    is TriggerCondition.FixedTime -> {
                        _triggerType.value = TriggerType.FIXED_TIME
                        _fixedTime.value = trigger.time
                    }
                    TriggerCondition.SystemThemeMode -> {
                        _triggerType.value = TriggerType.SYSTEM_THEME
                    }
                }
            }
        }
    }

    fun updateName(newName: String) {
        _name.value = newName
    }

    fun updateTriggerType(type: TriggerType) {
        _triggerType.value = type
    }

    fun updateFixedTime(time: LocalTime) {
        _fixedTime.value = time
    }

    fun updateDayWallpaper(source: WallpaperSource) {
        _dayWallpaper.value = source
    }

    fun updateNightWallpaper(source: WallpaperSource) {
        _nightWallpaper.value = source
    }

    fun syncSavedWallpapers(dayWallpaper: WallpaperSource, nightWallpaper: WallpaperSource?) {
        _dayWallpaper.value = dayWallpaper
        _nightWallpaper.value = nightWallpaper
        loadedDayWallpaper = dayWallpaper
        loadedNightWallpaper = nightWallpaper
    }

    fun updateLockScreenChangeEnabled(enabled: Boolean) {
        _lockScreenChangeEnabled.value = enabled
    }

    fun clearSaveError() {
        _saveError.value = null
    }

    private fun resolveWallpaperForSave(
        current: WallpaperSource?,
        loaded: WallpaperSource?,
        latest: WallpaperSource?
    ): WallpaperSource? {
        return if (current != loaded) current ?: latest else latest
    }

    fun saveRule(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val trigger = when (_triggerType.value) {
                TriggerType.FIXED_TIME -> TriggerCondition.FixedTime(_fixedTime.value)
                TriggerType.SYSTEM_THEME -> TriggerCondition.SystemThemeMode
            }

            if (ruleId == null) {
                val daySource = _dayWallpaper.value
                val nightSource = _nightWallpaper.value
                if (daySource == null) {
                    _saveError.value = "请选择日间壁纸"
                    return@launch
                }
                if (nightSource == null) {
                    _saveError.value = "请选择夜间壁纸"
                    return@launch
                }

                val rule = WallpaperRule(
                    id = 0,
                    name = _name.value.ifBlank { "未命名规则" },
                    enabled = false,
                    trigger = trigger,
                    dayWallpaper = daySource,
                    nightWallpaper = nightSource,
                    lockScreenChangeEnabled = _lockScreenChangeEnabled.value
                )

                repository.insertRule(rule)

                onSuccess()
                return@launch
            }

            val existingRule = repository.getRuleById(ruleId)
            if (existingRule == null) {
                _saveError.value = "规则已被删除"
                return@launch
            }

            val daySource = resolveWallpaperForSave(
                current = _dayWallpaper.value,
                loaded = loadedDayWallpaper,
                latest = existingRule.dayWallpaper
            ) ?: existingRule.dayWallpaper
            val nightSource = resolveWallpaperForSave(
                current = _nightWallpaper.value,
                loaded = loadedNightWallpaper,
                latest = existingRule.nightWallpaper
            )

            if (nightSource == null) {
                _saveError.value = "请选择夜间壁纸"
                return@launch
            }

            val rule = existingRule.copy(
                name = _name.value.ifBlank { "未命名规则" },
                trigger = trigger,
                dayWallpaper = daySource,
                nightWallpaper = nightSource,
                lockScreenChangeEnabled = _lockScreenChangeEnabled.value
            )

            repository.updateRule(rule)

            _dayWallpaper.value = daySource
            _nightWallpaper.value = nightSource
            loadedDayWallpaper = daySource
            loadedNightWallpaper = nightSource

            if (rule.enabled) {
                scheduler.scheduleRule(rule, applyImmediately = true)
            }

            onSuccess()
        }
    }
}

enum class TriggerType {
    SYSTEM_THEME,
    FIXED_TIME
}
