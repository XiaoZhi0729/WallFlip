package com.xz.wallflip.update

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val bgColor = if (isDark) Color(0xFF242424) else Color(0xFFFFFFFF)
    val btnColor = if (isDark) Color(0xFF434343) else Color(0xFFF0F0F0)
    val textColor = if (isDark) Color.White else Color.Black

    var show by remember { mutableStateOf(true) }

    OverlayDialog(
        show = show,
        title = "发现新版本 ${info.versionName}",
        summary = info.changelog.ifBlank { null },
        backgroundColor = bgColor,
        exitDurationMillis = 360,
        onDismissRequest = { show = false },
        onDismissFinished = onDismiss,
        content = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    text = "稍后再说",
                    onClick = { show = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(color = btnColor, textColor = textColor)
                )
                Spacer(Modifier.width(20.dp))
                TextButton(
                    text = "前往下载",
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)))
                        show = false
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(color = btnColor, textColor = MiuixTheme.colorScheme.primary)
                )
            }
        }
    )
}
