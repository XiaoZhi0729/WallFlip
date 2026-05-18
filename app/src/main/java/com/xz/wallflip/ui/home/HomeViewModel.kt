package com.xz.wallflip.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperHelper
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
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

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isInSelectionMode = MutableStateFlow(false)
    val isInSelectionMode: StateFlow<Boolean> = _isInSelectionMode.asStateFlow()

    private val _isLiveWallpaperActive = MutableStateFlow(false)
    val isLiveWallpaperActive: StateFlow<Boolean> = _isLiveWallpaperActive.asStateFlow()

    private val _showLiveWallpaperGuide = MutableStateFlow(false)
    val showLiveWallpaperGuide: StateFlow<Boolean> = _showLiveWallpaperGuide.asStateFlow()

    private val appPreferences = AppPreferences(context)

    init {
        loadRules()
        checkLiveWallpaperStatus()

        viewModelScope.launch {
            _rules.collect { newRules ->
                if (newRules.isEmpty()) {
                    _isInSelectionMode.value = false
                    _selectedIds.value = emptySet()
                }
            }
        }
    }

    private fun checkLiveWallpaperStatus() {
        _isLiveWallpaperActive.value = LiveWallpaperHelper.isWallFlipLiveWallpaperActive(context)
        _showLiveWallpaperGuide.value = !_isLiveWallpaperActive.value && !appPreferences.liveWallpaperGuideDismissed
    }

    fun dismissLiveWallpaperGuide() {
        appPreferences.liveWallpaperGuideDismissed = true
        _showLiveWallpaperGuide.value = false
    }

    fun refreshLiveWallpaperStatus() {
        checkLiveWallpaperStatus()
    }

    private fun loadRules() {
        viewModelScope.launch {
            repository.getAllRules().collect { ruleList ->
                _rules.value = ruleList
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

    fun selectRuleRange(startIndex: Int, endIndex: Int) {
        val rulesList = _rules.value
        if (rulesList.isEmpty()) return

        val minIndex = minOf(startIndex, endIndex).coerceIn(0, rulesList.lastIndex)
        val maxIndex = maxOf(startIndex, endIndex).coerceIn(0, rulesList.lastIndex)

        val rangeIds = rulesList
            .subList(minIndex, maxIndex + 1)
            .map { it.id }
            .toSet()

        _selectedIds.value = rangeIds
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
                .forEach { scheduler.cancelRule(it) }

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
