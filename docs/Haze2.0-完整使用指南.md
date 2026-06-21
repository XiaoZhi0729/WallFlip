# Haze 2.0 完整使用指南

> 本文档内容全部来源于 [GitHub 仓库](https://github.com/chrisbanes/haze) 与 [官方文档站](https://chrisbanes.github.io/haze/latest/),未做自行编造。

---

## 目录

1. [安装与依赖](#1-安装与依赖)
2. [核心概念:hazeSource 与 hazeEffect](#2-核心概念hazesource-与-hazeeffect)
3. [后台模糊 Background Blurring](#3-后台模糊-background-blurring)
4. [前景模糊 Foreground Blurring](#4-前景模糊-foreground-blurring)
5. [模糊样式 Styling](#5-模糊样式-styling)
6. [渐进模糊 Progressive Blur](#6-渐进模糊-progressive-blur)
7. [遮罩 Masking](#7-遮罩-masking)
8. [输入缩放 Input Scale](#8-输入缩放-input-scale)
9. [重叠模糊布局](#9-重叠模糊布局)
10. [启用/禁用模糊](#10-启用禁用模糊)
11. [对话框中模糊背景](#11-对话框中模糊背景)
12. [预制样式系统 Materials](#12-预制样式系统-materials)
13. [自定义样式](#13-自定义样式)
14. [自定义 VisualEffect](#14-自定义-visualeffect)
15. [从 v1 迁移到 v2](#15-从-v1-迁移到-v2)

---

## 1. 安装与依赖

### 1.1 添加仓库

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
```

### 1.2 添加依赖

```kotlin
// build.gradle.kts
dependencies {
    // 核心模块（haze-blur 会传递依赖，一般无需单独声明）
    implementation("dev.chrisbanes.haze:haze:2.0.0-alpha03")

    // 模糊效果模块（必须）
    implementation("dev.chrisbanes.haze:haze-blur:2.0.0-alpha03")

    // 预制样式模块（可选，提供 Material / Cupertino / Fluent 预制样式）
    implementation("dev.chrisbanes.haze:haze-materials:2.0.0-alpha03")
}
```

### 1.3 v2 与 v1 的依赖区别

v1 只需依赖 `haze` 一个模块即可使用模糊。v2 将模糊抽取为独立模块 `haze-blur`,**必须额外添加 `haze-blur` 依赖**才能使用模糊功能。

---

## 2. 核心概念:hazeSource 与 hazeEffect

Haze 的工作模型是**生产者-消费者**:

| 角色 | Modifier | 作用 |
|------|----------|------|
| 生产者 | `Modifier.hazeSource(state)` | 标记内容为"被模糊的源"。这个 Composable 的内容将被捕获渲染 |
| 消费者 | `Modifier.hazeEffect(state)` | 在此 Composable 上绘制模糊效果,消费 hazeSource 捕获的内容 |

两者通过 `HazeState` 连接:

```kotlin
val hazeState = rememberHazeState()
```

一个 `HazeState` 可以连接**多个** `hazeSource` 和**多个** `hazeEffect`。

---

## 3. 后台模糊 Background Blurring

最常用的场景:顶部导航栏 / 底部导航栏覆盖滚动内容时产生模糊效果。

### 3.1 基本示例

```kotlin
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.blurEffect

val hazeState = rememberHazeState()

Box {
    // 源:被模糊的内容
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(state = hazeState)
    ) {
        items(100) { index ->
            Text("Item $index")
        }
    }

    // 效果:施加模糊的 TopAppBar
    TopAppBar(
        modifier = Modifier
            .hazeEffect(state = hazeState) {
                blurEffect {
                    blurRadius = 20.dp
                    colorEffects = listOf(
                        HazeColorEffect.tint(Color.Black.copy(alpha = 0.5f))
                    )
                }
            }
            .fillMaxWidth(),
        title = { Text("Title") }
    )
}
```

### 3.2 使用预制样式(等效效果)

```kotlin
import dev.chrisbanes.haze.blur.materials.HazeMaterials

TopAppBar(
    modifier = Modifier
        .hazeEffect(state = hazeState) {
            blurEffect {
                style = HazeMaterials.thin()
            }
        }
        .fillMaxWidth(),
    title = { Text("Title") }
)
```

---

## 4. 前景模糊 Foreground Blurring

模糊**自身内容**,无需 `HazeState` 和 `hazeSource`。

```kotlin
@Composable
fun ForegroundBlurExample(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        // 要模糊的内容放在下方
        ContentLayer()

        // 上方的模糊层(不传 state 参数)
        ForegroundLayer(
            modifier = Modifier
                .hazeEffect {
                    blurEffect {
                        style = HazeMaterials.thin()
                    }
                }
                .fillMaxSize()
        )
    }
}
```

> 前景模糊不需要 `HazeState`,`hazeEffect` 不传 `state` 参数即可。

---

## 5. 模糊样式 Styling

### 5.1 样式属性一览

所有以下属性均位于 `blurEffect {}` 代码块内:

| 属性 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `blurRadius` | Dp | `20.dp` | 模糊半径,越大越模糊 |
| `colorEffects` | `List<HazeColorEffect>` | `listOf(HazeColorEffect.tint(backgroundColor, 0.7f))` | 颜色效果列表,按顺序叠加 |
| `noiseFactor` | Float | `0.15f` | 噪点强度,0f 表示无噪点 |
| `alpha` | Float | - | 效果整体透明度 |
| `blurEnabled` | Boolean | `true` | 是否启用模糊 |
| `backgroundColor` | Color | - | 背景色(用于默认 tint) |
| `blurredEdgeTreatment` | BlurredEdgeTreatment | — | 模糊边缘处理（Compose 标准库 `androidx.compose.ui.draw.BlurredEdgeTreatment`） |
| `fallbackTint` | Color | - | 平台不支持模糊时的降级 tint |
| `style` | `HazeBlurStyle` | - | 预设样式对象 |

### 5.2 动态样式

所有属性支持运行时动态修改,典型如根据滚动位置切换 alpha:

```kotlin
TopAppBar(
    modifier = Modifier
        .hazeEffect(state = hazeState) {
            blurEffect {
                alpha = if (listState.firstVisibleItemIndex == 0) {
                    listState.layoutInfo.visibleItemsInfo.first().let {
                        (it.offset / it.size.height.toFloat()).absoluteValue
                    }
                } else {
                    1f
                }
            }
        }
)
```

### 5.3 颜色特效 HazeColorEffect

```kotlin
blurEffect {
    colorEffects = listOf(
        HazeColorEffect.tint(Color.Black.copy(alpha = 0.2f)),
        HazeColorEffect.tint(Color.Blue.copy(alpha = 0.1f))
    )
}
```

多个 `HazeColorEffect` 按列表顺序依次叠加。

---

## 6. 渐进模糊 Progressive Blur

模糊半径沿某个方向渐变,常见于 iOS 风格。

### 6.1 线性渐变

```kotlin
blurEffect {
    // 垂直方向:顶部清晰到底部模糊
    progressive = HazeProgressive.verticalGradient(
        startIntensity = 1f,
        endIntensity = 0f
    )

    // 水平方向
    progressive = HazeProgressive.horizontalGradient(
        startIntensity = 1f,
        endIntensity = 0f
    )
}
```

### 6.2 径向渐变

```kotlin
blurEffect {
    progressive = HazeProgressive.RadialGradient()
}
```

### 6.3 自定义 Brush

```kotlin
blurEffect {
    progressive = HazeProgressive.Brush(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Black, Color.Transparent)
        )
    )
}
```

### 6.4 性能注意

渐进模糊有性能成本(来自官方 Benchmark 数据,仅限 Android 平台):

| 平台 | 额外开销 |
|------|----------|
| Android 13+(SDK 34+) | ~25% |
| Android 12 | ~2x |

> 注意:Desktop / iOS 平台使用 Skia Shader 实现,但官方未提供这两个平台的独立 Benchmark 数据。

如果需要更好的性能且不追求精细的渐变模糊感,考虑用 Mask 替代。

---

## 7. 遮罩 Masking

使用任何 Compose `Brush` 作为不透明度遮罩。性能开销极小。

```kotlin
blurEffect {
    mask = Brush.verticalGradient(
        colors = listOf(Color.Black, Color.Transparent)
    )
}
```

Mask vs Progressive 的区别(官方说明):

> Mask 只通过不透明度淡出效果,可能不如 Progressive blur 精细。但 Mask 性能开销可忽略不计。

---

## 8. 输入缩放 Input Scale

通过降低渲染分辨率来优化性能。设置在 `hazeEffect` 代码块中(不在 `blurEffect` 内):

```kotlin
import dev.chrisbanes.haze.HazeInputScale

Modifier.hazeEffect(state = hazeState) {
    // 此项在 blurEffect {} 之外
    inputScale = HazeInputScale.Auto

    blurEffect {
        // ...
    }
}
```

| 选项 | 说明 |
|------|------|
| `HazeInputScale.None` | 不缩放(默认) |
| `HazeInputScale.Auto` | 自动缩放,使用平台默认值 |
| `HazeInputScale.Fixed(0.5f)` | 自定义缩放因子(0.0 ~ 1.0) |

缩放因子的效果(官方 Benchmark 数据在 Android Pixel 6 上):

| 因子 | 像素减少 | 视觉效果 |
|------|----------|----------|
| `0.66` | ~55% | 多数用户无法察觉 |
| `0.5` | ~75% | 可察觉但通常可接受 |
| `0.33` | ~89% | 视觉差异明显 |

使用 `0.5` 时,Haze 自身开销降低 **5-20%**,总帧耗时降低约 **3-5%**(官方 Android 基准测试)。

建议在自己的具体场景中实测效果。

---

## 9. 重叠模糊布局

一个 Composable 可以同时使用 `hazeSource` 和 `hazeEffect`,实现重叠卡片互相模糊的效果。

### 9.1 基本示例

```kotlin
Box {
    val hazeState = rememberHazeState()

    // 底层背景
    Background(
        modifier = Modifier.hazeSource(hazeState, zIndex = 0f)
    )

    // 后排卡片
    CreditCard(
        modifier = Modifier
            .hazeSource(hazeState, zIndex = 1f)
            .hazeEffect(hazeState)
    )

    // 中层卡片
    CreditCard(
        modifier = Modifier
            .hazeSource(hazeState, zIndex = 2f)
            .hazeEffect(hazeState)
    )

    // 前排卡片
    CreditCard(
        modifier = Modifier
            .hazeSource(hazeState, zIndex = 3f)
            .hazeEffect(hazeState)
    )
}
```

`zIndex` 参数告诉 Haze 图层顺序。默认情况下,`hazeEffect` 会绘制所有 `zIndex` **小于**其同级 `hazeSource` 的图层。

### 9.2 过滤区域

通过 `canDrawArea` 精确控制每个 effect 包含哪些源图层:

```kotlin
CreditCard(
    modifier = Modifier
        .hazeSource(hazeState, zIndex = 2f, key = "middleCard")
        .hazeEffect(hazeState) {
            canDrawArea = { area ->
                area.key != "middleCard"  // 排除自身
            }
        }
)
```

---

## 10. 启用/禁用模糊

```kotlin
blurEffect {
    blurEnabled = true  // 或 false 禁用
}
```

v2 中 `rememberHazeState(blurEnabled = ...)` 参数已移除,启用控制移入 `blurEffect {}`。

---

## 11. 对话框中模糊背景

对话框中使用 Haze 时有一个关键注意点:

> 对话框中的 tint 会以 scrim(遮罩层)形式显示在背景之上。因此应使用**半透明对话背景色**代替 tint。

```kotlin
val hazeState = rememberHazeState()
var showDialog by remember { mutableStateOf(false) }

Box {
    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction = 0.5f),
                shape = MaterialTheme.shapes.extraLarge,
                // 用半透明 surface 色代替 tint
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
            ) {
                Box(
                    Modifier.hazeEffect(state = hazeState) {
                        blurEffect {
                            style = HazeMaterials.regular()
                        }
                    }
                ) {
                    // 对话框内容
                }
            }
        }
    }

    // 对话框下层的背景内容
    LazyVerticalGrid(
        modifier = Modifier.hazeSource(state = hazeState),
        columns = Fixed(2)
    ) {
        // 网格内容
    }
}
```

> 完整示例见官方 `DialogSample.kt`:`https://github.com/chrisbanes/haze/blob/main/sample/shared/src/commonMain/kotlin/dev/chrisbanes/haze/sample/DialogSample.kt`

---

## 12. 预制样式系统 Materials

### 12.1 HazeMaterials - Material Design 风格

灵感来自 SwiftUI Material API,并非精确复刻 iOS 效果,而是提供与 Material Design 兼容的舒适模糊样式。

```kotlin
import dev.chrisbanes.haze.blur.materials.HazeMaterials

blurEffect {
    style = HazeMaterials.thin()
    // 可选级别:thin(), regular(), thick()
}
```

### 12.2 CupertinoMaterials - Apple 平台风格

数值取自 Apple 发布的 [iOS 18 Figma](https://www.figma.com/community/file/1385659531316001292) 文件。适用于跨 Compose Multiplatform 与 SwiftUI 混用时保持一致性。

```kotlin
import dev.chrisbanes.haze.blur.materials.CupertinoMaterials

blurEffect {
    style = CupertinoMaterials.thin()
}
```

### 12.3 FluentMaterials - Windows 平台风格

数值取自 Microsoft 发布的 WinUI 3 Figma 文件。适用于跨 Compose Multiplatform 与 WinUI 混用时保持一致性。

```kotlin
import dev.chrisbanes.haze.blur.materials.FluentMaterials

blurEffect {
    style = FluentMaterials.thin()
}
```

---

## 13. 自定义样式

### 13.1 使用 HazeBlurStyle 数据类

```kotlin
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect

val customStyle = HazeBlurStyle(
    blurRadius = 15.dp,
    colorEffects = listOf(
        HazeColorEffect.tint(Color.Black.copy(alpha = 0.2f))
    ),
    noiseFactor = 0.1f
)

blurEffect {
    style = customStyle
}
```

### 13.2 直接在 blurEffect 中设置

```kotlin
blurEffect {
    blurRadius = 15.dp
    colorEffects = listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.2f)))
    noiseFactor = 0.1f
}
```

### 13.3 通过 CompositionLocal 设置全局默认

```kotlin
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle

CompositionLocalProvider(
    LocalHazeBlurStyle provides HazeBlurStyle(
        blurRadius = 25.dp,
        colorEffects = listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.3f)))
    )
) {
    // 这里的 hazeEffect 如未显式设置样式,将使用 CompositionLocal 的值
    MyContent()
}
```

---

## 14. 自定义 VisualEffect

v2 允许实现 `VisualEffect` 接口来创造自定义特效。

```kotlin
class CustomVisualEffect : VisualEffect {
    override fun attach(context: VisualEffectContext) {
        // 初始化资源
    }

    override fun update(context: VisualEffectContext) {
        // 从 CompositionLocal 或 snapshot state 更新状态
    }

    override fun detach(context: VisualEffectContext) {
        // 清理资源
    }

    override fun DrawScope.draw(context: VisualEffectContext) {
        // 在 DrawScope 接收器中渲染效果
    }
}

// 提供 builder DSL
fun HazeEffectScope.customEffect(block: CustomVisualEffect.() -> Unit = {}) {
    visualEffect = CustomVisualEffect().apply(block)
}

// 使用
Modifier.hazeEffect(state = hazeState) {
    customEffect {
        // 自定义配置
    }
}
```

> 完整参考实现见官方 `haze-blur` 模块源码:`https://github.com/chrisbanes/haze/tree/main/haze-blur`

---

## 15. 从 v1 迁移到 v2

### 15.1 核心变化

| v1 | v2 |
|----|-----|
| 单模块 `haze` 包含所有模糊功能 | 模糊抽取为 `haze-blur` 模块 |
| 属性直接写在 `hazeEffect {}` 内 | 模糊属性须包裹在 `blurEffect {}` 内 |
| `HazeStyle` | `HazeBlurStyle` |
| `HazeTint` | `HazeColorEffect` |
| `LocalHazeStyle` | `LocalHazeBlurStyle` |
| `HazeArea.positionOnScreen` | `HazeArea.position` |
| `rememberHazeState(blurEnabled)` | `rememberHazeState()` + `blurEffect { blurEnabled = ... }` |
| 包 `dev.chrisbanes.haze` | 模糊 API 移至 `dev.chrisbanes.haze.blur` |
| 包 `dev.chrisbanes.haze.materials` | 移至 `dev.chrisbanes.haze.blur.materials` |

### 15.2 迁移步骤

**步骤 1**:更新依赖

```kotlin
dependencies {
    implementation("dev.chrisbanes.haze:haze:2.0.0-alpha03")
    implementation("dev.chrisbanes.haze:haze-blur:2.0.0-alpha03")  // 新增
}
```

**步骤 2**:更新导入

```kotlin
// 旧
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.LocalHazeStyle

// 新
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.HazeProgressive
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.blur.blurEffect  // 新增
import dev.chrisbanes.haze.blur.materials.HazeMaterials
```

**步骤 3**:用 `blurEffect {}` 包裹模糊属性

```kotlin
// v1
Modifier.hazeEffect(state = hazeState) {
    blurRadius = 20.dp
    colorEffects = listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.7f)))
    noiseFactor = 0.15f
}

// v2
Modifier.hazeEffect(state = hazeState) {
    blurEffect {
        blurRadius = 20.dp
        colorEffects = listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.7f)))
        noiseFactor = 0.15f
    }
}
```

> 注意:`inputScale`、`drawContentBehind`、`clipToAreasBounds`、`canDrawArea` 仍然留在 `blurEffect {}` 之**外**。

**步骤 4**:更新 `rememberHazeState()` 调用

```kotlin
// v1
val hazeState = rememberHazeState(blurEnabled = true)

// v2
val hazeState = rememberHazeState()
// 如需控制启禁用,在 blurEffect 中设置
```

**步骤 5**:更新 Material 样式用法

```kotlin
// v1
Modifier.hazeEffect(state = hazeState, style = HazeMaterials.ultraThin())

// v2
Modifier.hazeEffect(state = hazeState) {
    blurEffect {
        style = HazeMaterials.ultraThin()
    }
}
```

### 15.3 LiquidGlassStyle 参数分组变更

```kotlin
// v1
LiquidGlassStyle(
    tint = Color.White.copy(alpha = 0.12f),
    refractionStrength = 0.7f,
    specularIntensity = 0.4f,
    depth = 0.4f,
    edgeSoftness = 12.dp,
)

// v2
LiquidGlassStyle(
    tint = Color.White.copy(alpha = 0.12f),
    optics = LiquidGlassOptics(
        refractionStrength = 0.7f,
        depth = 0.4f,
    ),
    lighting = LiquidGlassLighting(
        specularIntensity = 0.4f,
    ),
    rendering = LiquidGlassRendering(
        edgeSoftness = 12.dp,
    ),
)
```

### 15.4 位置策略(新功能)

v2 新增 `HazePositionStrategy` 用于修复分屏场景下模糊错位问题。大多数情况无需手动配置,默认的 `Auto` 可处理所有情况。

```kotlin
// 如需强制使用屏幕坐标(如自定义跨窗口场景)
val state = rememberHazeState(
    positionStrategy = HazePositionStrategy.Screen
)
```

### 15.5 完整的 API 迁移速查表

| V1 位置 | V2 位置 | 备注 |
|---------|---------|------|
| `HazeEffectScope.blurRadius` | `BlurVisualEffect.blurRadius` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.tints` | `BlurVisualEffect.colorEffects` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.noiseFactor` | `BlurVisualEffect.noiseFactor` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.progressive` | `BlurVisualEffect.progressive` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.mask` | `BlurVisualEffect.mask` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.style` | `BlurVisualEffect.style` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.backgroundColor` | `BlurVisualEffect.backgroundColor` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.blurredEdgeTreatment` | `BlurVisualEffect.blurredEdgeTreatment` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.fallbackTint` | `BlurVisualEffect.fallbackTint` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.alpha` | `BlurVisualEffect.alpha` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.blurEnabled` | `BlurVisualEffect.blurEnabled` | 需在 `blurEffect {}` 内 |
| `HazeEffectScope.inputScale` | `HazeEffectScope.inputScale` | **不变**,仍在外面 |
| `HazeEffectScope.drawContentBehind` | `HazeEffectScope.drawContentBehind` | **不变**,仍在外面 |
| `HazeEffectScope.clipToAreasBounds` | `HazeEffectScope.clipToAreasBounds` | **不变**,仍在外面 |
| `HazeEffectScope.canDrawArea` | `HazeEffectScope.canDrawArea` | **不变**,仍在外面 |
| `rememberHazeState(blurEnabled)` | _已移除_ | 改用 `blurEffect { blurEnabled = ... }` |
| `HazeArea.positionOnScreen` | `HazeArea.position` | 重命名 |
| `VisualEffectContext.positionOnScreen` | `VisualEffectContext.position` | 重命名 |
| `VisualEffectContext.rootBoundsOnScreen` | `VisualEffectContext.rootBounds` | 重命名 |
| _(无)_ | `HazeState.positionStrategy` | 新功能 |
| `dev.chrisbanes.haze.HazeStyle` | `dev.chrisbanes.haze.blur.HazeBlurStyle` | 重命名 + 包变更 |
| `dev.chrisbanes.haze.HazeTint` | `dev.chrisbanes.haze.blur.HazeColorEffect` | 重命名 + 包变更 |
| `dev.chrisbanes.haze.HazeProgressive` | `dev.chrisbanes.haze.blur.HazeProgressive` | 仅包变更 |
| `dev.chrisbanes.haze.LocalHazeStyle` | `dev.chrisbanes.haze.blur.LocalHazeBlurStyle` | 重命名 + 包变更 |

---

## 参考资源

| 资源 | 地址 |
|------|------|
| GitHub 仓库 | `https://github.com/chrisbanes/haze` |
| 官方文档 | `https://chrisbanes.github.io/haze/latest/` |
| 架构文档 | `https://chrisbanes.github.io/haze/latest/architecture/` |
| 模糊用法 | `https://chrisbanes.github.io/haze/latest/blur/usage/` |
| 预制样式 | `https://chrisbanes.github.io/haze/latest/blur/materials/` |
| 性能数据 | `https://chrisbanes.github.io/haze/latest/performance/` |
| 迁移指南 | `https://chrisbanes.github.io/haze/latest/migrating-2.0/` |
| API 文档 | `https://chrisbanes.github.io/haze/latest/api/` |
| 示例代码 | `https://github.com/chrisbanes/haze/tree/main/sample` |
