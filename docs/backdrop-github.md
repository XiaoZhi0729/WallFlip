# Backdrop (Liquid Glass) — GitHub 仓库源码指南

> 仓库：https://github.com/Kyant0/AndroidLiquidGlass
> 分支：`kmp`  |  版本：**v2.0.0**（Compose Multiplatform） |  License：Apache-2.0
> Demo APK：[androidApp-release.apk](https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/androidApp/release/androidApp-release.apk)

---

## 1. 仓库概览

Compose Multiplatform 项目，包含两个模块：

| 模块 | 路径 | 说明 |
|---|---|---|
| `backdrop` | `kmp/backdrop/src/commonMain/` | **核心库**，发布到 Maven Central (`io.github.kyant0:backdrop`) |
| `app` | `kmp/app/src/commonMain/` | **示例 Catalog 应用**，展示所有组件和效果 |

核心原理：将已渲染的背景（backdrop）作为截图，通过 GraphicsLayer 管道对其进行模糊、透镜折射、色彩滤镜等 RenderEffect 处理，绘制到前景组件上。

---

## 2. 核心库源码结构

```
kmp/backdrop/src/commonMain/kotlin/com/kyant/backdrop/
├── Backdrop.kt                  # Backdrop 接口定义
├── BackdropEffectScope.kt       # 效果链执行的 Scope（持有 density/size/layoutDirection/shape）
├── DrawBackdropModifier.kt      # Modifier.drawBackdrop / drawPlainBackdrop 完整实现
├── Platform.kt                  # expect 平台判定（isRenderEffectSupported / isRuntimeShaderSupported）
├── RuntimeShader.kt             # AGSL RuntimeShader 缓存与跨平台适配
├── RuntimeShaderCache.kt        # Shader 编译缓存（避免每帧重编译）
├── backdrops/
│   ├── Backdrop.kt              # rememberBackdrop 实现
│   ├── CanvasBackdrop.kt        # 坐标无关的自定义绘制 backdrop
│   ├── CombinedBackdrop.kt      # 多 backdrop 合并（2/3/N个）
│   ├── EmptyBackdrop.kt         # 空 backdrop
│   ├── LayerBackdrop.kt         # 图层级 backdrop + rememberLayerBackdrop
│   └── LayerBackdropModifier.kt # Modifier.layerBackdrop 实现
├── effects/
│   ├── Blur.kt                  # blur() 效果
│   ├── ColorFilter.kt           # colorFilter / opacity / colorControls / vibrancy
│   ├── Lens.kt                  # lens() 折射效果（AGSL SDF shader）
│   └── RenderEffect.kt          # effect / runtimeShaderEffect
├── highlight/
│   ├── Highlight.kt             # Highlight 数据类
│   ├── HighlightModifier.kt     # 绘制节点
│   └── HighlightStyle.kt        # Default / Ambient / Plain 样式
├── shadow/
│   ├── Shadow.kt                # Shadow 数据类
│   ├── ShadowModifier.kt        # 外阴影绘制节点
│   ├── InnerShadow.kt           # InnerShadow 数据类
│   └── InnerShadowModifier.kt   # 内阴影绘制节点
└── internal/
    ├── LayerRecorder.kt         # GraphicsLayer 录制工具
    ├── InverseLayerScope.kt     # LayerBackdrop 坐标反变换
    ├── RenderEffect.kt          # 内部 RenderEffect 链式封装
    ├── Shaders.kt               # 内置 AGSL Shader 源码（折射/高光等）
    ├── ShapeProvider.kt         # Shape 懒加载提供器
    └── Paint.kt                 # 底层绘制辅助
```

### 2.1 Backdrop 接口

```kotlin
package com.kyant.backdrop

interface Backdrop {
    val isCoordinatesDependent: Boolean

    fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)? = null
    )
}
```

`isCoordinatesDependent` 决定是否需要从 Composable 树获取 `LayoutCoordinates`。LayerBackdrop 为 true（需要知道相对位置），CanvasBackdrop 为 false。

### 2.2 drawBackdrop 完整参数（源码级）

从 `DrawBackdropModifier.kt` 提取的真实签名：

