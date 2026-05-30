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
            if (!rule.enabled) {
                val currentRules = repository.getAllRulesOnce()
                repository.enableRuleExclusively(rule.id)

                currentRules.forEach { existingRule ->
                    if (existingRule.id != rule.id && existingRule.enabled) {
                        scheduler.cancelRule(existingRule)
                    }
                }

                scheduler.scheduleRule(rule.copy(enabled = true), applyImmediately = true)
            } else {
                repository.updateRule(rule.copy(enabled = false))
                scheduler.cancelRule(rule)
            }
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
}

