package com.xz.wallflip.ui.components

import android.graphics.BlurMaskFilter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.effect
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.miuixCapsuleShape
import com.xz.wallflip.utils.animation.Springs
import com.xz.wallflip.ui.components.glasense.material.MaterialRecipes
import com.xz.wallflip.ui.components.glasense.material.rememberMaterialRenderEffect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Immutable
data class DialogItemData(
    val text: String,
    val isDestructive: Boolean = false,
    val isPrimary: Boolean = true,
    val onClick: () -> Unit
)

@Immutable
data class DialogState(
    val isVisible: Boolean = false,
    val items: List<DialogItemData> = emptyList(),
    val title: String = "",
    val message: String? = null,
)

@Composable
fun rememberDialogState() = remember { mutableStateOf(DialogState()) }

fun MutableState<DialogState>.showDialog(
    title: String,
    message: String? = null,
    items: List<DialogItemData>
) {
    value = DialogState(isVisible = true, title = title, message = message, items = items)
}

fun MutableState<DialogState>.dismissDialog() {
    value = DialogState()
}

@Composable
fun WallFlipDialog(
    dialogState: MutableState<DialogState>,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val state = dialogState.value
    val interactionSource = remember { MutableInteractionSource() }
    val darkTheme = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val screenWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }

    val dialogShape = miuixShape(24.dp)
    val dialogCorner = 24.dp
    val shadowRadiusPx = with(LocalDensity.current) { 32.dp.toPx() }
    val shadowDyPx = with(LocalDensity.current) { 16.dp.toPx() }
    val shadowBaseColor = if (darkTheme) Color.Black.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f)
    val shadowPaint = remember {
        Paint().nativePaint.apply {
            isAntiAlias = true
            maskFilter = BlurMaskFilter(shadowRadiusPx, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val material = rememberMaterialRenderEffect(MaterialRecipes.regular())
    val scope = rememberCoroutineScope()

    if (state.isVisible) {
        var isReady by remember { mutableStateOf(true) }
        val scaleAni = remember { Animatable(1.15f) }
        val alphaAni = remember { Animatable(0f) }
        val alphaAni2 = remember { Animatable(0f) }

        LaunchedEffect(isReady) {
            if (isReady) {
                coroutineScope {
                    launch {
                        scaleAni.animateTo(1f, Springs.smooth(durationMillis = 350, visibilityThreshold = 0.0001f))
                    }
                    launch { alphaAni.animateTo(1f, tween(300)) }
                    launch { alphaAni2.animateTo(1f, tween(300)) }
                }
            }
        }

        BackHandler { }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = alphaAni2.value }
                    .background(Color.Black.copy(0.4f))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = true,
                        onClick = {}
                    )
            )

            Box(
                modifier = modifier
                    .width(screenWidth - 96.dp)
                    .drawBehind {
                        val currentAlpha = alphaAni.value
                        if (currentAlpha > 0f) {
                            val paintColor = shadowBaseColor.copy(alpha = shadowBaseColor.alpha * currentAlpha)
                            shadowPaint.color = paintColor.toArgb()
                            drawIntoCanvas { canvas ->
                                canvas.save()
                                canvas.translate(0f, shadowDyPx)
                                val outline = dialogShape.createOutline(size, layoutDirection, this)
                                when (outline) {
                                    is androidx.compose.ui.graphics.Outline.Rectangle ->
                                        canvas.nativeCanvas.drawRect(
                                            outline.rect.left, outline.rect.top,
                                            outline.rect.right, outline.rect.bottom,
                                            shadowPaint
                                        )
                                    is androidx.compose.ui.graphics.Outline.Rounded ->
                                        canvas.nativeCanvas.drawRoundRect(
                                            outline.roundRect.left, outline.roundRect.top,
                                            outline.roundRect.right, outline.roundRect.bottom,
                                            outline.roundRect.bottomLeftCornerRadius.x,
                                            outline.roundRect.bottomLeftCornerRadius.y,
                                            shadowPaint
                                        )
                                    is androidx.compose.ui.graphics.Outline.Generic ->
                                        canvas.nativeCanvas.drawPath(outline.path.asAndroidPath(), shadowPaint)
                                }
                                canvas.restore()
                            }
                        }
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { dialogShape },
                        effects = {
                            padding = 32f.dp.toPx() * 2
                            effect(material)
                            blur(32f.dp.toPx(), TileMode.Mirror)
                        },
                        highlight = null,
                        shadow = null,
                        innerShadow = null,
                        onDrawSurface = {
                            // 给弹窗一个白色基底，确保在深色背景下弹窗有足够亮度
                            // 不依赖采样内容的亮度，和背景压暗无关
                            drawRect(Color.White.copy(alpha = if (darkTheme) 0.12f else 0.55f))
                        },
                        layerBlock = {
                            scaleX = scaleAni.value
                            scaleY = scaleAni.value
                            alpha = alphaAni.value
                        }
                    )
                    .dialogHighlight(dialogCorner)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.title,
                        style = MiuixTheme.textStyles.headline2,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    if (state.message != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.message,
                            style = MiuixTheme.textStyles.body1,
                            modifier = Modifier
                                .graphicsLayer(alpha = 0.5f)
                                .padding(horizontal = 4.dp)
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        state.items.forEach { item ->
                            val buttonShape = miuixCapsuleShape()
                            val interactionSource = remember { MutableInteractionSource() }
                            val bgColor = when {
                                item.isDestructive && item.isPrimary ->
                                    MiuixTheme.colorScheme.error
                                item.isPrimary ->
                                    Color(0xFF3382FF)
                                else ->
                                    if (darkTheme) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f)
                            }
                            val textColor = when {
                                item.isDestructive && !item.isPrimary -> MiuixTheme.colorScheme.error
                                item.isPrimary -> Color.White
                                else -> MiuixTheme.colorScheme.onSurface
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(buttonShape)
                                    .background(color = bgColor, shape = buttonShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = DimIndication(
                                            color = if (item.isPrimary) Color.White else MiuixTheme.colorScheme.onSurface,
                                            shape = buttonShape
                                        ),
                                        onClick = {
                                            scope.launch {
                                                launch { alphaAni2.animateTo(0f, tween(200, 0)) }
                                                alphaAni.animateTo(0f, tween(200, 0))
                                                dialogState.dismissDialog()
                                                item.onClick()
                                            }
                                        }
                                    )
                                    .then(if (item.isPrimary) Modifier.dialogHighlight(buttonShape) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.text,
                                    style = MiuixTheme.textStyles.body1,
                                    textAlign = TextAlign.Center,
                                    color = textColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
