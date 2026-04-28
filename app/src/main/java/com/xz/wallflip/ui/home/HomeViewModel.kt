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

    init {
        loadRules()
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
}
