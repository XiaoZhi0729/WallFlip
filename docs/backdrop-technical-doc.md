# Kyant Backdrop 技术文档

> `io.github.kyant0:backdrop:1.0.5`  
> Android 12+（部分效果需要 Android 13+）  
> 官方文档：https://kyant.gitbook.io/backdrop

---

## 一、核心概念

Backdrop 库的原理是：**把背景内容复制一份到前景元素上，再对这份副本施加视觉效果**（模糊、折射、饱和度等），从而实现液态玻璃/毛玻璃效果。

两个核心角色：
- **Backdrop（背景源）**：记录「应该显示什么背景」的对象
- **drawBackdrop / drawPlainBackdrop（绘制修饰符）**：把背景源的内容渲染到当前组件上并施加效果

---

## 二、Backdrop 类型

### 2.1 `rememberLayerBackdrop`（最常用）

把某个 Composable 的内容作为背景源。必须配合 `Modifier.layerBackdrop(backdrop)` 使用，标记哪个组件是「背景层」。

**坐标依赖**：玻璃效果与背景层在屏幕上的实际位置对齐，移动组件时效果会跟着变化。

```kotlin
val backdrop = rememberLayerBackdrop()

// 背景层：标记要被"复制"的内容
MainNavHost(
    modifier = Modifier.layerBackdrop(backdrop)
)

// 玻璃元素：使用背景层渲染效果
Box(
    Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            vibrancy()
            blur(4f.dp.toPx())
        }
    )
)
```

也可以在 `rememberLayerBackdrop` 的 lambda 里**预先绘制一个底色**，防止背景透明导致效果异常：

```kotlin
val backdrop = rememberLayerBackdrop {
    drawRect(Color.White)  // 先画白色底
    drawContent()          // 再画实际内容
}
```

### 2.2 `rememberCanvasBackdrop`

手动在 Canvas 上绘制自定义内容作为背景源，**不依赖坐标**，适合纯色/渐变背景。

```kotlin
val backdrop = rememberCanvasBackdrop {
    drawRect(Color(0xFF1A1A2E)) // 自定义背景色
}
```

### 2.3 `rememberCombinedBackdrop`

合并多个 Backdrop 为一个，适用于 Tab 切换、Slider 等需要在多个区域间平滑过渡的场景。

### 2.4 `emptyBackdrop`

什么都不绘制的空背景源，用于占位或禁用效果。

---

## 三、绘制修饰符

### 3.1 `Modifier.drawBackdrop`（完整版，推荐）

```kotlin
Modifier.drawBackdrop(
    backdrop = backdrop,            // 背景源
    shape = { RoundedCornerShape(24.dp) }, // 形状（lambda，支持动态形状）
    effects = {                     // 效果链（见第四章）
        vibrancy()
        blur(8f.dp.toPx())
        lens(16f.dp.toPx(), 32f.dp.toPx())
    },
    onDrawSurface = {               // 在效果之上额外绘制（如半透明遮罩）
        drawRect(Color.White.copy(alpha = 0.4f))
    },
    exportedBackdrop = null,        // 把渲染结果导出为另一个 Backdrop（见第五章）
    shadow = Shadow(...),           // 外阴影
    innerShadow = InnerShadow(...), // 内阴影
    highlight = Highlight.Ambient  // 高光
)
```

### 3.2 `Modifier.drawPlainBackdrop`（简化版）

没有 `shadow`、`innerShadow`、`highlight` 参数，其他与 `drawBackdrop` 相同。适合性能敏感场景或不需要阴影/高光的元素。

---

## 四、效果链（Effects）

**重要：效果的施加顺序影响最终结果，必须按此顺序：**

```
color filter → blur → lens
```

### 4.1 颜色效果（Color Filter）

