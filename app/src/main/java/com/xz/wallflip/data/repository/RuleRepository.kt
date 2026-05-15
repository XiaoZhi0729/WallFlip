package com.xz.wallflip.data.repository

import com.xz.wallflip.data.local.Converters
import com.xz.wallflip.data.local.RuleDao
import com.xz.wallflip.data.model.WallpaperRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RuleRepository(private val ruleDao: RuleDao) {
    fun getAllRules(): Flow<List<WallpaperRule>> {
        return ruleDao.getAllRules().map { entities ->
            entities.map { Converters.ruleEntityToModel(it) }
        }
    }

    suspend fun getRuleById(id: Long): WallpaperRule? {
        return ruleDao.getRuleById(id)?.let { Converters.ruleEntityToModel(it) }
    }

    suspend fun getEnabledRules(): List<WallpaperRule> {
        return ruleDao.getEnabledRules().map { Converters.ruleEntityToModel(it) }
    }

    suspend fun getAllRulesOnce(): List<WallpaperRule> {
        return ruleDao.getAllRulesOnce().map { Converters.ruleEntityToModel(it) }
    }

    suspend fun insertRule(rule: WallpaperRule): Long {
        return ruleDao.insertRule(Converters.ruleModelToEntity(rule))
    }

    suspend fun updateRule(rule: WallpaperRule) {
        ruleDao.updateRule(Converters.ruleModelToEntity(rule))
    }

    suspend fun updateRules(rules: List<WallpaperRule>) {
        ruleDao.updateRules(rules.map { Converters.ruleModelToEntity(it) })
    }

    suspend fun deleteRule(rule: WallpaperRule) {
        ruleDao.deleteRule(Converters.ruleModelToEntity(rule))
    }

    suspend fun deleteRuleById(id: Long) {
        ruleDao.deleteRuleById(id)
    }

    suspend fun deleteRulesByIds(ids: List<Long>) {
        ruleDao.deleteRulesByIds(ids)
    }

    suspend fun enableRuleExclusively(ruleId: Long) {
        ruleDao.enableRuleExclusively(ruleId)
    }

    suspend fun enableRuleExclusivelyWithout(excludeRuleId: Long) {
        ruleDao.enableRuleExclusivelyWithout(excludeRuleId)
    }

    suspend fun insertRuleAndEnableExclusively(rule: WallpaperRule): Pair<Long, List<WallpaperRule>> {
        val (newId, previouslyEnabled) = ruleDao.insertRuleAndEnableExclusively(Converters.ruleModelToEntity(rule))
        return Pair(newId, previouslyEnabled.map { Converters.ruleEntityToModel(it) })
    }

    suspend fun updateRuleAndEnableExclusively(rule: WallpaperRule): List<WallpaperRule> {
        val previouslyEnabled = ruleDao.updateRuleAndEnableExclusively(Converters.ruleModelToEntity(rule))
        return previouslyEnabled.map { Converters.ruleEntityToModel(it) }
    }
}