```kotlin
fun Modifier.drawBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    highlight: (() -> Highlight?)? = DefaultHighlight,
    shadow: (() -> Shadow?)? = DefaultShadow,
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null
): Modifier
```

**绘制顺序（关键）：**

```
onDrawBehind → drawBackdropLayer → onDrawSurface → drawContent → onDrawFront
```

`exportedBackdrop` 会额外录制一帧到 `bottomSheetBackdrop.graphicsLayer`，跳过 `drawContent()`。

**drawPlainBackdrop** 与 drawBackdrop 的区别：不包含 highlight/shadow/innerShadow 三层修饰符，纯绘制。完整签名：

```kotlin
fun Modifier.drawPlainBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null
): Modifier
```

`DefaultOnDrawBackdrop` 的行为就是直接调用传入的 `drawBackdrop` lambda。`onDrawBackdrop` 参数允许你在绘制 backdrop 前后插入额外的缩放/位移/裁剪等变换，而无需修改 backdrop 本身。

---

## 2.5 其他 Catalog 文件

| 文件 | 作用 |
|---|---|
| `BackdropDemoScaffold.kt` | 演示脚手架：创建 `Box` + 初始化 `rememberLayerBackdrop` + `MainNavHost`，所有 demo 页的公共壳 |
| `Block.kt` | 通用 UI 块组件，用于 demo 页中展示代码示例 + 效果预览 |
| `Ripple.kt` | 独立的水波纹效果实现（与 backdrop 核心功能无关，仅 catalog 演示用） |
| `FlightIcon.kt` | 航班图标矢量绘制（设计素材） |

### 2.3 BackdropEffectScope

```kotlin
sealed interface BackdropEffectScope : Density, RuntimeShaderCache {
    val size: Size
    val layoutDirection: LayoutDirection
    val shape: Shape
    var padding: Float         // blur/lens 效果的内边距扩展
    var renderEffect: RenderEffect?  // 效果链累积
}
```

每次 `effects {}` 块执行时先 `reset()`（padding=0, renderEffect=null），再依次调用效果函数。效果函数通过 `renderEffect = BlurEffect(renderEffect, ...)` 链式叠加。

---

## 3. Effects 模块源码解析

### 3.1 Blur — `effects/Blur.kt`

```kotlin
fun BackdropEffectScope.blur(
    @FloatRange(from = 0.0) radius: Float,
    edgeTreatment: TileMode = TileMode.Clamp
) {
    if (!isRenderEffectSupported() || radius <= 0f) return
    if (edgeTreatment != TileMode.Clamp || renderEffect != null) {
        if (radius > padding) padding = radius
    }
    renderEffect = BlurEffect(renderEffect, radius, radius, edgeTreatment)
}
```

**核心行为：** 使用 `androidx.compose.ui.graphics.BlurEffect` 链式叠加。当 `edgeTreatment` 非 Clamp 或已有前置效果时，扩展 `padding` 以防边缘裁切。

### 3.2 ColorFilter — `effects/ColorFilter.kt`

```kotlin
fun BackdropEffectScope.vibrancy() {
    colorFilter(VibrantColorFilter)  // saturation=1.5f
}
```

`VibrantColorFilter` 是模块级单例 `ColorMatrixColorFilter`，避免每次重组都创建新矩阵对象。`colorControls()` 使用标准色彩矩阵公式：

```
饱和度：invSat = 1-s, r=0.213*invSat, g=0.715*invSat, b=0.072*invSat
对比度：c*饱和度矩阵, t=(0.5-c*0.5+brightness)*255
```

### 3.3 Lens — `effects/Lens.kt`

这是最复杂的效果，使用 AGSL SDF 实现圆角矩形折射。

```kotlin
fun BackdropEffectScope.lens(
    @FloatRange(from = 0.0) refractionHeight: Float,
    @FloatRange(from = 0.0) refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false
)
```

**关键细节：**

1. 必须 `isRuntimeShaderSupported()`（Android 13+）
2. `refractionHeight <= 0 || refractionAmount <= 0` 时直接 return
3. `padding` 需要减去 `refractionHeight`（因为 lens 会将边缘像素内推）
4. 从 `shape` 提取四个角的 `cornerRadii`，传入 SDF shader
5. 支持三种 Shape 类型：`RoundedRectangularShape`（Shapes 库）、`AbsoluteRoundedCornerShape`、`CornerBasedShape`
6. 不支持时抛 `UnsupportedOperationException`
7. `chromaticAberration=true` 切换到 `RoundedRectRefractionWithDispersionShaderString` shader

