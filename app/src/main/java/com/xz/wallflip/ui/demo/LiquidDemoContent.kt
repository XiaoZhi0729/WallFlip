package com.xz.wallflip.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.draggable2D
import androidx.compose.foundation.gestures.rememberDraggable2DState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.Animatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.xz.wallflip.ui.components.liquid.LiquidBottomTab
import com.xz.wallflip.ui.components.liquid.LiquidBottomTabs
import com.xz.wallflip.ui.components.liquid.LiquidButton
import com.xz.wallflip.ui.components.liquid.LiquidSlider
import com.xz.wallflip.ui.components.liquid.LiquidToggle
import top.yukonga.miuix.kmp.basic.Text
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin

@Composable
fun LiquidDemoContent(dest: LiquidDemoDestination) {
    when (dest) {
        LiquidDemoDestination.Buttons -> ButtonsDemo()
        LiquidDemoDestination.Toggle -> ToggleDemo()
        LiquidDemoDestination.Slider -> SliderDemo()
        LiquidDemoDestination.BottomTabs -> BottomTabsDemo()
        LiquidDemoDestination.Dialog -> DialogDemo()
        LiquidDemoDestination.ProgressiveBlur -> ProgressiveBlurDemo()
        LiquidDemoDestination.Magnifier -> MagnifierDemo()
        LiquidDemoDestination.GlassPlayground -> GlassPlaygroundDemo()
        LiquidDemoDestination.AdaptiveLuminance -> AdaptiveLuminanceDemo()
        LiquidDemoDestination.ScrollContainer -> ScrollContainerDemo()
        LiquidDemoDestination.LazyScrollContainer -> LazyScrollContainerDemo()
    }
}

@Composable
private fun ButtonsDemo() {
    LiquidDemoScaffold { backdrop ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LiquidButton(onClick = {}, backdrop = backdrop) {
                Text("透明液态按钮", color = Color.White)
            }
            LiquidButton(onClick = {}, backdrop = backdrop, surfaceColor = Color.White.copy(0.3f)) {
                Text("表面液态按钮", color = Color.White)
            }
            LiquidButton(onClick = {}, backdrop = backdrop, tint = Color(0xFF0088FF)) {
                Text("蓝色染色按钮", color = Color.White)
            }
            LiquidButton(onClick = {}, backdrop = backdrop, tint = Color(0xFFFF8D28)) {
                Text("橙色染色按钮", color = Color.White)
            }
        }
    }
}

@Composable
private fun ToggleDemo() {
    LiquidDemoScaffold { backdrop ->
        var a by remember { mutableStateOf(true) }
        var b by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            LiquidToggle(selected = { a }, onSelect = { a = it }, backdrop = backdrop)
            LiquidToggle(selected = { b }, onSelect = { b = it }, backdrop = backdrop)
        }
    }
}

