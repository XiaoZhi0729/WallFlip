package com.xz.wallflip.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: RuleRepository,
    private val scheduler: WallpaperScheduler
) : ViewModel() {
    private val _rules = MutableStateFlow<List<WallpaperRule>>(emptyList())
    val rules: StateFlow<List<WallpaperRule>> = _rules.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isInSelectionMode = MutableStateFlow(false)
    val isInSelectionMode: StateFlow<Boolean> = _isInSelectionMode.asStateFlow()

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
                // 原子性：数据库层面禁用其他规则 + 启用目标规则
                repository.enableRuleExclusively(rule.id)

                // 取消被禁用的规则的闹钟
                _rules.value.forEach { existingRule ->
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
            orderedRules.forEachIndexed { index, rule ->
                if (rule.sortOrder != index) {
                    repository.updateRule(rule.copy(sortOrder = index))
                }
            }
        }
    }
}