```kotlin
// 调整饱和度（等价于 colorControls(saturation = 1.5f)）
vibrancy()

// 精细调整亮度/对比度/饱和度
colorControls(
    brightness = 0f,   // -1.0 ~ 1.0
    contrast = 1f,     // 0.0 ~ 2.0
    saturation = 1f    // 0.0 ~ 2.0
)

// 透明度
opacity(alpha = 0.8f)

// 曝光调整
exposureAdjustment(ev = 0.5f)

// 伽马调整（Android 13+）
gammaAdjustment(power = 1.2f)

// 自定义 ColorFilter
colorFilter(colorFilter = ColorFilter.tint(Color.Blue, BlendMode.Hue))
```

### 4.2 模糊（Blur）

```kotlin
blur(
    radius = 8f.dp.toPx(),           // 模糊半径（像素）
    edgeTreatment = TileMode.Clamp   // 边缘处理，默认 Clamp
)
```

### 4.3 镜头折射（Lens）— Android 13+

产生「液态玻璃」的折射凸起效果：

```kotlin
lens(
    refractionHeight = 16f.dp.toPx(),   // 折射高度，必须 ≤ shape 最小圆角半径
    refractionAmount = 32f.dp.toPx(),   // 折射量，必须 ≤ size.minDimension
    depthEffect = false,                 // 是否启用深度效果
    chromaticAberration = false          // 是否启用色差效果
)
```

⚠️ **使用 lens 的前提：`shape` 必须是 `CornerBasedShape`（如 `RoundedCornerShape`、`CircleShape`）**

### 4.4 自定义 RenderEffect（Android 12+）

```kotlin
effect(
    RenderEffect.createRuntimeShaderEffect(shader, "content")
)
```

---

## 五、玻璃叠加玻璃（Glass on Glass）

**最常见的坑**：底部 Sheet 上有一个玻璃按钮，按钮想以 Sheet 为背景，而不是 Sheet 后面的内容。

### ❌ 错误做法（会崩溃）

```kotlin
val bottomSheetBackdrop = rememberLayerBackdrop()
Column(
    Modifier
        .layerBackdrop(bottomSheetBackdrop)  // ← Sheet 记录自己
        .drawBackdrop(backdrop = parentBackdrop)
) {
    Box(Modifier.drawBackdrop(backdrop = bottomSheetBackdrop)) // ← 按钮用 Sheet 作背景
}
// 结果：循环依赖 → Fatal SIGSEGV crash
```

**崩溃日志特征：**
```
Fatal signal 11 (SIGSEGV), code 2 (SEGV_ACCERR), fault addr 0x6faee28ff0 in tid 8157 (RenderThread), pid 22187
```

**原因**：`layerBackdrop` 修饰符会将内容绘制到 `bottomSheetBackdrop`，而内容中的 `drawBackdrop` 又会尝试绘制 `bottomSheetBackdrop`，形成循环依赖，导致 RenderThread 崩溃。

### ✅ 正确做法：使用 `exportedBackdrop`

```kotlin
val bottomSheetBackdrop = rememberLayerBackdrop()

Column(
    Modifier
        .drawBackdrop(
            backdrop = parentBackdrop,
            exportedBackdrop = bottomSheetBackdrop, // ← 把渲染结果导出，不会循环
            shape = { RoundedCornerShape(44.dp) },
            effects = {
                vibrancy()
                blur(4f.dp.toPx())
                lens(24f.dp.toPx(), 48f.dp.toPx(), true)
            },
            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
        )
) {
    Box(
        Modifier.drawBackdrop(
            backdrop = bottomSheetBackdrop, // ← 按钮正确以 Sheet 为背景
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(4f.dp.toPx())
            },
            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.5f)) }
        )
    )
}
```

**原则：`exportedBackdrop` 会跳过绘制内容本身，只把当前 drawBackdrop 的渲染结果导出，从而打破循环。**

---

## 六、完整示例

### 6.1 玻璃底部导航栏

