基于 Chris Banes 的官方博客和文档，写一篇技术文档：

---

# Haze 1.0 渐进模糊效果使用指南

## 1. 两种方案的本质区别

Haze 1.0 提供了两种"看起来像渐进模糊"的方案，**选错代价巨大**：

| 方案 | API | 原理 | 性能开销 |
|------|-----|------|----------|
| Progressive Blur | `HazeProgressive` | Runtime Shader / 多层 GraphicsLayer，模糊半径随空间变化 | **5× 于 Masking** |
| Masking | `mask = Brush` | 对整体模糊结果用 alpha mask 做透明度淡出 | 几乎免费 |

渐进模糊使用 runtime shader 的相对成本是 masking 的 5 倍。

---

## 2. 基础设置（前提）

```kotlin
// 1. 共享状态
val hazeState = rememberHazeState()

Box {
    // 2. 内容层打上 source 标记
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(state = hazeState)
    ) { /* 内容 */ }

    // 3. 效果层使用 hazeEffect
    LargeTopAppBar(
        colors = TopAppBarDefaults.largeTopAppBarColors(Color.Transparent),
        modifier = Modifier.hazeEffect(state = hazeState, style = HazeMaterials.ultraThin())
    )
}
```

> **关键**：`hazeSource` 与 `hazeEffect` 必须共享同一个 `HazeState`，且 source 必须是 effect 的背景层（z 轴更低）。

---

## 3. Progressive Blur（真正的渐进模糊）

### 3.1 垂直渐变模糊

Progressive blur 可以让模糊半径在某个维度上产生变化。

```kotlin
LargeTopAppBar(
    modifier = Modifier.hazeEffect(hazeState) {
        progressive = HazeProgressive.verticalGradient(
            startIntensity = 1f,  // 顶部：全强度模糊
            endIntensity = 0f     // 底部：无模糊
        )
    }
)
```

### 3.2 Easing 曲线（关键细节）

线性渐变存在视觉问题——Haze 默认使用 `EaseIn`，并支持传入任意 `Easing` 函数，因为 easing 函数本质是描述变化率的函数，不只适用于时间维度，同样适用于空间维度。

```kotlin
// 默认：EaseIn（推荐，视觉效果自然）
progressive = HazeProgressive.verticalGradient(
    startIntensity = 1f,
    endIntensity = 0f
    // easing 默认为 EaseIn，无需显式指定
)

// 更强的曲线感
progressive = HazeProgressive.verticalGradient(
    startIntensity = 1f,
    endIntensity = 0f,
    easing = EaseInCubic
)

// ❌ 不推荐：LinearEasing 效果不自然
progressive = HazeProgressive.verticalGradient(
    easing = LinearEasing  // 会产生明显的分层感
)
```

### 3.3 径向渐变

```kotlin
modifier = Modifier.hazeEffect(hazeState) {
    progressive = HazeProgressive.RadialGradient()
}
```

### 3.4 各平台底层实现

不同平台使用不同实现，性能特征也不同：Android SDK 31 及以下为 scrim 实现；SDK 32 使用多层 GraphicsLayer（约 2× 非渐进成本）；SDK 33+ 使用 Runtime Shader（约 1.25× 非渐进成本）；iOS/Desktop 等 Skia 平台统一使用 Runtime Shader。

---

## 4. Masking（高性能近似方案）

当帧率不达标时，用 mask 替代 progressive：

```kotlin
LargeTopAppBar(
    modifier = Modifier.hazeEffect(hazeState) {
        mask = Brush.verticalGradient(
            colors = listOf(Color.Magenta, Color.Transparent)
            // 注意：颜色的 RGB 通道被忽略，只有 alpha 有效
            // 所以任何颜色都可以，只需控制透明度
        )
    }
)
```

**视觉区别**：mask 对已模糊的整体结果做透明度淡出，不改变模糊半径；progressive 则让模糊半径本身随位置变化。前者稍显"切割感"，后者更丝滑。

---

## 5. 性能决策树

```
是否需要渐进模糊效果？
├── 是
│   ├── 目标设备 API ≥ 33？
│   │   ├── 是 → 用 HazeProgressive，成本 ~1.25×，可接受
│   │   └── 否（API 32）→ 成本 ~2×，先跑 benchmark 再决定
│   └── 性能不达标？→ 降级到 Masking
└── 只需透明度淡出 → 直接用 Masking，成本约为 0
```

---

## 6. inputScale 性能优化

`inputScale` 可以在模糊前缩放内容，减少像素数量，从而降低模糊成本，代价是略微损失清晰度。

```kotlin
modifier = Modifier.hazeEffect(hazeState) {
    progressive = HazeProgressive.verticalGradient(
        startIntensity = 1f,
        endIntensity = 0f
    )
    inputScale = HazeInputScale.Auto  // 推荐，自动选择缩放值
    // 或手动指定：
    // inputScale = HazeInputScale.Fixed(0.5f)  // 0.5× 分辨率，性能提升明显但有模糊感
}
```

---

## 7. 与 TurboPlus / SleepNow 的注意事项

你在 TurboPlus 中遇到过 `layerBackdrop` 与 `hazeSource` 嵌套冲突。在 Haze 1.0 中，**同样的规则适用**：

```kotlin
// ✅ 正确：hazeSource 在树的外层/兄弟层
Box {
    Content(modifier = Modifier.hazeSource(state))   // source 在外
    AppBar(modifier = Modifier.hazeEffect(state) {   // effect 在内
        progressive = HazeProgressive.verticalGradient(...)
    })
}

// ❌ 错误：hazeEffect 的内容树里套 hazeSource
```

对于 SleepNow 的 WindowManager overlay 场景：overlay window 是独立的 View 层级，无法跨 Window 共享 `HazeState`，渐进模糊只能对**同一 Window 内**的内容生效。

---

## 8. 完整示例：带 Progressive Blur 的顶栏

```kotlin
@Composable
fun HomeScreen() {
    val hazeState = rememberHazeState()

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("首页") },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent
                ),
                modifier = Modifier
                    .hazeEffect(state = hazeState) {
                        style = HazeMaterials.thin()
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = 1f,
                            endIntensity = 0f,
                            easing = EaseInCubic
                        )
                        inputScale = HazeInputScale.Auto
                    }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .padding(padding)
        ) {
            // 内容
        }
    }
}
```

---

**核心结论**：优先用 `Masking` 做性能基线，只在视觉评审通过且设备 API ≥ 33 时升级到 `HazeProgressive`，同时开启 `HazeInputScale.Auto` 作为保险。