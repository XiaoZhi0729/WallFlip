package com.xz.wallflip.domain.scheduler

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.data.model.TriggerCondition
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * 每日预计算 Worker。
 *
 * **执行策略**：每天 22:00 执行，预算 **次日** 的日出日落时间并设好 AlarmManager。
 * 预留 8+ 小时容错窗口，确保即使 Doze 推迟执行，闹钟也能在日出前设好。
 *
 * **单 Worker 模式**：全局唯一 `"daily_recalculate"`，内部遍历所有启用的
 * SunriseSunset 规则统一处理，避免多规则场景下的冗余 Worker。
 *
 * **链式自注册**：执行完毕后，若仍有活跃的 SunriseSunset 规则，
 * 注册下一次今日 22:00 的 Worker；若无活跃规则则停止链。
 */
class DailyRecalculateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "DailyRecalculate"
        private const val WORK_NAME = "daily_recalculate"

        /** 每天在 22:00 预计算次日日出日落 */
        private val RECALC_TIME = LocalTime.of(22, 0)

        /**
         * 计算到下一次 22:00 的延迟毫秒数。
         *
         * Worker 在 D 日 22:00 执行，targetDate = D+1，
         * 计算 D+1 的日出日落，并为 D+1 的日出/日落设定 AlarmManager。
         * 若 Worker 因 Doze 延迟到 D+1 凌晨才执行，targetDate 仍为 D+1（当天），
         * 此时闹钟仍可及时设定，因为距日出至少还有数小时。
         */
        fun scheduleNext(context: Context) {
            val now = LocalDateTime.now()
            val candidate = LocalDateTime.of(LocalDate.now(), RECALC_TIME)
            val nextRecalc = if (candidate.isAfter(now)) candidate else candidate.plusDays(1)

            val delayMillis =
                nextRecalc.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() -
                        now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val workRequest = OneTimeWorkRequestBuilder<DailyRecalculateWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putString("target_date", nextRecalc.toLocalDate().plusDays(1).toString()).build())
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )

            Log.d(TAG, "scheduleNext: next recalc at $nextRecalc, delay=${delayMillis}ms")
        }
    }

    override suspend fun doWork(): Result {
        val targetDate = inputData.getString("target_date")?.let { LocalDate.parse(it) }
            ?: LocalDate.now().plusDays(1)

        Log.d(TAG, "doWork: targeting date $targetDate")

        val app = applicationContext as WallFlipApp
        val repository = app.repository
        val scheduler = app.scheduler

        val activeRules = repository.getEnabledRules()
            .filter { it.trigger is TriggerCondition.SunriseSunset }

        if (activeRules.isEmpty()) {
            Log.d(TAG, "doWork: no active sunrise/sunset rules, stopping chain")
            return Result.success()
        }

        for (rule in activeRules) {
            val trigger = rule.trigger as TriggerCondition.SunriseSunset
            scheduler.rescheduleSunriseSunset(rule, trigger)
            Log.d(TAG, "doWork: rescheduled rule ${rule.id}")
        }

        scheduleNext(applicationContext)
        return Result.success()
    }
}
