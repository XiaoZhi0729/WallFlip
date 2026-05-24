package com.xz.wallflip.ui.welcome

import com.xz.wallflip.domain.wallpaper.CacheBackfillProgress

internal enum class CacheUpdateStage {
    Ready,
    Updating,
    Completed
}

internal enum class CheckState {
    Idle,
    Checking,
    ReadyToDownload,
    Downloading,
    DownloadPaused,
    DownloadFailed
}

data class UpdateSection(
    val title: String,
    val content: List<String>
)

internal fun progressText(progress: CacheBackfillProgress): String {
    return if (progress.total > 0) {
        "正在处理 ${progress.completed} / ${progress.total}"
    } else {
        "正在检查需要更新的图片缓存"
    }
}
