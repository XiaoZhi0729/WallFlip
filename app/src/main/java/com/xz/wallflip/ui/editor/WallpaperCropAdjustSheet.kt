package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.ui.components.TransformedWallpaperImage
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.window.WindowBottomSheet

@Composable
fun WallpaperCropAdjustSheet(
    show: Boolean,
    uri: Uri?,
    slot: WallpaperSlot?,
    onDismiss: () -> Unit,
    onConfirm: (WallpaperSource.LocalImage) -> Unit
) {
    if (uri == null || slot == null) return

    var portraitTransform by remember(uri) { mutableStateOf(WallpaperTransform.Default) }
    var landscapeTransform by remember(uri) { mutableStateOf(WallpaperTransform.Default) }
    var editingTarget by remember(uri) { mutableStateOf(PreviewTarget.Portrait) }

    WindowBottomSheet(
        show = show,
        title = "调整${if (slot == WallpaperSlot.LOCK) "锁屏" else "桌面"}壁纸",
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "拖动图片调整位置，双指缩放",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewTab(
                    selected = editingTarget == PreviewTarget.Portrait,
                    label = "竖屏 9:16",
                    onClick = { editingTarget = PreviewTarget.Portrait },
                    modifier = Modifier.weight(1f)
                )
                PreviewTab(
                    selected = editingTarget == PreviewTarget.Landscape,
                    label = "横屏 16:9",
                    onClick = { editingTarget = PreviewTarget.Landscape },
                    modifier = Modifier.weight(1f)
                )
            }

            val currentTransform = if (editingTarget == PreviewTarget.Portrait) portraitTransform else landscapeTransform
            val targetAspect = if (editingTarget == PreviewTarget.Portrait) 9f / 16f else 16f / 9f
            var containerSize by remember { mutableStateOf(IntSize.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .aspectRatio(targetAspect)
                    .clip(miuixShape(24.dp))
                    .background(MiuixTheme.colorScheme.surfaceVariant)
                    .onSizeChanged { containerSize = it }
                    .pointerInput(currentTransform) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            if (containerSize.width > 0 && containerSize.height > 0) {
                                val next = currentTransform.copy(
                                    scale = (currentTransform.scale * zoom).coerceIn(1f, 5f),
                                    offsetX = (currentTransform.offsetX + pan.x / containerSize.width).coerceIn(-1f, 1f),
                                    offsetY = (currentTransform.offsetY + pan.y / containerSize.height).coerceIn(-1f, 1f),
                                    rotationDegrees = currentTransform.rotationDegrees + rotation
                                )
                                if (editingTarget == PreviewTarget.Portrait) {
                                    portraitTransform = next
                                } else {
                                    landscapeTransform = next
                                }
                            }
                        }
                    }
            ) {
                TransformedWallpaperImage(
                    model = uri,
                    transform = currentTransform
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniPreview(
                    uri = uri,
                    transform = portraitTransform,
                    aspectRatio = 9f / 16f,
                    label = "竖屏",
                    modifier = Modifier.weight(1f)
                )
                MiniPreview(
                    uri = uri,
                    transform = landscapeTransform,
                    aspectRatio = 16f / 9f,
                    label = "横屏",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    text = "重置",
                    onClick = {
                        if (editingTarget == PreviewTarget.Portrait) {
                            portraitTransform = WallpaperTransform.Default
                        } else {
                            landscapeTransform = WallpaperTransform.Default
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onConfirm(
                            WallpaperSource.LocalImage(
                                uri = uri,
                                portraitTransform = portraitTransform,
                                landscapeTransform = landscapeTransform
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("确认")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PreviewTab(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.border(
            width = if (selected) 2.dp else 0.dp,
            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.outline.copy(alpha = 0f),
            shape = miuixShape(16.dp)
        ),
        onClick = onClick,
        insideMargin = PaddingValues(10.dp)
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MiniPreview(
    uri: Uri,
    transform: WallpaperTransform,
    aspectRatio: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 56.dp / aspectRatio)
                .clip(miuixShape(12.dp))
                .background(MiuixTheme.colorScheme.surfaceVariant)
        ) {
            TransformedWallpaperImage(
                model = uri,
                transform = transform
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions
        )
    }
}

private enum class PreviewTarget {
    Portrait,
    Landscape
}
