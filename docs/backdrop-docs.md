# Backdrop — Android Liquid Glass 库文档

> 原文：https://kyant.gitbook.io/backdrop
> 库 GitHub：https://github.com/Kyant0/AndroidLiquidGlass
> 版本：**v2.0.0**（Compose Multiplatform）
> Shapes 库：https://github.com/Kyant0/Shapes
> Demo APK：[androidApp-release.apk](https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/androidApp/release/androidApp-release.apk)

---

## 目录

- [安装](#安装)
- [核心概念](#核心概念)
- [快速入门](#快速入门)
- [教程：Glass Bottom Bar](#1-glass-bottom-bar)
- [教程：Interactive Glass Bottom Bar](#2-interactive-glass-bottom-bar)
- [教程：Glass Bottom Sheet](#3-glass-bottom-sheet)
- [教程：Glass Slider](#4-glass-slider)
- [教程：Smoother Rounded Corners](#5-smoother-rounded-corners)
- [教程：Progressive Blur](#6-progressive-blur)
- [API：Backdrops](#api-backdrops)
- [API：drawBackdrop 修饰符参数](#api-drawbackdrop-修饰符参数)
- [API：Backdrop Effects](#api-backdrop-effects)
- [API：Highlight](#api-highlight)
- [API：Shadow & InnerShadow](#api-shadow--innershadow)
- [GitHub 示例组件](#github-示例组件)
- [FAQ](#faq)

---

## 安装

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.github.kyant0:backdrop:<version>")
}
```

---

## 核心概念

Backdrop 库可以将**背景（backdrop）** 的副本绘制到**前景**上，并应用各种图形效果（模糊、透镜折射、色彩控制等），实现**毛玻璃（liquid glass）** 效果。

**关键接口：**

- `Backdrop` — 背景绘制的抽象接口
- `rememberLayerBackdrop` — 创建基于图层内容的 backdrop，必须配合 `Modifier.layerBackdrop` 使用
- `drawBackdrop` — 携带 backdrop 绘制到前景的修饰符
- `layerBlock` — 仅作用于前景内容（缩放、位移等），不影响 backdrop

**效果叠加顺序：** color filter ⇒ blur ⇒ lens

---

## 快速入门

```kotlin
Box(Modifier.fillMaxSize()) {
    val backdrop = rememberLayerBackdrop {
        drawRect(Color.White)
        drawContent()
    }
    MainNavHost(modifier = Modifier.layerBackdrop(backdrop))
    Box(
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(4f.dp.toPx())
                    lens(16f.dp.toPx(), 32f.dp.toPx())
                },
                onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
            )
            .height(64f.dp).fillMaxWidth().align(Alignment.BottomCenter)
    )
}
```

---

## 1. Glass Bottom Bar

在 `MainNavHost` 上创建毛玻璃底部导航栏。

**学习内容：** 创建绘制 backdrops、应用效果、处理背景绘制、保证可读性。

### Step 1：绘制 backdrop + lens

```kotlin
val backdrop = rememberLayerBackdrop()
MainNavHost(modifier = Modifier.layerBackdrop(backdrop))
Box(
    Modifier
        .safeContentPadding()
        .drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = { lens(16f.dp.toPx(), 32f.dp.toPx()) }
        )
        .height(64f.dp).fillMaxWidth().align(Alignment.BottomCenter)
)
```

> ⚠️ 效果不对——有透明像素，因为 `MainNavHost` 之外的背景也需要绘制。

### Step 2：绘制背景到 backdrop

```kotlin
val backdrop = rememberLayerBackdrop {
    drawRect(Color.White)
    drawContent()
}
```

### Step 3：添加 blur

```kotlin
Modifier.drawBackdrop(
    backdrop = backdrop, shape = { CircleShape },
    effects = {
        vibrancy()
        blur(4f.dp.toPx())
        lens(16f.dp.toPx(), 32f.dp.toPx())
    }
)
```

### Step 4：表面提升可读性

```kotlin
onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
```

### 最终代码

```kotlin
Box(Modifier.fillMaxSize()) {
    val backgroundColor = Color.White
    val backdrop = rememberLayerBackdrop {
        drawRect(backgroundColor); drawContent()
    }
    MainNavHost(modifier = Modifier.layerBackdrop(backdrop))
    Box(
        Modifier.safeContentPadding().drawBackdrop(
            backdrop = backdrop, shape = { CircleShape },
            effects = {
                vibrancy(); blur(4f.dp.toPx()); lens(16f.dp.toPx(), 32f.dp.toPx())
            },
            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
        ).height(64f.dp).fillMaxWidth().align(Alignment.BottomCenter)
    )
}
```

### 练习：染色玻璃图标按钮

```kotlin
// 在 onDrawSurface 中使用 BlendMode.Hue 染色
onDrawSurface = {
    val tint = Color(0xFF0088FF)
    drawRect(tint, blendMode = BlendMode.Hue)
    drawRect(tint.copy(alpha = 0.75f))
}
```

---

## 2. Interactive Glass Bottom Bar

为底部导航栏添加按压缩放动画。**关键在于 `layerBlock` 只作用于内容，不影响 backdrop。**

```kotlin
val animationScope = rememberCoroutineScope()
val progressAnimation = remember { Animatable(0f) }

Box(
    Modifier.drawBackdrop(
        backdrop = backdrop, shape = { CircleShape },
        effects = { vibrancy(); blur(4f.dp.toPx()); lens(16f.dp.toPx(), 32f.dp.toPx()) },
        layerBlock = {
            val progress = progressAnimation.value
            val maxScale = (size.width + 16f.dp.toPx()) / size.width
            scaleX = lerp(1f, maxScale, progress)
            scaleY = lerp(1f, maxScale, progress)
        },
        onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
    ).clickable(interactionSource = null, indication = null) {}
    .pointerInput(animationScope) {
        val animationSpec = spring(0.5f, 300f, 0.001f)
        awaitEachGesture {
            awaitFirstDown()
            animationScope.launch { progressAnimation.animateTo(1f, animationSpec) }
            waitForUpOrCancellation()
            animationScope.launch { progressAnimation.animateTo(0f, animationSpec) }
        }
    }.fillMaxHeight().weight(1f)
)
```

---

## 3. Glass Bottom Sheet

处理"玻璃上叠玻璃"——使用 `exportedBackdrop` 避免循环引用崩溃。

```kotlin
val bottomSheetBackdrop = rememberLayerBackdrop()
Column(
    Modifier.drawBackdrop(
        backdrop = backdrop, shape = { RoundedCornerShape(44f.dp) },
        effects = { vibrancy(); blur(4f.dp.toPx()); lens(24f.dp.toPx(), 48f.dp.toPx(), true) },
        exportedBackdrop = bottomSheetBackdrop,
        onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
    ).fillMaxWidth().align(Alignment.BottomCenter)
) {
    Spacer(Modifier.height(256f.dp))
    Box(
        Modifier.padding(16f.dp).drawBackdrop(
            backdrop = bottomSheetBackdrop, shape = { CircleShape }, shadow = null,
            effects = { vibrancy(); blur(4f.dp.toPx()); lens(16f.dp.toPx(), 32f.dp.toPx()) },
            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
        ).height(56f.dp).fillMaxWidth()
    )
}
```

> ❌ `layerBackdrop` 嵌套 `drawBackdrop` 会 SIGSEGV
> ✅ `exportedBackdrop` 跳过内容绘制，避免循环

---

## 4. Glass Slider

使用 `rememberCombinedBackdrop` 合并多个 backdrops。

```kotlin
val trackBackdrop = rememberLayerBackdrop()
Box(Modifier.layerBackdrop(trackBackdrop).background(Color(0xFF0088FF), CircleShape)
    .height(6f.dp).fillMaxWidth())

// thumb 的 backdrop 三种选择：
trackBackdrop                          // 只折射 track
backdrop                               // 只折射背景
rememberCombinedBackdrop(backdrop, trackBackdrop)  // 两者同时折射
```

---

## 5. Smoother Rounded Corners

[Shapes](https://github.com/Kyant0/Shapes) 库提供 iOS 风格 G2 连续平滑圆角矩形。

```kotlin
import com.kyant.shapes.Capsule
import com.kyant.shapes.ContinuousRoundedCornerShape

Modifier.drawBackdrop(shape = { Capsule() })
```

---

## 6. Progressive Blur

使用 AGSL RuntimeShader，通过 2.0.0 新增的 `runtimeShaderEffect()` 实现。需要 `isRuntimeShaderSupported()`（Android 13+ / 等效平台）。

### Alpha-masked 渐进模糊

```kotlin
Modifier.drawPlainBackdrop(
    backdrop = backdrop, shape = { RectangleShape },
    effects = {
        blur(4f.dp.toPx())
        runtimeShaderEffect(
            key = "AlphaMask",
            shaderString = """
uniform shader content;
uniform float2 size;
layout(color) uniform half4 tint;
uniform float tintIntensity;

half4 main(float2 coord) {
    float blurAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
    float tintAlpha = smoothstep(size.y, size.y * 0.5, coord.y);
    return mix(content.eval(coord) * blurAlpha, tint * tintAlpha, tintIntensity);
}""",
            uniformShaderName = "content"
        ) {
            setFloatUniform("size", size.width, size.height)
            setColorUniform("tint", tintColor.toArgb())
            setFloatUniform("tintIntensity", 0.8f)
        }
    }
)
```

> `runtimeShaderEffect()` 内部自动调用 `obtainRuntimeShader()` 做 shader 编译缓存，`block` lambda 中设置 uniform 参数。
> 1.x 时代的 `effect(RenderEffect.createRuntimeShaderEffect(...))` 在 2.0.0 KMP 中已废弃。

Exact 渐进模糊：待定。

---

## API：Backdrops

### Backdrop 接口

```kotlin
interface Backdrop {
    val isCoordinatesDependent: Boolean
    fun DrawScope.drawBackdrop(density: Density, coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)? = null)
}
```

### rememberBackdrop

自定义绘制 backdrop。

```kotlin
val backdrop = rememberBackdrop { drawRect(Color.White); drawCircle(Color.Red, 50f) }
```

### rememberLayerBackdrop

基于图层内容，必须配合 `Modifier.layerBackdrop` 或 `exportedBackdrop`。坐标相关。

```kotlin
val backdrop = rememberLayerBackdrop { drawRect(Color.White); drawContent() }
Modifier.layerBackdrop(backdrop)
```

### rememberCombinedBackdrop

合并多个 backdrops。

```kotlin
val combined = rememberCombinedBackdrop(backdrop, trackBackdrop)
```

### rememberCanvasBackdrop

空白 backdrop 上自定义绘制。坐标无关。

### emptyBackdrop

绘制空白。

---

## API：drawBackdrop 修饰符参数

```kotlin
Modifier.drawBackdrop(
    backdrop: Backdrop,         // 背景源
    shape: () -> Shape,         // 裁剪形状
    effects: EffectsScope.() -> Unit,  // 效果链（color filter → blur → lens）
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = { Shadow.Default },
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,  // 仅作用前景
    exportedBackdrop: LayerBackdrop? = null,  // 导出供子组件引用
    onDrawBehind: (DrawScope.() -> Unit)? = null,    // 最底层绘制
    onDrawBackdrop: DrawScope.(DrawScope.() -> Unit) -> Unit,  // 自定义 backdrop 绘制逻辑
    onDrawSurface: (DrawScope.() -> Unit)? = null,    // 表面层
    onDrawFront: (DrawScope.() -> Unit)? = null       // 内容之上
)
```

**绘制顺序：**
```
onDrawBehind → drawBackdropLayer → onDrawSurface → drawContent → onDrawFront
```

### drawPlainBackdrop

不含 highlight/shadow/innerShadow 修饰符的精简版：

```kotlin
Modifier.drawPlainBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null
)
```

适用于不需要高光/阴影的纯毛玻璃场景（如 Progressive Blur）。

---

## API：Backdrop Effects

效果顺序：color filter ⇒ blur ⇒ lens。Android 12+ 生效，RuntimeShader 需 Android 13+。

### Color Filter 系列

| 函数 | 说明 |
|---|---|
| `colorFilter(cf: ColorFilter)` | 自定义 ColorFilter |
| `opacity(alpha: Float)` | 不透明度 |
| `colorControls(brightness, contrast, saturation)` | 亮度/对比度/饱和度 |
| `vibrancy()` | 饱和度 × 1.5 |

### Blur

```kotlin
blur(radius: Float, edgeTreatment: TileMode = TileMode.Clamp)
```

### Lens（Android 13+）

需要 `CornerBasedShape`。

```kotlin
lens(
    refractionHeight: Float,                    // [0, shape.minCornerRadius]
    refractionAmount: Float = height,           // [0, size.minDimension]
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false
)
```

### RenderEffect

```kotlin
effect(effect: RenderEffect)
runtimeShaderEffect(key, shaderString, uniformShaderName, block: RuntimeShader.() -> Unit)
```

---

## API：Highlight

```kotlin
data class Highlight(
    val width: Dp = 0.5f.dp,
    val blurRadius: Dp = width / 2f,
    val alpha: Float = 1f,
    val style: HighlightStyle = HighlightStyle.Default
) {
    companion object {
        val Default = Highlight()
        val Ambient = Highlight(style = HighlightStyle.Ambient)
        val Plain = Highlight(style = HighlightStyle.Plain)
    }
}
```

---

## API：Shadow & InnerShadow

```kotlin
data class Shadow(
    val radius: Dp = 24f.dp,
    val offset: DpOffset = DpOffset(0f.dp, radius / 6f),
    val color: Color = Color.Black.copy(alpha = 0.1f),
    val alpha: Float = 1f,
    val blendMode: BlendMode = DrawScope.DefaultBlendMode
) { companion object { val Default = Shadow() } }

data class InnerShadow(
    val radius: Dp = 24f.dp,
    val offset: DpOffset = DpOffset(0f.dp, radius),
    val color: Color = Color.Black.copy(alpha = 0.15f),
    val alpha: Float = 1f,
    val blendMode: BlendMode = DrawScope.DefaultBlendMode
) { companion object { val Default = InnerShadow() } }
```

---

## GitHub 示例组件

以下组件来自仓库 [catalog/components](https://github.com/Kyant0/AndroidLiquidGlass/tree/kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components)。

### LiquidButton

毛玻璃按钮，支持按压缩放 + 拖动位移。

```kotlin
@Composable
fun LiquidButton(
    onClick: () -> Unit, backdrop: Backdrop,
    modifier: Modifier = Modifier, isInteractive: Boolean = true,
    tint: Color = Color.Unspecified, surfaceColor: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit
)
```

- 形状：`Capsule`（Shapes 库）
- `layerBlock` 中通过 `tanh` 处理拖动位移
- `onDrawSurface` 使用 `BlendMode.Hue` 全局染色
- `InteractiveHighlight` 工具类负责按压高光

### LiquidToggle

毛玻璃开关，iOS 风格。

```kotlin
@Composable
fun LiquidToggle(
    selected: () -> Boolean, onSelect: (Boolean) -> Unit,
    backdrop: Backdrop, modifier: Modifier = Modifier
)
```

- `DampedDragAnimation` 驱动阻尼拖动
- `rememberCombinedBackdrop` 合并主背景 + 轨道背景
- 拖拽时实时更新模糊/透镜参数
- 内阴影 + 环境高光 + 外阴影三层叠加
- `layerBlock` 中速度变量产生惯性变形

### LiquidBottomTabs

毛玻璃底部 Tab 栏，支持拖拽切换。

```kotlin
@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int, onTabSelected: (Int) -> Unit,
    backdrop: Backdrop, tabsCount: Int,
    modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit
)
```

- 三层结构：容器层 / 图标层（导出 backdrop）/ 指示器层
- `rememberCombinedBackdrop(backdrop, tabsBackdrop)`
- 综合 Highlight + Shadow + InnerShadow
- 明亮/暗色自适应

### LiquidSlider

毛玻璃滑块。

```kotlin
@Composable
fun LiquidSlider(
    value: () -> Float, onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float, backdrop: Backdrop,
    modifier: Modifier = Modifier
)
```

- `DampedDragAnimation` 驱动
- 按压时模糊减弱、透镜增强——"按下即清晰"
- `rememberBackdrop(trackBackdrop)` + `scale` 变换选择性缩放轨道

### 工具类：DampedDragAnimation

```kotlin
class DampedDragAnimation(
    animationScope: CoroutineScope, initialValue: Float,
    valueRange: ClosedRange<Float>, visibilityThreshold: Float,
    initialScale: Float, pressedScale: Float,
    onDragStarted: DampedDragAnimation.(Offset) -> Unit,
    onDragStopped: DampedDragAnimation.() -> Unit,
    onDrag: DampedDragAnimation.(IntSize, Offset) -> Unit
)
```

属性：`value`, `progress`, `pressProgress`, `scaleX`, `scaleY`, `velocity`
方法：`press()`, `release()`, `updateValue(value)`, `animateToValue(value)`

### 工具类：InteractiveHighlight

```kotlin
class InteractiveHighlight(
    animationScope: CoroutineScope,
    position: (Size, Offset) -> Offset = { _, offset -> offset }
)
```

AGSL RuntimeShader 高光，不支持时回退到纯色。

---

## FAQ

#### Q: 为什么效果不起作用？

A: 没有使用 `Modifier.layerBackdrop(backdrop: LayerBackdrop)`。参见快速入门。

#### Q: 为什么 SIGSEGV 崩溃？

```
Fatal signal 11 (SIGSEGV), code 2 (SEGV_ACCERR), fault addr 0x__ in tid __ (RenderThread)
```

A: 可能是在"玻璃上叠玻璃"时形成了循环引用。使用 `exportedBackdrop` 解决，参见 Glass Bottom Sheet 教程。

---

> 本文档由 https://kyant.gitbook.io/backdrop 整合，最后更新于 2026-06-14。