@Composable
private fun SliderDemo() {
    LiquidDemoScaffold { backdrop ->
        var v by remember { mutableFloatStateOf(0.4f) }
        LiquidSlider(
            value = { v },
            onValueChange = { v = it },
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            backdrop = backdrop,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
    }
}

@Composable
private fun BottomTabsDemo() {
    LiquidDemoScaffold { backdrop ->
        var tab by remember { mutableIntStateOf(0) }
        LiquidBottomTabs(
            selectedTabIndex = { tab },
            onTabSelected = { tab = it },
            backdrop = backdrop,
            tabsCount = 4,
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            listOf("首页", "规则", "壁纸", "我的").forEach { label ->
                LiquidBottomTab(onClick = {}) {
                    Text(label, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun DialogDemo() {
    val isLight = !isSystemInDarkTheme()
    val contentColor = if (isLight) Color.Black else Color.White
    val accentColor = if (isLight) Color(0xFF0088FF) else Color(0xFF0091FF)
    val containerColor = if (isLight) Color(0xFFFAFAFA).copy(0.6f) else Color(0xFF121212).copy(0.4f)
    val dimColor = if (isLight) Color(0xFF29293A).copy(0.23f) else Color(0xFF121212).copy(0.56f)

    LiquidDemoScaffold(
        Modifier.drawWithContent {
            drawContent()
            drawRect(dimColor)
        }
    ) { backdrop ->
        Column(
            Modifier
                .padding(40.dp)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedRectangle(48.dp) },
                    effects = {
                        colorControls(brightness = if (isLight) 0.2f else 0f, saturation = 1.5f)
                        blur(if (isLight) 16.dp.toPx() else 8.dp.toPx())
                        lens(24.dp.toPx(), 48.dp.toPx(), depthEffect = true)
                    },
                    highlight = { Highlight.Plain },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .fillMaxWidth()
        ) {
            Text(
                "对话框标题",
                color = contentColor,
                modifier = Modifier.padding(28.dp, 24.dp, 28.dp, 12.dp)
            )
            Text(
                "这是一段玻璃材质对话框的示例正文。注意背景透过玻璃产生的折射、模糊与提亮效果。",
                color = contentColor.copy(0.68f),
                modifier = Modifier.padding(24.dp, 12.dp, 24.dp, 12.dp)
            )
            Row(
                Modifier.padding(24.dp, 12.dp, 24.dp, 24.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .clip(Capsule())
                        .background(containerColor.copy(0.2f))
                        .clickable {}
                        .height(48.dp)
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) { Text("取消", color = contentColor) }
                Box(
                    Modifier
                        .clip(Capsule())
                        .background(accentColor)
                        .clickable {}
                        .height(48.dp)
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) { Text("确定", color = Color.White) }
            }
        }
    }
}

@Composable
private fun ProgressiveBlurDemo() {
    val isLight = !isSystemInDarkTheme()
    val contentColor = if (isLight) Color.Black else Color.White
    val tintColor = if (isLight) Color.White else Color(0xFF808080)

    LiquidDemoScaffold { backdrop ->
        Box(
            Modifier
                .drawPlainBackdrop(
                    backdrop = backdrop,
                    shape = { RectangleShape },
                    effects = {
                        blur(4.dp.toPx())
                        runtimeShaderEffect(
                            "AlphaMask",
                            """
    uniform shader content;
    uniform float2 size;
    layout(color) uniform half4 tint;
    uniform float tintIntensity;
    half4 main(float2 coord) {
        float blurAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
        float tintAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
        return mix(content.eval(coord) * blurAlpha, tint * tintAlpha, tintIntensity);
    }""",
                            "content"
                        ) {
                            setFloatUniform("size", size.width, size.height)
                            setColorUniform("tint", tintColor)
                            setFloatUniform("tintIntensity", 0.8f)
                        }
                    }
                )
                .height(160.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("alpha 遮罩渐进模糊", color = contentColor)
        }
    }
}

@Composable
private fun ScrollContainerDemo() {
    LiquidDemoScaffold { backdrop ->
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(20) {
                Box(
                    Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedRectangle(32.dp) },
                            effects = {
                                vibrancy()
                                lens(16.dp.toPx(), 32.dp.toPx())
                            }
                        )
                        .height(120.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LazyScrollContainerDemo() {
    LiquidDemoScaffold { backdrop ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(100) {
                Box(
                    Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedRectangle(32.dp) },
                            effects = {
                                vibrancy()
                                lens(16.dp.toPx(), 32.dp.toPx())
                            }
                        )
                        .height(120.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MagnifierDemo() {
    val isLight = !isSystemInDarkTheme()
    val contentColor = if (isLight) Color.Black else Color.White
    val accentColor = if (isLight) Color(0xFF0088FF) else Color(0xFF0091FF)
    val backgroundColor = if (isLight) Color(0xFFFFFFFF) else Color(0xFF121212)

    LiquidDemoScaffold { backdrop ->
        val contentBackdrop = rememberLayerBackdrop()
        val cursorBackdrop = rememberLayerBackdrop()
        var offset by remember { mutableStateOf(Offset.Zero) }

        Text(
            "拖动下方的光标，上方玻璃放大镜会放大并折射光标与这段文字。Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.",
            color = contentColor,
            modifier = Modifier
                .layerBackdrop(contentBackdrop)
                .padding(24.dp)
                .clip(RoundedRectangle(32.dp))
                .background(backgroundColor.copy(alpha = 0.9f))
                .padding(24.dp)
        )

        Box(
            Modifier
                .graphicsLayer {
                    translationX = offset.x
                    translationY = offset.y
                }
                .draggable2D(rememberDraggable2DState { delta -> offset += delta })
                .layerBackdrop(cursorBackdrop)
                .background(accentColor, Capsule())
                .size(4.dp, 24.dp)
        )

        Box(
            Modifier
                .graphicsLayer {
                    translationX = offset.x
                    translationY = offset.y - 80.dp.toPx()
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, contentBackdrop, cursorBackdrop),
                    shape = { Capsule() },
                    effects = {
                        lens(8.dp.toPx(), 24.dp.toPx(), depthEffect = true, chromaticAberration = true)
                    },
                    innerShadow = { InnerShadow(radius = 16.dp) },
                    onDrawBackdrop = { drawBackdrop ->
                        withTransform(
                            {
                                scale(1.5f, 1.5f)
                                translate(top = with(this@drawBackdrop) { -80.dp.toPx() })
                            },
                            drawBackdrop
                        )
                    }
                )
                .size(128.dp, 96.dp)
        )
    }
}

@Composable
private fun AdaptiveLuminanceDemo() {
    val isLight = !isSystemInDarkTheme()
    val layer = rememberGraphicsLayer()
    val luminanceAnimation = remember(isLight) { Animatable(if (isLight) 1f else 0f) }
    val contentColorAnimation = remember(isLight) {
        Animatable(if (isLight) Color.Black else Color.White)
    }
    LaunchedEffect(layer) {
        val buffer = IntArray(25)
        while (isActive) {
            val imageBitmap = layer.toImageBitmap()
            val thumbnail = imageBitmap.scaleTo(5, 5)
            thumbnail.readPixels(buffer)
            val averageLuminance = buffer.sumOf { argb ->
                val r = (argb shr 16 and 0xFF) / 255f
                val g = (argb shr 8 and 0xFF) / 255f
                val b = (argb and 0xFF) / 255f
                0.2126 * r + 0.7152 * g + 0.0722 * b
            } / buffer.size
            launch {
                contentColorAnimation.animateTo(
                    if (averageLuminance > 0.5f) Color.Black else Color.White,
                    tween(1000)
                )
            }
            luminanceAnimation.animateTo(averageLuminance.toFloat(), tween(1000))
        }
    }

    val animationScope = rememberCoroutineScope()
    val offsetAnimation = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val zoomAnimation = remember { Animatable(1f) }
    val rotationAnimation = remember { Animatable(0f) }

    LiquidDemoScaffold { backdrop ->
        Box(
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedRectangle(24.dp) },
                    effects = {
                        val l = (luminanceAnimation.value * 2f - 1f).let { sign(it) * it * it }
                        colorControls(
                            brightness = if (l > 0f) lerp(0.1f, 0.5f, l) else lerp(0.1f, -0.2f, -l),
                            contrast = if (l > 0f) lerp(1f, 0f, l) else 1f,
                            saturation = 1.5f
                        )
                        blur(if (l > 0f) lerp(8.dp.toPx(), 16.dp.toPx(), l) else lerp(8.dp.toPx(), 2.dp.toPx(), -l))
                        lens(24.dp.toPx(), size.minDimension / 2f, depthEffect = true)
                    },
                    highlight = { Highlight.Plain },
                    layerBlock = {
                        translationX = offsetAnimation.value.x
                        translationY = offsetAnimation.value.y
                        scaleX = zoomAnimation.value
                        scaleY = zoomAnimation.value
                        rotationZ = rotationAnimation.value
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
                    onDrawBackdrop = { drawBackdrop ->
                        drawBackdrop()
                        layer.record { drawBackdrop() }
                    }
                )
                .pointerInput(animationScope) {
                    fun Offset.rotateBy(angle: Float): Offset {
                        val rad = angle * (PI / 180)
                        return Offset((x * cos(rad) - y * sin(rad)).toFloat(), (x * sin(rad) + y * cos(rad)).toFloat())
                    }
                    detectTransformGestures { _, pan, gestureZoom, gestureRotate ->
                        val targetZoom = zoomAnimation.value * gestureZoom
                        val targetRotation = rotationAnimation.value + gestureRotate
                        val targetOffset = offsetAnimation.value + pan.rotateBy(targetRotation) * targetZoom
                        animationScope.launch {
                            offsetAnimation.snapTo(targetOffset)
                            zoomAnimation.snapTo(targetZoom)
                            rotationAnimation.snapTo(targetRotation)
                        }
                    }
                }
                .size(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "拖动/缩放/旋转\n玻璃随背景明暗自适应",
                color = contentColorAnimation.value
            )
        }
    }
}

@Composable
private fun GlassPlaygroundDemo() {
    val animationScope = rememberCoroutineScope()
    val offsetAnimation = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val zoomAnimation = remember { Animatable(1f) }
    val rotationAnimation = remember { Animatable(0f) }

    var isSheetExpanded by remember { mutableStateOf(true) }
    var cornerRadiusFrac by remember { mutableFloatStateOf(0.5f) }
    var blurRadiusDp by remember { mutableFloatStateOf(0f) }
    var refractionHeightFrac by remember { mutableFloatStateOf(0.2f) }
    var refractionAmountFrac by remember { mutableFloatStateOf(0.2f) }
    var chromaticAberration by remember { mutableFloatStateOf(0f) }

    LiquidDemoScaffold { backdrop ->
        Box(
            Modifier
                .padding(top = 48.dp)
                .statusBarsPadding()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedRectangle(256.dp / 2f * cornerRadiusFrac) },
                    effects = {
                        val minDimension = size.minDimension
                        vibrancy()
                        blur(blurRadiusDp.dp.toPx())
                        lens(
                            refractionHeight = refractionHeightFrac * minDimension * 0.5f,
                            refractionAmount = refractionAmountFrac * minDimension,
                            depthEffect = true,
                            chromaticAberration = chromaticAberration > 0f
                        )
                    },
                    highlight = { Highlight.Plain },
                    layerBlock = {
                        translationX = offsetAnimation.value.x
                        translationY = offsetAnimation.value.y
                        scaleX = zoomAnimation.value
                        scaleY = zoomAnimation.value
                        rotationZ = rotationAnimation.value
                    }
                )
                .pointerInput(animationScope) {
                    fun Offset.rotateBy(angle: Float): Offset {
                        val rad = angle * (PI / 180)
                        return Offset((x * cos(rad) - y * sin(rad)).toFloat(), (x * sin(rad) + y * cos(rad)).toFloat())
                    }
                    detectTransformGestures { _, pan, gestureZoom, gestureRotate ->
                        val targetZoom = zoomAnimation.value * gestureZoom
                        val targetRotation = rotationAnimation.value + gestureRotate
                        val targetOffset = offsetAnimation.value + pan.rotateBy(targetRotation) * targetZoom
                        animationScope.launch {
                            offsetAnimation.snapTo(targetOffset)
                            zoomAnimation.snapTo(targetZoom)
                            rotationAnimation.snapTo(targetRotation)
                        }
                    }
                }
                .size(256.dp)
                .align(Alignment.TopCenter)
        )

        if (isSheetExpanded) {
            val sheetBackdrop = rememberLayerBackdrop()
            Column(
                Modifier
                    .padding(16.dp)
                    .padding(bottom = 72.dp)
                    .navigationBarsPadding()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedRectangle(32.dp) },
                        effects = {
                            vibrancy()
                            blur(4.dp.toPx())
                            lens(16.dp.toPx(), 32.dp.toPx())
                        },
                        highlight = { Highlight.Plain },
                        exportedBackdrop = sheetBackdrop,
                        onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
                    )
                    .padding(24.dp)
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PlaygroundSlider("圆角", cornerRadiusFrac, sheetBackdrop) { cornerRadiusFrac = it }
                PlaygroundSlider("模糊", blurRadiusDp / 32f, sheetBackdrop) { blurRadiusDp = it * 32f }
                PlaygroundSlider("折射高度", refractionHeightFrac, sheetBackdrop) { refractionHeightFrac = it }
                PlaygroundSlider("折射量", refractionAmountFrac, sheetBackdrop) { refractionAmountFrac = it }
                PlaygroundSlider("色差", chromaticAberration, sheetBackdrop) { chromaticAberration = it }
            }
        }

        LiquidButton(
            { isSheetExpanded = !isSheetExpanded },
            backdrop,
            Modifier.padding(20.dp).navigationBarsPadding().align(Alignment.BottomStart),
            tint = Color(0xFFFF8D28)
        ) {
            Text(if (isSheetExpanded) "收起" else "展开", color = Color.White)
        }

        LiquidButton(
            {
                animationScope.launch {
                    launch { offsetAnimation.animateTo(Offset.Zero) }
                    launch { zoomAnimation.animateTo(1f) }
                    launch { rotationAnimation.animateTo(0f) }
                }
                cornerRadiusFrac = 0.5f; blurRadiusDp = 0f
                refractionHeightFrac = 0.2f; refractionAmountFrac = 0.2f; chromaticAberration = 0f
            },
            backdrop,
            Modifier.padding(20.dp).navigationBarsPadding().align(Alignment.BottomEnd),
            tint = Color(0xFFFF8D28)
        ) {
            Text("重置", color = Color.White)
        }
    }
}

@Composable
private fun PlaygroundSlider(
    label: String,
    value: Float,
    backdrop: com.kyant.backdrop.backdrops.LayerBackdrop,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Color.White)
        LiquidSlider(
            value = { value },
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            backdrop = backdrop
        )
    }
}