---

## 4. Backdrop 类型对比

| 类型 | 函数 | isCoordinatesDependent | 核心用途 |
|---|---|---|---|
| **LayerBackdrop** | `rememberLayerBackdrop` | ✅ true | 截取 Composable 的 GraphicsLayer 作为背景源，需 `Modifier.layerBackdrop()` |
| **CanvasBackdrop** | `rememberCanvasBackdrop` | ❌ false | 自定义绘制（不依赖 Composable 树坐标） |
| **CombinedBackdrop** | `rememberCombinedBackdrop(...)` | 任一依赖 | 合并 2/3/N 个 backdrop，依次绘制 |
| **EmptyBackdrop** | `emptyBackdrop()` | ❌ false | 空白占位 |
| **Backdrop** | `rememberBackdrop { ... }` | 取决于内容 | 通用自定义 |

### LayerBackdrop 坐标反变换

LayerBackdrop 通过 `InverseLayerScope` 计算 `layoutBlock` 的逆变换，以补偿 `graphicsLayer` 中的缩放/位移，使得 backdrop 始终从正确的位置采样。

**LayerBackdropModifier 实现（`backdrops/LayerBackdropModifier.kt`）：**

```kotlin
fun Modifier.layerBackdrop(backdrop: LayerBackdrop): Modifier
```

- 是一个 `DrawModifierNode`，在 `ContentDrawScope.draw()` 中：先 `drawContent()`，再 `recordLayer(backdrop.graphicsLayer) { backdrop.onDraw(this) }`
- 通过 `GlobalPositionAwareModifierNode` 在 `onGloballyPositioned` 中将 `LayoutCoordinates` 写回 `backdrop.layerCoordinates`
- `onDetach()` 时清空 `layerCoordinates` 防止内存泄漏

### CanvasBackdrop 实现（`backdrops/CanvasBackdrop.kt`）

```kotlin
@Composable
fun rememberCanvasBackdrop(onDraw: DrawScope.() -> Unit): Backdrop
```

极简实现：`isCoordinatesDependent = false`，`drawBackdrop` 直接调用 `onDraw()`。不依赖 Composable 树坐标，适用于静态自定义绘制场景。

### RuntimeShader 与缓存机制

**跨平台抽象（`RuntimeShader.kt`）：**

```kotlin
expect fun RuntimeShader(@Language("AGSL") shaderString: String): RuntimeShader

interface RuntimeShader {
    fun setFloatUniform(name: String, value: Float)
    fun setIntUniform(name: String, value: Int)
    fun setColorUniform(name: String, color: Color)
    // 重载版支持 1-4 个值或数组
    fun asComposeShader(): Shader
}
```

`expect` 声明意味着 Android 和 JVM 平台有各自的 `RuntimeShader` 构造函数实现（Android 用 `android.graphics.RuntimeShader`，JVM 用模拟实现）。

**缓存层（`RuntimeShaderCache.kt`）：**

```kotlin
internal class RuntimeShaderCacheImpl : RuntimeShaderCache {
    private val runtimeShaders = mutableMapOf<String, RuntimeShader>()

    override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
        return runtimeShaders.getOrPut(key) { RuntimeShader(string) }
    }
}
```

`BackdropEffectScope` 继承 `RuntimeShaderCache`，effect 块中调用 `obtainRuntimeShader(key, agslCode)` 获取缓存 shader，避免每帧重编译。effect 块重置时调用 `clear()`。

### HighlightStyle 三种实现（`highlight/HighlightStyle.kt`）

| 样式 | 数据类 | Shader | BlendMode | 说明 |
|---|---|---|---|---|
| **Default** | `Default(color,blendMode,angle,falloff)` | AGSL 方向光 | `Plus` | 从 angle 方向打光，falloff 控制柔度 |
| **Ambient** | `Ambient(intensity)` | AGSL 环境光 | `DefaultBlendMode` | 柔和的全方向环境光 |
| **Plain** | `Plain(color,blendMode)` | ❌ null | `Plus` | 纯色叠加，无 shader |

