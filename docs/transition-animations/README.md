# Miuix 转场动画完整实现

本目录包含 Miuix UI 库中所有转场/过渡动画的核心实现文件。

## 文件清单

### 1. NavDisplay.kt
**路径**: `miuix-navigation3-ui/src/commonMain/kotlin/androidx/navigation3/ui/NavDisplay.kt`

**功能**: 导航场景转场动画的核心实现

**主要特性**:
- 场景间水平滑动转场 (slideInHorizontally/slideOutHorizontally)
- 预测性返回手势支持 (Predictive Back Gesture)
- 自定义缓动曲线 `NavTransitionEasing`
- MIUI 特效支持：圆角裁剪、遮罩层渐变、输入拦截
- 支持共享元素转场 (SharedTransitionScope)

**动画参数**:
```kotlin
// 前进动画 (500ms)
slideInHorizontally(initialOffsetX = { it })
slideOutHorizontally(targetOffsetX = { -it / 4 })

// 返回动画 (500ms)
slideInHorizontally(initialOffsetX = { -it / 4 })
slideOutHorizontally(targetOffsetX = { it })

// 预测性返回 (550ms, LinearEasing)
```

**使用示例**:
```kotlin
NavDisplay(
    backStack = backStack,
    transitionEffects = NavDisplayTransitionEffects(
        enableCornerClip = true,
        dimAmount = 0.5f,
        blockInputDuringTransition = true,
        popDirectionFollowsSwipeEdge = false
    )
) { key ->
    NavEntry(key) { /* 内容 */ }
}
```

---

### 2. NavTransitionEasing.kt
**路径**: `miuix-navigation3-ui/src/commonMain/kotlin/androidx/navigation3/animation/NavTransitionEasing.kt`

**功能**: 基于弹簧物理模型的自定义缓动曲线

**物理参数**:
- `response`: 0.8f (响应时间)
- `damping`: 0.95f (阻尼系数)

**实现原理**:
```kotlin
// 基于欠阻尼弹簧系统
w = sqrt(4k - c²) / 2
r = -c / 2
transform(t) = e^(rt) * (-cos(wt) + (r/w) * sin(wt)) + 1
```

**特点**:
- 支持正向变换 `transform(fraction)`
- 支持反向变换 `inverseTransform(fraction)` (用于预测性返回)
- 提供自然的弹性过渡效果

---

### 3. DialogContentLayout.kt
**路径**: `miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/layout/DialogContentLayout.kt`

**功能**: 对话框转场动画的共享布局逻辑

**动画策略**:

#### 大屏设备 (宽度 ≥ 840dp, 高度 ≥ 480dp)
```kotlin
// 进入动画
fadeIn + scaleIn(initialScale = 0.8f)
animationSpec = folmeSpring(damping = 0.9f, response = 0.3f)

// 退出动画
fadeOut + scaleOut(targetScale = 0.8f)
animationSpec = tween(260ms, DecelerateEasing(1.5f))
```

#### 小屏设备
```kotlin
// 进入动画
slideInVertically(initialOffsetY = { it })
animationSpec = spring(dampingRatio = 0.88f, stiffness = 450f)

// 退出动画
slideOutVertically(targetOffsetY = { it })
animationSpec = tween(260ms, DecelerateEasing(1.5f))
```

**预测性返回**:
- 大屏: 缩放动画 (scale: 1.0 → 0.8)
- 小屏: 位移动画 (translationY: 0 → dialogHeight)

**使用示例**:
```kotlin
DialogContentLayout(
    show = showDialog,
    title = "标题",
    summary = "摘要",
    enableWindowDim = true,
    onDismissRequest = { showDialog = false }
) {
    // 对话框内容
}
```

---

### 4. BottomSheetContentLayout.kt
**路径**: `miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/layout/BottomSheetContentLayout.kt`

**功能**: 底部抽屉转场动画的共享布局逻辑

**动画参数**:
```kotlin
// 进入/退出动画
animationSpec = folmeSpring(damping = 0.9f, response = 0.38f)

// 拖拽手柄按压反馈
scale: 1.0 → 1.15 (100ms)
width: 45dp → 55dp (100ms)
```