```kotlin
@Composable
fun GlassBottomBarScreen() {
    Box(Modifier.fillMaxSize()) {
        val backgroundColor = Color.White
        val backdrop = rememberLayerBackdrop {
            drawRect(backgroundColor) // 先画底色，防止透明区域显示异常
            drawContent()
        }

        // 背景内容
        MainNavHost(
            modifier = Modifier.layerBackdrop(backdrop)
        )

        // 玻璃底部导航栏
        Box(
            Modifier
                .safeContentPadding()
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
                .height(64.dp)
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        )
    }
}
```

### 6.2 玻璃返回按钮（早点睡觉 App 场景）

```kotlin
@Composable
fun GlassBackButton(
    backdrop: Backdrop,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(44.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(6f.dp.toPx())
                    lens(12f.dp.toPx(), 20f.dp.toPx())
                },
                onDrawSurface = {
                    drawRect(Color.White.copy(alpha = 0.3f))
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "返回",
            tint = Color.White
        )
    }
}
```

### 6.3 渐变进度模糊（Progressive Blur）

```kotlin
Modifier.drawPlainBackdrop(
    backdrop = backdrop,
    shape = { RectangleShape },
    effects = {
        blur(4f.dp.toPx())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            effect(
                RenderEffect.createRuntimeShaderEffect(
                    obtainRuntimeShader(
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
}"""
                    ).apply {
                        setFloatUniform("size", size.width, size.height)
                        setColorUniform("tint", tintColor.toArgb())
                        setFloatUniform("tintIntensity", 0.8f)
                    },
                    "content"
                )
            )
        }
    }
)
```

---

## 七、常见问题与陷阱

| 问题 | 原因 | 解决方案 |
|------|------|----------|
| 效果不生效，玻璃区域透明 | 没有添加 `Modifier.layerBackdrop(backdrop)` | 在背景层 Composable 上加 `.layerBackdrop(backdrop)` |
| Fatal SIGSEGV crash | 玻璃叠加玻璃时循环依赖 | 使用 `exportedBackdrop` 参数打破循环 |
| lens 效果有不连续断裂 | `refractionHeight` 超过 shape 最小圆角半径 | 确保 `height ≤ shape.minCornerRadius` |
| 效果在某些设备不显示 | 设备低于 Android 12（API 31） | 效果自动降级，无需处理，但视觉会退化 |
| vibrancy/lens 不生效 | 设备低于 Android 13（API 33） | 这两个效果需要 API 33+，低版本跳过 |
| 亮色模式下颜色失真 | 没有画底色，背景透明 | 在 `rememberLayerBackdrop` lambda 里先 `drawRect(backgroundColor)` |

---

## 八、在早点睡觉 App 中的使用规范

根据 `ui-design.md` 的强制规定：

**返回按钮**使用场景对应的 Backdrop 类型：

```kotlin
// 堆叠卡片页面（HomeScreen → 详情）
// backdrop 来自父页面的 layerBackdrop
GlassBackButton(backdrop = parentBackdrop)

// SettingsScreen 内部返回
// backdrop 来自 SettingsScreen 根布局的 layerBackdrop
GlassBackButton(backdrop = settingsBackdrop)

// L3 Overlay 内的「推迟」按钮
// backdrop 来自 Overlay 背景层
GlassSnoozeButton(backdrop = overlayBackdrop)
```

**注意**：WindowManager Overlay（L3/L4）的 backdrop 需要特殊处理，因为 Overlay 不在 Compose 树内，需要通过 `rememberCanvasBackdrop` 手动指定背景色，而不是 `rememberLayerBackdrop`。

---

## 九、API 速查