Default 和 Ambient 的 shader 都从 `shape` 提取 `cornerRadii` 传入 AGSL 实现边角跟随。Plain 回退到 `drawRect(color, blendMode)`。

### CombinedBackdrop 内部实现

三个内部类 `Combined2Backdrops / Combined3Backdrops / CombinedBackdrops`，对 `isCoordinatesDependent` 使用 `||` / `any` 判定，`drawBackdrop` 依次调用每个子 backdrop 的同名方法。

---

## 5. Catalog 示范应用结构

```
kmp/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/
├── BackdropDemoScaffold.kt  # 演示脚手架（Box+backdrop初始化）
├── CatalogDestination.kt    # 导航目标枚举
├── MainContent.kt           # 主界面（NavHost+内容列表）
├── Block.kt                 # 通用内容块组件
├── FlightIcon.kt            # 航班图标（设计素材）
├── Ripple.kt                # 波纹效果实现
├── components/
│   ├── LiquidButton.kt      # 毛玻璃按钮
│   ├── LiquidToggle.kt      # 毛玻璃开关
│   ├── LiquidBottomTabs.kt  # 毛玻璃底部Tab栏
│   └── LiquidSlider.kt      # 毛玻璃滑块
├── destinations/            # 各效果/组件的演示页面
└── utils/
    ├── DampedDragAnimation.kt      # 阻尼拖动动画引擎
    └── InteractiveHighlight.kt     # 交互高光反馈
```

---

## 6. 组件源码详解

### 6.1 LiquidButton

文件：`catalog/components/LiquidButton.kt`

```kotlin
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit
)
```

**渲染管线：**

1. `drawBackdrop(shape = { Capsule() }, effects = { vibrancy() + blur(2.dp) + lens(12.dp, 24.dp) })`
2. `layerBlock` 中计算缩放 + 位移：`translationX/Y` 用 `tanh(initialDerivative * offset)` 产生自然拖拽位移感
3. `onDrawSurface` 染色：先 `drawRect(tint, BlendMode.Hue)` 改变色相，再贴半透明遮罩
4. `InteractiveHighlight` 提供按压高光（AGSL RuntimeShader 或纯色回退）

**拖动反馈算法：**
```kotlin
scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) * (w/h).coerceAtMost(1f)
scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) * (h/w).coerceAtMost(1f)
```

X/Y 方向的缩放增量与手势角度余弦/正弦正相关，长宽比用于约束变形幅度。

### 6.2 LiquidToggle

文件：`catalog/components/LiquidToggle.kt`

```kotlin
@Composable
fun LiquidToggle(
    selected: () -> Boolean,
    onSelect: (Boolean) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
)
```

**结构：** 轨道（track） + 滑块（thumb），使用 `DampedDragAnimation` 驱动。

**track 绘制：**
- `LayerBackdrop` 截取轨道内容
- `drawBehind` 用 `lerp(trackColor, accentColor, fraction)` 画颜色过渡

**thumb 绘制：**
- `rememberCombinedBackdrop(backdrop, rememberBackdrop(trackBackdrop) { ... })` 同时折射主背景和轨道
- 按压时 `blur` 从 `8.dp` 渐减到 0，`lens` 从 0 渐增到 `5.dp`
- `layerBlock` 中：`scaleX /= (1 - velocity*0.75)`，`scaleY *= (1 - velocity*0.25)`（速度反向缩放制造惯性）
- 三层效果：`Highlight.Ambient` + `Shadow(4.dp)` + `InnerShadow(4.dp*progress)`

**暗色/亮色自适应：** `isSystemInDarkTheme()` 判断，切换 accent / track / 容器颜色。

### 6.3 LiquidBottomTabs

文件：`catalog/components/LiquidBottomTabs.kt`

```kotlin
@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
)
```

**三层结构：**

| 层 | 作用 | z 序 |
|---|---|---|
| 背景容器层 | `drawBackdrop` 绘制毛玻璃背景 | 最底层 |
| 图标图层 | 不可见（`alpha(0f)`），仅用于 `layerBackdrop(tabsBackdrop)` 导出 | 中间层 |
| 指示器层 | `rememberCombinedBackdrop(backdrop, tabsBackdrop)` 折射背景+图标 | 最顶层 |

