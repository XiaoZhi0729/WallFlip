package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.xz.wallflip.data.model.WallpaperTransform
import com.xz.wallflip.ui.components.TransformedWallpaperImage
import top.yukonga.miuix.kmp.blur.LayerBackdrop

@Composable
fun WallpaperCropCanvas(
    uri: Uri?,
    transform: WallpaperTransform,
    onTransformChange: (WallpaperTransform) -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTransformGestures(
                    panZoomLock = false
                ) { _, pan, zoom, rotation ->
                    if (containerSize.width > 0 && containerSize.height > 0) {
                        val next = transform.copy(
                            scale = (transform.scale * zoom).coerceIn(1f, 5f),
                            offsetX = (transform.offsetX + pan.x / containerSize.width).coerceIn(-1f, 1f),
                            offsetY = (transform.offsetY + pan.y / containerSize.height).coerceIn(-1f, 1f),
                            rotationDegrees = transform.rotationDegrees + rotation
                        )
                        onTransformChange(next)
                    }
                }
            }
    ) {
        if (uri != null) {
            TransformedWallpaperImage(
                model = uri,
                transform = transform,
                backdrop = backdrop
            )
        }
    }
}