```kotlin
// Backdrop 类型
rememberLayerBackdrop(onDraw: DrawScope.() -> Unit = { drawContent() })
rememberCanvasBackdrop(onDraw: DrawScope.() -> Unit)
rememberCombinedBackdrop(vararg backdrops: Backdrop)
emptyBackdrop

// 修饰符
Modifier.layerBackdrop(backdrop: LayerBackdrop)
Modifier.drawBackdrop(backdrop, shape, effects, onDrawSurface, exportedBackdrop, shadow, innerShadow, highlight)
Modifier.drawPlainBackdrop(backdrop, shape, effects, onDrawSurface, exportedBackdrop)


// 效果（在 effects lambda 内调用）
vibrancy()
colorControls(brightness, contrast, saturation)
opacity(alpha)
exposureAdjustment(ev)
gammaAdjustment(power)          // API 33+
blur(radius, edgeTreatment)
lens(refractionHeight, refractionAmount, depthEffect, chromaticAberration)  // API 33+
effect(renderEffect)             // API 31+
colorFilter(colorFilter)
```

---

## 十、液态玻璃组件库（来自 TurboPlus）

SleepNow 直接复用 TurboPlus 的三个组件，放在 `ui/components/liquid/` 目录下。

### 文件清单与迁移状态

| 文件 | 是否可直接复用 | 需要处理的事项 |
|------|--------------|---------------|
| `InteractiveHighlight.kt` | ✅ 直接复用 | 只改 package 名 |
| `LiquidButton.kt` | ✅ 直接复用 | 只改 package 名 |
| `DampedDragAnimation.kt` | ⚠️ 需要一起带依赖 | 需要同时复制 `inspectDragGestures` 扩展函数（TurboPlus 中的自定义手势工具），否则编译报错 |

**迁移步骤：**
1. 三个文件放入 `app/src/main/java/com/xz/sleepnow/ui/components/liquid/`
2. 所有文件 package 改为 `com.xz.sleepnow.ui.components.liquid`
3. 从 TurboPlus 找到 `inspectDragGestures` 的实现文件，一并复制过来

---

### 10.1 InteractiveHighlight — 交互高光效果

按下时产生跟随手指的光晕，抬起时消散。**纯旁观手势，不消费任何事件，不影响点击/滑动。**

**原理：** 用 AGSL RuntimeShader（API 33+）绘制径向渐变光晕，低版本降级为纯色蒙层。

```kotlin
val animationScope = rememberCoroutineScope()
val highlight = remember(animationScope) {
    InteractiveHighlight(animationScope = animationScope)
}

Box(
    Modifier
        .then(highlight.modifier)          // 绘制光晕层（放在内容之前）
        .then(highlight.gestureModifier)   // 监听手势位置（不消费事件）
        .clickable { /* 正常触发 */ }
)
```

**自定义光晕位置映射：**

```kotlin
// 默认：光晕跟随手指原始位置
InteractiveHighlight(animationScope = animationScope)

// 自定义：光晕固定在中心
InteractiveHighlight(
    animationScope = animationScope,
    position = { size, _ -> Offset(size.width / 2f, size.height / 2f) }
)
```

**注意：`highlight.modifier` 必须在 `drawWithContent` 链中放在内容绘制之前**，它会先绘制光晕层，再调用 `drawContent()`，顺序反了会被内容遮住。

---

### 10.2 LiquidButton — 液态玻璃按钮

集成了 Backdrop 玻璃材质 + InteractiveHighlight 光晕 + 弹性形变动画的完整按钮组件。

**基础用法：**

```kotlin
// backdrop 来自父容器的 rememberLayerBackdrop()
LiquidButton(
    onClick = { /* 处理点击 */ },
    backdrop = backdrop,
    contentDescription = "确认"
) {
    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
    Text("确认", color = Color.White)
}
```

**带颜色主题：**

```kotlin
// tint：用 BlendMode.Hue 叠加色相，保留玻璃透明感
LiquidButton(
    onClick = onClick,
    backdrop = backdrop,
    tint = Color(0xFF0088FF)   // 蓝色主题
) {
    Text("开始睡觉", color = Color.White)
}

// surfaceColor：完全覆盖底色（不透明按钮）
LiquidButton(
    onClick = onClick,
    backdrop = backdrop,
    surfaceColor = Color(0xFF1A1A2E)
) {
    Text("关闭", color = Color.White)
}
```

**禁用状态（自动降级，不需要 Backdrop）：**