**拖拽逻辑：**
- `DampedDragAnimation` 的 value 范围 `0..tabsCount-1`
- 拖拽时 `offsetAnimation` 记录面板位移，松手弹回零
- 选中指示器 `translationX` 跟踪当前 tab 位置 + panel 位移

**缩放效果：** `layerBlock` 中 `scaleX/Y = lerp(1, 1+16.dp/maxWidth, pressProgress)`

### 6.4 LiquidSlider

文件：`catalog/components/LiquidSlider.kt`

```kotlin
@Composable
fun LiquidSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
)
```

**轨道：** `BoxWithConstraints` 中 `LayerBackdrop` 截取轨道。分两段：`trackColor` 底 + `accentColor` 进度条（`layout()` 测量动态宽度）。

**thumb 特效：**
- `rememberCombinedBackdrop(backdrop, rememberBackdrop(trackBackdrop) { scale(scaleX,scaleY) { drawBackdrop() } })`
- 按压时 `blur(8.dp * (1-press))` 递减，`lens(10.dp*press, 14.dp*press)` 递增（按下更清晰）
- `layerBlock` 中速度变形公式与 Toggle 一致

---

## 7. 工具类

### 7.1 DampedDragAnimation

```kotlin
class DampedDragAnimation(
    animationScope: CoroutineScope,
    initialValue: Float,
    valueRange: ClosedRange<Float>,
    visibilityThreshold: Float,
    initialScale: Float,
    pressedScale: Float,
    onDragStarted: ...,
    onDragStopped: ...,
    onDrag: DampedDragAnimation.(IntSize, Offset) -> Unit
)
```

**公开属性：** `value`, `progress` (0..1), `targetValue`, `pressProgress`, `scaleX`, `scaleY`, `velocity`

**公开方法：** `press()`, `release()`, `updateValue(value)`, `animateToValue(value)`

**关键实现细节：**
- `MutatorMutex` 保证 `animateToValue` 的互斥执行
- `VelocityTracker` 追踪手指速度，`velocityAnimation` 动画衰减到 0
- `release()` 等待 value 接近 targetValue 后再释放 press 动画（避免跳变）
- `spring(1f, 1000f, visibilityThreshold)` 作为值动画弹簧规格

### 7.2 InteractiveHighlight

```kotlin
class InteractiveHighlight(
    animationScope: CoroutineScope,
    position: (Size, Offset) -> Offset = { _, offset -> offset }
)
```

**公开属性：** `pressProgress`, `offset`, `modifier`, `gestureModifier`

**核心实现：**
- `modifier` 用 `drawWithContent` 在内容下方绘制高光
- AGSL RuntimeShader 高光：白色径向渐变，`smoothstep(radius, radius*0.5, dist)` 产生柔边
- 不支持时回退到 `drawRect(Color.White.copy(0.25f*progress), BlendMode.Plus)`
- `gestureModifier` 处理拖拽手势：按下→位置跟踪→抬起/取消→动画回位

---

## 8. 平台兼容性

```kotlin
// Platform.kt - expect 声明
expect fun isRenderEffectSupported(): Boolean    // 需要 Android 12+ (API 31)
expect fun isRuntimeShaderSupported(): Boolean    // 需要 Android 13+ (API 33)
```

**实际效果回退：**
| API 级别 | RenderEffect（blur/colorFilter） | AGSL Shader（lens/progressive blur） | Highlight Shader |
|---|---|---|---|
| < 31 | ❌ 全部跳过 | ❌ 跳过 | 纯色回退 |
| 31-32 | ✅ 正常 | ❌ 跳过 | 纯色回退 |
| 33+ | ✅ 正常 | ✅ 正常 | RuntimeShader |

---

## 9. 依赖关系

```kotlin
// 核心库依赖（最低）
implementation("io.github.kyant0:backdrop:<version>")
// 平滑圆角形状（教程中全部 shape 由它提供）
implementation("io.github.kyant0:shapes:<version>")
```

---

> 本文档基于 GitHub 仓库 `Kyant0/AndroidLiquidGlass` (`kmp` 分支) 源码撰写，最后更新于 2026-06-14。