**手势支持**:
- 拖拽手柄拖动
- 嵌套滚动 (NestedScrollConnection)
- 预测性返回手势
- 阻尼效果 (向上拖拽时 dampingFactor = 0.1f)

**关闭阈值**:
```kotlin
dismissThreshold = 150.dp
velocityThreshold = 800.dp
```

**使用示例**:
```kotlin
BottomSheetContentLayout(
    show = showSheet,
    title = "标题",
    allowDismiss = true,
    enableNestedScroll = true,
    onDismissRequest = { showSheet = false }
) {
    // 底部抽屉内容
}
```

---

### 5. MiuixPopupUtils.kt
**路径**: `miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/MiuixPopupUtils.kt`

**功能**: 弹窗和对话框的动画管理工具类

**遮罩层动画**:

#### 对话框遮罩
```kotlin
DialogDimEnter = fadeIn(tween(300ms, DecelerateEasing(1.5f)))
DialogDimExit = fadeOut(tween(250ms, DecelerateEasing(1.5f)))
```

#### 弹窗遮罩
```kotlin
PopupDimEnter = fadeIn(tween(300ms, SinOutEasing))
PopupDimExit = fadeOut(tween(150ms, SinOutEasing))
```

**默认内容动画**:

#### 对话框
- 大屏: `fadeIn + scaleIn(0.8f)` / `fadeOut + scaleOut(0.8f)`
- 小屏: `slideInVertically` / `slideOutVertically`

#### 弹窗
- 进入: `fadeIn(200ms)`
- 退出: `fadeOut(150ms)`

**Z-index 管理**:
- 自动递增 Z-index 确保层叠顺序
- 支持多个弹窗/对话框同时显示

**使用示例**:
```kotlin
// 对话框布局
MiuixPopupUtils.DialogLayout(
    visible = showState,
    enterTransition = fadeIn() + scaleIn(),
    exitTransition = fadeOut() + scaleOut(),
    enableWindowDim = true
) {
    // 对话框内容
}

// 弹窗布局
MiuixPopupUtils.PopupLayout(
    visible = showState,
    enableWindowDim = true,
    enableBackHandler = true
) {
    // 弹窗内容
}
```

---

## 动画时长总览

| 动画类型 | 时长 | 缓动曲线 |
|---------|------|---------|
| 导航前进/返回 | 500ms | NavTransitionEasing (response=0.8f, damping=0.95f) |
| 预测性返回 | 550ms | LinearEasing |
| 对话框进入 (大屏) | ~300ms | folmeSpring (damping=0.9f, response=0.3f) |
| 对话框进入 (小屏) | ~300ms | spring (dampingRatio=0.88f, stiffness=450f) |
| 对话框退出 | 260ms | DecelerateEasing(1.5f) |
| 对话框遮罩进入 | 300ms | DecelerateEasing(1.5f) |
| 对话框遮罩退出 | 250ms | DecelerateEasing(1.5f) |
| 底部抽屉 | ~380ms | folmeSpring (damping=0.9f, response=0.38f) |
| 弹窗进入 | 200ms | tween |
| 弹窗退出 | 150ms | tween |
| 弹窗遮罩进入 | 300ms | SinOutEasing |
| 弹窗遮罩退出 | 150ms | SinOutEasing |

---

## 核心动画规范

### 1. 缓动曲线
- **NavTransitionEasing**: 导航转场专用，基于弹簧物理模型
- **folmeSpring**: MIUI 风格弹性动画
- **DecelerateEasing**: 减速缓动，参数可调
- **SinOutEasing**: 正弦缓出
- **LinearEasing**: 线性 (仅用于预测性返回)

### 2. 转场方向
- **前进**: 新页面从右侧滑入，旧页面向左移动 1/4 宽度
- **返回**: 新页面从左侧 1/4 位置滑入，旧页面向右滑出
- **预测性返回**: 跟随手势进度，支持中断和恢复

