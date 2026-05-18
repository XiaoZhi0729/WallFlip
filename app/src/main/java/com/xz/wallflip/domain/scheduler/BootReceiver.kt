package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xz.wallflip.WallFlipApp
import com.xz.wallflip.service.KeepAliveService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            KeepAliveService.start(context)
            ScreenOffReceiver.register(context)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as WallFlipApp
                    val repository = app.repository
                    val scheduler = app.scheduler
                    val rules = repository.getEnabledRules()
                    rules.forEach { rule ->
                        scheduler.scheduleRule(rule, applyImmediately = true)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
