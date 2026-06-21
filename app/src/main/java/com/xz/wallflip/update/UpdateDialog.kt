package com.xz.wallflip.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.kyant.backdrop.Backdrop
import com.xz.wallflip.ui.components.DialogItemData
import com.xz.wallflip.ui.components.WallFlipDialog
import com.xz.wallflip.ui.components.rememberDialogState
import com.xz.wallflip.ui.components.showDialog

@Composable
fun UpdateDialog(
    info: UpdateInfo,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit = {},
) {
    val dialogState = rememberDialogState()

    LaunchedEffect(info) {
        dialogState.showDialog(
            title = "发现新版本 ${info.versionName}",
            message = info.changelog.ifBlank { null },
            items = listOf(
                DialogItemData("稍后再说", isPrimary = false) { onDismiss() },
                DialogItemData("前往下载") {
                    onStartDownload()
                    onDismiss()
                }
            )
        )
    }

    WallFlipDialog(dialogState = dialogState, backdrop = backdrop)
}