### 3. MIUI 特效
- **圆角裁剪**: 顶层场景显示圆角边缘
- **遮罩渐变**: 底层场景添加黑色半透明遮罩 (alpha: 0 → 0.5)
- **输入拦截**: 非目标场景在转场期间拦截触摸事件

### 4. 预测性返回
- 支持手势进度跟随
- 支持手势取消后恢复
- 支持中断正在进行的前进动画
- 物理曲线的反向变换确保流畅过渡

---

## 依赖关系

```
NavDisplay.kt
├── NavTransitionEasing.kt (自定义缓动)
└── AbsoluteSmoothUnevenRoundedCornerShape (圆角裁剪)

DialogContentLayout.kt
├── folmeSpring (弹性动画)
├── DecelerateEasing (减速缓动)
└── NavigationBackHandler (返回手势)

BottomSheetContentLayout.kt
├── folmeSpring (弹性动画)
├── NestedScrollConnection (嵌套滚动)
└── NavigationBackHandler (返回手势)

MiuixPopupUtils.kt
├── AnimatedVisibility (可见性动画)
├── DecelerateEasing (减速缓动)
└── SinOutEasing (正弦缓出)
```

---

## 最佳实践

### 1. 选择合适的动画类型
- **页面导航**: 使用 `NavDisplay`
- **模态对话框**: 使用 `DialogContentLayout` 或 `MiuixPopupUtils.DialogLayout`
- **底部抽屉**: 使用 `BottomSheetContentLayout`
- **轻量弹窗**: 使用 `MiuixPopupUtils.PopupLayout`

### 2. 自定义转场动画
```kotlin
// 在 Scene.metadata 中指定
NavDisplay.transitionSpec {
    slideInHorizontally() with slideOutHorizontally()
}

NavDisplay.popTransitionSpec {
    slideInHorizontally() with slideOutHorizontally()
}

NavDisplay.predictivePopTransitionSpec { swipeEdge ->
    // 根据滑动边缘返回不同动画
    if (swipeEdge == NavigationEvent.EDGE_RIGHT) {
        // 从右边缘滑动
    } else {
        // 从左边缘滑动
    }
}
```

### 3. 性能优化
- 使用 `@NonRestartableComposable` 减少重组
- 使用 `remember` 缓存动画规格
- 避免在动画期间进行重度计算
- 使用 `derivedStateOf` 优化状态派生

### 4. 手势处理
- 预测性返回自动处理，无需额外代码
- 底部抽屉支持拖拽和嵌套滚动
- 可通过 `allowDismiss` 控制是否允许手势关闭

---

## 技术细节

### 弹簧物理模型
```kotlin
// NavTransitionEasing 实现
omega = 2π / response
k = omega²
c = damping * 4π / response
w = sqrt(4k - c²) / 2
r = -c / 2

// 欠阻尼弹簧响应
x(t) = e^(rt) * (-cos(wt) + (r/w) * sin(wt)) + 1
```

### Z-index 管理
- 前进导航: targetZIndex = initialZIndex + 1
- 返回导航: targetZIndex = initialZIndex - 1
- 预测性返回: 保持现有 Z-index 直到提交

### 生命周期管理
- 转场期间: `Lifecycle.State.STARTED`
- 转场完成: `Lifecycle.State.RESUMED`
- 确保动画完成前不会销毁内容

---

## 常见问题

### Q: 如何禁用转场动画？
```kotlin
NavDisplay(
    transitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) },
    popTransitionSpec = { ContentTransform(EnterTransition.None, ExitTransition.None) }
)
```

### Q: 如何调整动画速度？
修改 `tween` 的 `durationMillis` 参数或 `folmeSpring` 的 `response` 参数。

### Q: 如何自定义遮罩层透明度？
```kotlin
NavDisplayTransitionEffects(dimAmount = 0.3f) // 0f-1f
```

### Q: 如何禁用圆角裁剪？
```kotlin
NavDisplayTransitionEffects(enableCornerClip = false)
```

---

## 版权信息

```
Copyright 2025, compose-miuix-ui contributors
SPDX-License-Identifier: Apache-2.0
```

部分代码基于 Android Open Source Project (Apache License 2.0)。
