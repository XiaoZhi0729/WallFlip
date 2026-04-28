
# Haze 模糊弹窗技术文档

## 概述

Haze 是 Chris Banes 开发的 Jetpack Compose 背景模糊库，通过 `hazeSource`（内容源）+ `hazeEffect`（模糊效果）双 Modifier 模式实现玻璃材质效果。

**核心原理**：模糊的是"身后的内容"，而非自身。弹窗需要能"看穿"到后面的 `hazeSource` 区域。

---

## 依赖配置

```kotlin
// libs.versions.toml
[versions]
haze = "1.6.0"  // 截至当前最新稳定版

[libraries]
haze = { module = "dev.chrisbanes.haze:haze", version.ref = "haze" }
haze-materials = { module = "dev.chrisbanes.haze:haze-materials", version.ref = "haze" }
```

```kotlin
// build.gradle.kts (app)
dependencies {
    implementation(libs.haze)
    implementation(libs.haze.materials)
}
```

---

## 弹窗模糊背景实现

### 关键约束

> ⚠️ Dialog 在独立 Window 中渲染，`hazeSource` 和 `hazeEffect` **必须共享同一个 `HazeState`**，且 `hazeSource` 必须在 Dialog **之外**声明。
>
> ⚠️ 不能在 Dialog 的 `Surface` 上用 Haze tint，否则 tint 会叠在内容上方形成遮罩。应改为直接给 Surface 设置半透明 `color`。

### 完整实现

```kotlin
@Composable
fun BlurDialogScreen() {
    // 1. 在 Dialog 外部声明 HazeState
    val hazeState = rememberHazeState()
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 2. 背景内容区域标记为 hazeSource
        BackgroundContent(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        )

        // 3. 触发按钮
        Button(
            onClick = { showDialog = true },
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text("显示模糊弹窗")
        }

        // 4. Dialog
        if (showDialog) {
            Dialog(onDismissRequest = { showDialog = false }) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction = 0.5f),
                    shape = MaterialTheme.shapes.extraLarge,
                    // ✅ 必须设为半透明，否则看不到模糊效果
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Box(
                        modifier = Modifier.hazeEffect(state = hazeState) {
                            blurEffect {
                                style = HazeMaterials.regular()
                            }
                        }
                    ) {
                        // 弹窗内容
                        Text(
                            text = "弹窗内容",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}
```

---

## HazeMaterials 预设样式

`haze-materials` 库提供三套预设风格：

| 类 | 说明 |
|---|---|
| `HazeMaterials` | Material Design 风格，`thin()` / `regular()` / `thick()` |
| `CupertinoMaterials` | 对标 iOS 18 Figma 规范 |
| `FluentMaterials` | 对标 WinUI 3 |

```kotlin
// 常用预设
HazeMaterials.thin()       // 轻薄
HazeMaterials.regular()    // 标准 ✅ 弹窗推荐
HazeMaterials.thick()      // 厚重
HazeMaterials.ultraThin()  // 极薄
```

---

## 自定义样式

```kotlin
Modifier.hazeEffect(state = hazeState) {
    blurEffect {
        blurRadius = 20.dp          // 模糊半径，默认 20.dp
        tints = listOf(
            Color.Black.copy(alpha = 0.15f)  // 颜色叠加，可多个
        )
        noise = 0.1f                // 噪点质感，0f 关闭，默认 0.15f
    }
}
```

---

## 样式优先级（从高到低）

```
HazeEffectScope 内直接设置
    ↓
hazeEffect(style = ...) 参数
    ↓
LocalHazeStyle CompositionLocal
```

---

## 进阶：渐进式模糊

性能开销约 +25%（Android SDK 33+），弹窗场景一般不需要，但可实现边缘淡出效果：

```kotlin
Modifier.hazeEffect(state = hazeState) {
    blurEffect {
        style = HazeMaterials.regular()
    }
    progressive = HazeProgressive.verticalGradient(
        startIntensity = 1f,
        endIntensity = 0f
    )
}
```

性能更好的替代方案（用 mask 模拟渐变，无额外开销）：

```kotlin
Modifier.hazeEffect(state = hazeState) {
    blurEffect { style = HazeMaterials.regular() }
    mask = Brush.verticalGradient(
        colors = listOf(Color.Black, Color.Transparent)
    )
}
```

---

## 平台兼容性

| Android 版本 | 实现方式 |
|---|---|
| Android 12+ (API 31+) | `RenderEffect` 硬件加速 ✅ |
| Android 11 及以下 | 默认降级为半透明遮罩；可启用实验性 `RenderScript` |

启用旧版模糊（实验性）：
```kotlin
// 在 hazeEffect 的 blurEffect 块内
blurEnabled = true  // 默认已启用，Android 11- 需额外配置
```

---

## 与 TurboPlus Backdrop 体系的对比

| | Haze | Kyant Backdrop |
|---|---|---|
| 实现 | `hazeSource` + `hazeEffect` | `drawBackdrop` + `layerBackdrop` |
| Dialog 支持 | ✅ 官方 Sample 有示例 | ⚠️ 需要 in-tree Box，不能用 Popup |
| 依赖 | 独立库 | Kyant 全家桶 |
| 渐进模糊 | `HazeProgressive` API | AGSL RuntimeShader |

---

## 常见问题

**Q：Dialog 里看不到模糊效果？**  
A：检查 `Surface` 的 `color` 是否为不透明色。必须设置 `alpha < 1f`。

**Q：`hazeState` 必须在同一个 composable 树下吗？**  
A：是的。Dialog 和宿主页面共享同一个 `rememberHazeState()` 即可，无需同一层级。

**Q：可以用 `CompositionLocal` 传递 `HazeState` 吗？**
```kotlin
val LocalHazeState = compositionLocalOf { HazeState() }

CompositionLocalProvider(LocalHazeState provides hazeState) {
    // 子树中直接 LocalHazeState.current 使用
}
```