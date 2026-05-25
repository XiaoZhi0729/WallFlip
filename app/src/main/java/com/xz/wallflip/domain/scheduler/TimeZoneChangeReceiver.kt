package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import com.xz.wallflip.WallFlipApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 时区变更广播接收器。
 *
 * 用户跨时区旅行或 DST 切换时，日出日落时间可能大幅变化。
 * 收到 ACTION_TIMEZONE_CHANGED 后：
 * 1. 取消所有 SunriseSunset 规则的旧闹钟
 * 2. 重新计算日出日落
 * 3. 设置新闹钟
 */
class TimeZoneChangeReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "TimeZoneChange"

        fun register(context: Context): TimeZoneChangeReceiver {
            val receiver = TimeZoneChangeReceiver()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            context.registerReceiver(receiver, filter)
            return receiver
        }

        fun unregister(context: Context, receiver: TimeZoneChangeReceiver) {
            context.unregisterReceiver(receiver)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIMEZONE_CHANGED) return

        Log.i(TAG, "Time zone changed, rescheduling sunrise/sunset rules")

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as WallFlipApp
                val repository = app.repository
                val scheduler = app.scheduler

                val rules = repository.getEnabledRules()
                rules.forEach { rule ->
                    // scheduleRule 内部会判断 trigger 类型，
                    // SunriseSunset 规则会执行 scheduleSunriseSunset，其他规则不变
                    scheduler.scheduleRule(rule, applyImmediately = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