```kotlin
LiquidButton(
    onClick = onClick,
    backdrop = backdrop,
    useBackdropEffects = false,   // 关闭玻璃效果
    useInteractiveHighlight = false,
    surfaceColor = Color.Gray.copy(alpha = 0.3f)
) {
    Text("不可用", color = Color.White.copy(alpha = 0.5f))
}
```

**封装好的主按钮 `PrimaryLiquidButton`：**

```kotlin
PrimaryLiquidButton(
    text = "我已经睡了",
    onClick = { /* 打卡 */ },
    backdrop = backdrop,
    tint = Color(0xFF2196F3),
    enabled = true
)
```

**在 SleepNow 中的典型场景：**

```kotlin
// HomeScreen 底部「立即睡觉」按钮
val backdrop = rememberLayerBackdrop { drawRect(backgroundColor); drawContent() }

Box(Modifier.fillMaxSize()) {
    // 页面内容
    PageContent(Modifier.layerBackdrop(backdrop))

    // 底部按钮
    PrimaryLiquidButton(
        text = "立即睡觉",
        onClick = onSleepNow,
        backdrop = backdrop,
        tint = Color(0xFF0A84FF),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 32.dp)
            .fillMaxWidth(0.8f)
    )
}
```

---

### 10.3 DampedDragAnimation — 阻尼拖拽动画

为可拖拽控件提供弹簧物理动画，支持按压缩放、速度追踪、值域约束。

**在 SleepNow 的使用场景：** 目标睡眠时间滑块、音量调节等需要拖拽交互的控件。

> ⚠️ 需要 `inspectDragGestures` 扩展函数，从 TurboPlus 一并复制。

```kotlin
val animationScope = rememberCoroutineScope()
val drag = remember(animationScope) {
    DampedDragAnimation(
        animationScope = animationScope,
        initialValue = 0.5f,
        valueRange = 0f..1f,
        visibilityThreshold = 0.001f,
        initialScale = 1f,
        pressedScale = 0.96f,
        onDragStarted = { /* 拖拽开始回调 */ },
        onDragStopped = { /* 拖拽结束回调 */ },
        onDrag = { size, dragAmount ->
            // 根据拖拽量更新值
            val delta = dragAmount.x / size.width
            updateValue(value + delta)
        }
    )
}

// 读取动画状态用于 UI
Box(
    Modifier
        .then(drag.modifier)  // 挂载手势
        .graphicsLayer {
            scaleX = drag.scaleX
            scaleY = drag.scaleY
        }
) {
    // 滑块内容
}

// 编程控制（不依赖手势）
drag.animateToValue(0.8f)  // 带弹簧动画跳到目标值
drag.updateValue(0.6f)     // 直接更新（仍有弹簧过渡）
```

**关键属性：**

| 属性 | 说明 |
|------|------|
| `drag.value` | 当前动画值（跟随弹簧，有延迟） |
| `drag.targetValue` | 目标值（立即更新） |
| `drag.progress` | 归一化进度 0~1 |
| `drag.velocity` | 当前速度（归一化，用于惯性UI） |
| `drag.pressProgress` | 按压进度 0~1（用于按压缩放效果） |
| `drag.scaleX/scaleY` | 当前缩放值（含按压+拖拽形变） |

---

### 10.4 组合使用示例（LiquidButton + InteractiveHighlight）

`LiquidButton` 内部已集成 `InteractiveHighlight`，无需手动组合。如需在自定义组件上叠加高光：

```kotlin
@Composable
fun GlassCard(
    backdrop: Backdrop,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val animationScope = rememberCoroutineScope()
    val highlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }

    Box(
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedCornerShape(28.dp) },
                effects = { vibrancy(); blur(8f.dp.toPx()) },
                onDrawSurface = { drawRect(Color.White.copy(alpha = 0.15f)) }
            )
            .then(highlight.modifier)       // 光晕层
            .then(highlight.gestureModifier) // 手势追踪
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}
```
