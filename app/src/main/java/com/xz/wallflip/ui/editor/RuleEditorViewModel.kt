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
    private val ruleId: Long?
) : ViewModel() {
    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _triggerType = MutableStateFlow(TriggerType.DAY_NIGHT)
    val triggerType: StateFlow<TriggerType> = _triggerType.asStateFlow()

    private val _fixedTime = MutableStateFlow(LocalTime.of(8, 0))
    val fixedTime: StateFlow<LocalTime> = _fixedTime.asStateFlow()

    private val _sunriseOffsetMinutes = MutableStateFlow(0)
    val sunriseOffsetMinutes: StateFlow<Int> = _sunriseOffsetMinutes.asStateFlow()

    private val _sunsetOffsetMinutes = MutableStateFlow(0)
    val sunsetOffsetMinutes: StateFlow<Int> = _sunsetOffsetMinutes.asStateFlow()

    private val _dayWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val dayWallpaper: StateFlow<WallpaperSource?> = _dayWallpaper.asStateFlow()

    private val _nightWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val nightWallpaper: StateFlow<WallpaperSource?> = _nightWallpaper.asStateFlow()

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

                when (val trigger = rule.trigger) {
                    is TriggerCondition.FixedTime -> {
                        _triggerType.value = TriggerType.FIXED_TIME
                        _fixedTime.value = trigger.time
                    }
                    is TriggerCondition.DayNightMode -> {
                        _triggerType.value = TriggerType.DAY_NIGHT
                        _sunriseOffsetMinutes.value = trigger.sunriseOffsetMinutes
                        _sunsetOffsetMinutes.value = trigger.sunsetOffsetMinutes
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

    fun updateSunriseOffsetMinutes(minutes: Int) {
        _sunriseOffsetMinutes.value = minutes
    }

    fun updateSunsetOffsetMinutes(minutes: Int) {
        _sunsetOffsetMinutes.value = minutes
    }

    fun updateDayWallpaper(source: WallpaperSource) {
        _dayWallpaper.value = source
    }

    fun updateNightWallpaper(source: WallpaperSource) {
        _nightWallpaper.value = source
    }

    fun saveRule(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val daySource = _dayWallpaper.value ?: return@launch

            val trigger = when (_triggerType.value) {
                TriggerType.FIXED_TIME -> TriggerCondition.FixedTime(_fixedTime.value)
                TriggerType.DAY_NIGHT -> TriggerCondition.DayNightMode(
                    sunriseOffsetMinutes = _sunriseOffsetMinutes.value,
                    sunsetOffsetMinutes = _sunsetOffsetMinutes.value
                )
            }

            val rule = WallpaperRule(
                id = ruleId ?: 0,
                name = _name.value.ifBlank { "未命名规则" },
                enabled = true,
                trigger = trigger,
                dayWallpaper = daySource,
                nightWallpaper = _nightWallpaper.value
            )

            // 先获取当前启用的规则 ID（用于后续取消闹钟），在 DB 写入之前
            val previouslyEnabledIds = repository.getAllRulesOnce()
                .filter { it.enabled && it.id != rule.id }
                .map { it.id to it.trigger }
                .toList()

            val savedRuleId = if (ruleId == null) {
                val newId = repository.insertRule(rule)
                // 原子性禁用其他规则 + 启用新规则
                repository.enableRuleExclusively(newId)
                newId
            } else {
                repository.updateRule(rule)
                repository.enableRuleExclusively(ruleId)
                ruleId
            }

            // 取消之前被禁用的规则的闹钟
            repository.getAllRulesOnce().forEach { existingRule ->
                if (existingRule.id != savedRuleId && !existingRule.enabled) {
                    val wasEnabled = previouslyEnabledIds.any { it.first == existingRule.id }
                    if (wasEnabled) {
                        scheduler.cancelRule(existingRule)
                    }
                }
            }

            scheduler.scheduleRule(rule.copy(id = savedRuleId, enabled = true), applyImmediately = true)

            onSuccess()
        }
    }
}

enum class TriggerType {
    DAY_NIGHT,
    FIXED_TIME
}
