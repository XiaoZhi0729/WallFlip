package com.xz.wallflip.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperHelper
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val context: Context,
    private val repository: RuleRepository,
    private val scheduler: WallpaperScheduler
) : ViewModel() {
    private val _rules = MutableStateFlow<List<WallpaperRule>>(emptyList())
    val rules: StateFlow<List<WallpaperRule>> = _rules.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isInSelectionMode = MutableStateFlow(false)
    val isInSelectionMode: StateFlow<Boolean> = _isInSelectionMode.asStateFlow()

    private val _isLiveWallpaperActive = MutableStateFlow(false)
    val isLiveWallpaperActive: StateFlow<Boolean> = _isLiveWallpaperActive.asStateFlow()

    private val _showLiveWallpaperGuide = MutableStateFlow(false)
    val showLiveWallpaperGuide: StateFlow<Boolean> = _showLiveWallpaperGuide.asStateFlow()

    private val appPreferences = com.xz.wallflip.data.preferences.AppPreferences(context)

    private val _developerModeEnabled = MutableStateFlow(appPreferences.developerModeEnabled)
    val developerModeEnabled: StateFlow<Boolean> = _developerModeEnabled.asStateFlow()

    private var liveWallpaperGuideDismissed = false

    init {
        loadRules()

        viewModelScope.launch {
            _rules.collect { newRules ->
                if (newRules.isEmpty()) {
                    _isInSelectionMode.value = false
                    _selectedIds.value = emptySet()
                }
            }
        }

        checkLiveWallpaperStatus()
    }

    private fun checkLiveWallpaperStatus(): Boolean {
        val isActive = LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)
        _isLiveWallpaperActive.value = isActive
        _showLiveWallpaperGuide.value = !isActive && !liveWallpaperGuideDismissed
        return isActive
    }

    fun dismissLiveWallpaperGuide() {
        liveWallpaperGuideDismissed = true
        _showLiveWallpaperGuide.value = false
    }

    fun refreshLiveWallpaperStatus() {
        viewModelScope.launch {
            repeat(4) { attempt ->
                if (checkLiveWallpaperStatus()) return@launch
                if (attempt < 3) delay(500)
            }
        }
    }

    private fun loadRules() {
        viewModelScope.launch {
            repository.getAllRules().collect { ruleList ->
                _rules.value = ruleList
                _isLoaded.value = true
            }
        }
    }

    fun toggleRuleEnabled(rule: WallpaperRule) {
        viewModelScope.launch {
            // 只允许"启用"，不允许手动关闭：enableRuleExclusively 保证任何时刻恰好一个规则启用，
            // 手动关闭正在使用的规则会造成"规则已关但壁纸仍在用"的逻辑矛盾。
            // 关闭只通过"启用另一个规则时自动取消上一个"来发生。
            if (rule.enabled) return@launch

            val currentRules = repository.getAllRulesOnce()
            repository.enableRuleExclusively(rule.id)

            currentRules.forEach { existingRule ->
                if (existingRule.id != rule.id && existingRule.enabled) {
                    scheduler.cancelRule(existingRule)
                }
            }

            scheduler.scheduleRule(rule.copy(enabled = true), applyImmediately = true)
        }
    }

    fun deleteRule(rule: WallpaperRule) {
        viewModelScope.launch {
            scheduler.cancelRule(rule)
            com.xz.wallflip.domain.wallpaper.WallpaperRenderCache.evict(context, rule.id)
            repository.deleteRule(rule)
        }
    }

    fun enterSelectionMode(ruleId: Long) {
        _isInSelectionMode.value = true
        _selectedIds.value = setOf(ruleId)
    }

    fun enterSelectionMode() {
        _isInSelectionMode.value = true
        _selectedIds.value = emptySet()
    }

    fun selectRule(ruleId: Long) {
        _selectedIds.value = _selectedIds.value + ruleId
    }

    fun applyRuleRangeSelection(
        startIndex: Int,
        endIndex: Int,
        baseSelectedIds: Set<Long>,
        selected: Boolean
    ) {
        val rulesList = _rules.value
        if (rulesList.isEmpty()) return

        val minIndex = minOf(startIndex, endIndex).coerceIn(0, rulesList.lastIndex)
        val maxIndex = maxOf(startIndex, endIndex).coerceIn(0, rulesList.lastIndex)

        val rangeIds = rulesList
            .subList(minIndex, maxIndex + 1)
            .map { it.id }
            .toSet()

        _selectedIds.value = if (selected) {
            baseSelectedIds + rangeIds
        } else {
            baseSelectedIds - rangeIds
        }
    }

    fun toggleSelection(ruleId: Long) {
        val current = _selectedIds.value
        _selectedIds.value = if (ruleId in current) {
            current - ruleId
        } else {
            current + ruleId
        }
    }

    fun exitSelectionMode() {
        _isInSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun toggleSelectAll() {
        val allIds = _rules.value.map { it.id }.toSet()
        _selectedIds.value = if (_selectedIds.value == allIds) emptySet() else allIds
    }

    fun deleteSelected() {
        viewModelScope.launch {
            val ids = _selectedIds.value
            if (ids.isEmpty()) return@launch

            _rules.value
                .filter { it.id in ids }
                .forEach {
                    scheduler.cancelRule(it)
                    com.xz.wallflip.domain.wallpaper.WallpaperRenderCache.evict(context, it.id)
                }

            repository.deleteRulesByIds(ids.toList())

            _selectedIds.value = emptySet()
            _isInSelectionMode.value = false
        }
    }

    fun reorderRules(orderedRules: List<WallpaperRule>) {
        viewModelScope.launch {
            val rulesWithUpdatedOrder = orderedRules.mapIndexed { index, rule ->
                rule.copy(sortOrder = index)
            }
            repository.updateRules(rulesWithUpdatedOrder)
        }
    }

    fun refreshDeveloperMode() {
        _developerModeEnabled.value = appPreferences.developerModeEnabled
    }

    fun addDebugRules() {
        viewModelScope.launch {
            repeat(30) { i ->
                repository.insertRule(
                    WallpaperRule(
                        name = "测试规则 ${i + 1}",
                        trigger = com.xz.wallflip.data.model.TriggerCondition.SystemThemeMode,
                        dayLockWallpaper = com.xz.wallflip.data.model.WallpaperSource.SolidColor(0xFF888888.toInt())
                    )
                )
            }
        }
    }

    fun deleteDebugRules() {
        viewModelScope.launch {
            val testRuleIds = repository.getAllRulesOnce()
                .filter { it.name.startsWith("测试规则") }
                .map { it.id }
            if (testRuleIds.isNotEmpty()) {
                repository.deleteRulesByIds(testRuleIds)
            }
        }
    }
}

