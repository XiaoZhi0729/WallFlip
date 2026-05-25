package com.xz.wallflip.domain.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

class WallpaperReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ruleId = intent.getLongExtra("rule_id", -1)
        if (ruleId == -1L) return

        val wallpaperMode = intent.getStringExtra("wallpaper_mode") ?: ""

        val workRequest = OneTimeWorkRequestBuilder<WallpaperWorker>()
            .setInputData(workDataOf(
                "rule_id" to ruleId,
                "wallpaper_mode" to wallpaperMode
            ))
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }
}
