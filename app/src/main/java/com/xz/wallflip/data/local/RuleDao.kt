package com.xz.wallflip.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RuleDao {
    @Query("SELECT * FROM rules ORDER BY sortOrder ASC, createdAt DESC")
    abstract fun getAllRules(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rules ORDER BY sortOrder ASC, createdAt DESC")
    abstract suspend fun getAllRulesOnce(): List<RuleEntity>

    @Query("SELECT * FROM rules WHERE id = :id")
    abstract suspend fun getRuleById(id: Long): RuleEntity?

    @Query("SELECT * FROM rules WHERE enabled = 1 ORDER BY sortOrder ASC")
    abstract suspend fun getEnabledRules(): List<RuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRule(rule: RuleEntity): Long

    @Update
    abstract suspend fun updateRule(rule: RuleEntity)

    @Transaction
    open suspend fun updateRules(rules: List<RuleEntity>) {
        rules.forEach { updateRule(it) }
    }

    @Delete
    abstract suspend fun deleteRule(rule: RuleEntity)

    @Query("DELETE FROM rules WHERE id = :id")
    abstract suspend fun deleteRuleById(id: Long)

    @Query("DELETE FROM rules WHERE id IN (:ids)")
    abstract suspend fun deleteRulesByIds(ids: List<Long>)

    @Query("UPDATE rules SET enabled = 0 WHERE id != :ruleId")
    abstract suspend fun disableOtherRules(ruleId: Long)

    @Query("UPDATE rules SET enabled = 0")
    abstract suspend fun disableAllRules()

    @Query("UPDATE rules SET enabled = 1 WHERE id = :ruleId")
    abstract suspend fun enableRule(ruleId: Long)

    @Transaction
    open suspend fun enableRuleExclusively(ruleId: Long) {
        disableOtherRules(ruleId)
        if (ruleId != 0L) {
            enableRule(ruleId)
        }
    }

    @Transaction
    open suspend fun enableRuleExclusivelyWithout(excludeRuleId: Long) {
        disableOtherRules(excludeRuleId)
    }

    @Transaction
    open suspend fun insertRuleAndEnableExclusively(rule: RuleEntity): Pair<Long, List<RuleEntity>> {
        val previouslyEnabled = getEnabledRules()
        val newId = insertRule(rule)
        enableRuleExclusively(newId)
        return Pair(newId, previouslyEnabled)
    }

    @Transaction
    open suspend fun updateRuleAndEnableExclusively(rule: RuleEntity): List<RuleEntity> {
        val previouslyEnabled = getEnabledRules().filter { it.id != rule.id }
        updateRule(rule)
        enableRuleExclusively(rule.id)
        return previouslyEnabled
    }
}
