# MIUIX 深层能力文档

本文档覆盖 MIUIX 库在现有文档中尚未深入探索的核心能力，包括：弹层系统内部机制、交互反馈系统、下拉刷新、数字选择器、颜色选择器、弹簧物理引擎、过度滚动、Scaffold 骨架、滚动条、浮动工具栏、标签页、搜索栏等。

---

## 1. 弹层系统内部机制（MiuixPopupUtils）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/MiuixPopupUtils.kt`

现有文档提到了 overlay 和 window 层的组件，但没有深入说明弹出层的调度机制。MIUIX 的弹层系统由 `MiuixPopupUtils` 统一管理，分为 Dialog 和 Popup 两条轨道。

### 1.1 架构总览

```
MiuixPopupUtils
├── DialogState       → 对话框状态持有者（by Scaffold 管理）
├── PopupState        → 弹出层状态持有者（by Scaffold 管理）
├── DialogLayout()    → 全局对话框布局创建入口
├── PopupLayout()     → 全局弹出层布局创建入口
├── MiuixPopupHost()  → 宿主渲染器（Scaffold 内置）
└── DialogEntry() / PopupEntry()  → 内部渲染逻辑
```

核心机制：

- **Z-Index 自动递增**：每个弹层获得唯一的 `zIndex`（从 1.0 开始），新弹层始终在最上层。当所有弹层关闭后，zIndex 重置为 1.0。dim 层 zIndex 为 `state.zIndex - 0.001`。
- **双轨道分离**：Dialog 和 Popup 使用独立的 `snapshotStateList`，独立管理。这保证了 Dialog 不会与 Popup 互相干扰。
- **Scaffold 作用域**：弹层可渲染在根 Scaffold（默认，全屏覆盖）或当前 Scaffold。这通过 `LocalDialogStates` / `LocalRootDialogStates` + `LocalPopupStates` / `LocalRootPopupStates` 四组 CompositionLocal 实现。
- **动画队列保护**：使用 `MutableTransitionState` + `pendingOpen` 机制防止快速打开/关闭导致的动画冲突。当上一个动画未完成时又请求打开，会排队等待。
- **键盘与弹层协同**：Dialog 关闭时自动检查 IME 是否显示，如果显示则先隐藏键盘。

### 1.2 DialogState 完整属性

```kotlin
class DialogState(
    val showState: MutableState<Boolean>,  // 显示/隐藏状态
    val zIndex: Float,                     // 自动分配的层级
) {
    var enterTransition: EnterTransition?       // 自定义进入动画
    var exitTransition: ExitTransition?         // 自定义退出动画
    var enableWindowDim: Boolean                // 是否启用窗口变暗（默认 true）
    var enableAutoLargeScreen: Boolean          // 是否自动检测大屏（默认 true）
    var dimEnterTransition: EnterTransition?    // dim 层进入动画
    var dimExitTransition: ExitTransition?      // dim 层退出动画
    var dimAlpha: MutableState<Float>?          // 动态控制 dim 层透明度
    var onDismissFinished: (() -> Unit)?        // 完全关闭后的回调
    var content: @Composable () -> Unit         // 弹层内容
}
```

### 1.3 大屏 vs 小屏自适应动画

通过 `isLargeScreen()` 函数判断（宽度 ≥ 840dp 且高度 ≥ 480dp）：

| 屏幕类型 | 进入动画 | 退出动画 |
|---------|---------|---------|
| 大屏 | `fadeIn` + `scaleIn(0.8 → 1.0)`，spring(damping=0.9, stiffness=438.6) | `fadeOut` + `scaleOut(1.0 → 0.8)`，tween(200, DecelerateEasing(1.5)) |
| 小屏 | `slideInVertically`（从下向上），spring(damping=0.88, stiffness=450) | `slideOutVertically`（从上向下），tween(200, DecelerateEasing(1.5)) |

### 1.4 Dim 层动画

| 弹层类型 | 进入动画 | 退出动画 |
|---------|---------|---------|
| Dialog | `fadeIn(tween(300, DecelerateEasing(1.5)))` | `fadeOut(tween(250, DecelerateEasing(1.5)))` |
| Popup | `fadeIn(tween(300, SinOutEasing))` | `fadeOut(tween(150, SinOutEasing))` |

Dim 层颜色来自 `MiuixTheme.colorScheme.windowDimming`。

### 1.5 高级用法：动态 Dim Alpha

Dialog 支持通过 `dimAlpha: MutableState<Float>` 动态控制 dim 层透明度（0f-1f），可用于实现滑动关闭时的渐变效果：

```kotlin
val dimAlpha = remember { mutableFloatStateOf(1f) }

MiuixPopupUtils.DialogLayout(
    visible = showDialog,
    dimAlpha = dimAlpha,  // 手势滑动时动态更新
    content = { /* ... */ }
)
```

---

## 2. 交互反馈系统（PressFeedback）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/PressFeedback.kt`

现有文档在动画章节简单提到了 SinkFeedback 和 TiltFeedback，但没有深入其内部实现和与 `HoldDownInteraction` 的集成。

### 2.1 SinkFeedback（下沉反馈）

按压时组件缩小，释放时弹簧恢复。

```kotlin
@Immutable
data class SinkFeedback(
    val sinkAmount: Float = 0.94f,                           // 缩放到 94%
    val animationSpec: AnimationSpec<Float> = spring(0.8f, 600f)  // 弹簧参数
) : IndicationNodeFactory
```

**实现细节**：
- 作为 `IndicationNodeFactory`，创建 `SinkFeedbackNode`（继承 `Modifier.Node` + `LayoutModifierNode`）
- 通过 `placeWithLayer` 修改 `scaleX` / `scaleY`
- 同时监听 `PressInteraction` 和 `HoldDownInteraction`：两者任一激活时缩放，同时释放后才恢复
- 当 component 被长按（hold down）时保持缩放态，而不是在 Press → Release 后就恢复

### 2.2 TiltFeedback（倾斜反馈）

根据触摸位置计算 3D 旋转角度，产生"卡片倾斜"的物理感。

```kotlin
@Immutable
data class TiltFeedback(
    val tiltAmount: Float = 8f,                               // 最大旋转角度
    val animationSpec: AnimationSpec<Float> = spring(0.6f, 400f)  // 弹簧参数
) : IndicationNodeFactory
```

**实现细节**：
- 继承 `PointerInputModifierNode`，直接在节点内处理 `PointerEvent`
- 根据触摸位置与组件中心的相对关系计算旋转方向：
  - 触摸上方 → `rotationX = +tiltAmount`（绕 X 轴正旋转）
  - 触摸下方 → `rotationX = -tiltAmount`
  - 触摸左侧 → `rotationY = -tiltAmount`
  - 触摸右侧 → `rotationY = +tiltAmount`
- 同时动态设置 `transformOrigin`：触摸点在左侧 → 旋转轴在右边，反之亦然，产生自然的"按压点凹陷"效果
- 使用 `cameraDistance = 12 * density` 控制透视强度

### 2.3 PressFeedbackType 枚举

```kotlin
enum class PressFeedbackType {
    None,   // 无反馈
    Sink,   // 下沉反馈
    Tilt,   // 倾斜反馈
}
```

### 2.4 与 HoldDownInteraction 的关系

`HoldDownInteraction`（位于 `interfaces/HoldDownInteraction.kt`）是 MIUIX 扩展的交互类型，不在 Compose 标准库中：

```kotlin
sealed interface HoldDownInteraction : Interaction {
    data object HoldDown : HoldDownInteraction
    data object Release : HoldDownInteraction
}
```

被 `BasicComponent` 内部使用，使卡片在长按时保持视觉状态。`SinkFeedback` 和 `TiltFeedback` 都监听此交互以保证长按状态下的反馈一致性。

---

## 3. 下拉刷新（PullToRefresh）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/PullToRefresh.kt`

现有文档只将其列为"扩展入口"，没有详细说明。这是一个完整的下拉刷新实现。

### 3.1 API 概览

```kotlin
@Composable
fun PullToRefresh(
    isRefreshing: Boolean,              // 由调用方管理（ViewModel 状态）
    onRefresh: () -> Unit,              // 触发刷新的回调
    modifier: Modifier = Modifier,
    pullToRefreshState: PullToRefreshState = rememberPullToRefreshState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    topAppBarScrollBehavior: ScrollBehavior? = null,  // 与 TopAppBar 的滚动协调
    color: Color = PullToRefreshDefaults.color,
    circleSize: Dp = PullToRefreshDefaults.circleSize,
    refreshTexts: List<String> = PullToRefreshDefaults.refreshTexts,
    refreshTextStyle: TextStyle = PullToRefreshDefaults.refreshTextStyle,
    content: @Composable () -> Unit,
)
```

### 3.2 状态机

```
Idle → Pulling → ThresholdReached → Refreshing → RefreshComplete → Idle
                                       ↑                              |
                                       └──────────────────────────────┘
                                              (finishRefreshing)
```

- **Idle**：静止状态
- **Pulling**：用户向下拖拽中，未达到阈值
- **ThresholdReached**：拖拽超过阈值，触发触觉反馈（`HapticFeedbackType.GestureThresholdActivate`）
- **Refreshing**：松手后，指示器保持在阈值位置，调用 `onRefresh()`
- **RefreshComplete**：外部将 `isRefreshing` 设为 false 后触发，播放完成动画后回到 Idle

### 3.3 核心常量

```kotlin
private const val MAX_DRAWRATIO = 1 / 6f     // 最大拖拽距离：屏幕高度的 1/6
private const val THRESHOLD_RADIO = 1 / 4f   // 阈值：最大拖拽距离的 1/4
```

### 3.4 与 Overscroll 的协调

- PullToRefresh 内部使用 `NestedScrollConnection` 链：优先由 TopAppBar ScrollBehavior 处理，剩余交给 PullToRefresh，最后交给 Overscroll
- `RefreshState.Refreshing` / `RefreshComplete` 期间，Overscroll 被旁路（`shouldBypassForPullToRefresh()`）
- 在 `Idle` 状态，Overscroll 可以正常接管

### 3.5 弹簧物理集成

- 松手后未达阈值：使用 `animateToSpring(0f)` 回弹
- 松手后达到阈值：使用 `animateToSpring(refreshThresholdOffset)` 移动到阈值位置
- 刷新完成：使用 `animateToSpring(0f)` 复位
- 使用 `withFrameNanos` 驱动帧动画（而非 `Animatable`），获得更精确的帧时间控制

### 3.6 指示器绘制

`RefreshIndicator` 使用 Canvas 绘制，分四个状态：

| 状态 | 绘制方式 |
|------|---------|
| Pulling | 一个 alpha 渐变的圆环 |
| ThresholdReached | 两段半圆弧 + 两侧直线（胶囊状拉伸） |
| Refreshing | 固定圆环 + 绕轨道旋转的小圆点（800ms 匀速旋转，随机初始角度） |
| RefreshComplete | 逐渐缩小的圆环 + alpha 衰减 |

### 3.7 默认值

```kotlin
object PullToRefreshDefaults {
    val color: Color = Color.Gray
    val circleSize: Dp = 20.dp
    val refreshTexts = listOf(
        "Pull down to refresh",    // Pulling 状态（进度 > 50%）
        "Release to refresh",      // ThresholdReached 状态
        "Refreshing...",           // Refreshing 状态
        "Refreshed successfully",  // RefreshComplete 状态
    )
    val refreshTextStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
}
```

---

## 4. 数字选择器（NumberPicker）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/NumberPicker.kt`

现有文档提到它可以与 WindowBottomSheet 组合做时间选择。这里深入 API 和机制。

### 4.1 核心参数

```kotlin
@Composable
fun NumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    range: IntRange = 0..10,
    label: (Int) -> String = { it.toString() },   // 格式化函数
    visibleItemCount: Int = 5,                     // 必须奇数，最小 3
    wrapAround: Boolean = false,                   // 无限循环滚动
    colors: NumberPickerColors = NumberPickerDefaults.colors(),
    textStyle: TextStyle = MiuixTheme.textStyles.title1,
    itemHeight: Dp = NumberPickerDefaults.ItemHeight,  // 45.dp
)
```

### 4.2 视觉效果算法

每个可见项的 alpha 和 scale 由距离中心的远近决定：

```kotlin
val normalizedDistance = (abs(distanceFromCenter) / (halfVisibleCount + 0.5f)).coerceIn(0f, 1f)
val alpha = (1f - normalizedDistance) * (1f - normalizedDistance * 0.5f)
val scale = 1f - 0.2f * normalizedDistance
```

效果：中心项 alpha=1.0 / scale=1.0；边缘项 alpha≈0.5 / scale≈0.8。

### 4.3 滚动物理

- 拖拽阶段：使用 `rememberDraggableState` + `Orientation.Vertical`
- 松手后：使用 `Animatable.animateDecay`（`exponentialDecay(frictionMultiplier=2f)`）做惯性减速
- 惯性结束后：使用 `Animatable.animateTo`（`spring(damping=1f, stiffness=400f)`）吸附到最近项
- `wrapAround=true` 时不限制滚动范围
- 滚动经过每一项时触发 `HapticFeedbackType.TextHandleMove` 触觉反馈

### 4.4 当前项目已验证组合

```kotlin
// 时间选择（24 小时制）
WindowBottomSheet(visible = showSheet, ...) {
    Row {
        NumberPicker(value = hour, range = 0..23, label = { "%02d".format(it) })
        Text(":")
        NumberPicker(value = minute, range = 0..59, label = { "%02d".format(it) })
    }
}
```

---

## 5. 颜色选择器（ColorPicker）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/ColorPicker.kt`

现有文档只在组件列表中提到了它。这是一个支持 4 种颜色空间的专业级颜色选择器。

### 5.1 颜色空间支持

```kotlin
enum class ColorSpace {
    HSV,     // 传统 HSV
    OKHSV,   // 基于 OkLab 的感知均匀 HSV
    OKLAB,   // OkLab 色彩空间（L + a 通道 + b 通道）
    OKLCH,   // OkLch 色彩空间（Lightness + Chroma + Hue）
}
```

### 5.2 HSV 模式（默认）

4 个滑块：色相 → 饱和度 → 明度 → 透明度

- **Hue 滑块**：彩虹色渐变（由 `Transforms.generateHsvHueColors()` 生成）
- **Saturation 滑块**：从灰色到当前色相的饱和色
- **Value 滑块**：从黑色到当前色相 + 饱和度的颜色
- **Alpha 滑块**：从透明到不透明（带棋盘格背景 `drawCheckerboard()`）

### 5.3 OkHSV 模式

基于 OkLab 的感知均匀 HSV，色相变化更均匀，明度感知更自然。同样 4 个滑块布局。使用 `Transforms.colorToOkhsv()` / `Transforms.okhsvToColor()` 做转换。

### 5.4 OkLab 模式

3 个色彩通道 + 透明度：

- **L（明度）滑块**：从当前 a/b 通道的暗色到亮色
- **A 通道滑块**（绿-红轴）：范围 -0.3 到 0.3（内部映射 0..0.6）
- **B 通道滑块**（蓝-黄轴）：范围 -0.3 到 0.3（内部映射 0..0.6）
- **Alpha 滑块**：同上

### 5.5 OkLch 模式

感知最均匀的颜色空间：

- **Hue 滑块**：保持当前 lightness 和 chroma 的色相渐变
- **Lightness 滑块**：保持当前 chroma 和 hue 的明度渐变
- **Chroma 滑块**：保持当前 lightness 和 hue 的饱和度渐变
- **Alpha 滑块**：同上

### 5.6 外部颜色同步

每个模式都实现了双向同步：当外部 `color` 参数变化（非内部修改导致）时，自动更新内部滑块位置。通过 `SideEffect` + `toArgb()` 比较实现。

### 5.7 通用的 ColorSlider 组件

`ColorPicker` 的所有滑块都是基于同一个内部 `ColorSlider` 组件：

- 使用 `Brush.horizontalGradient` 绘制滑块轨道
- 使用 `BoxWithConstraints` + `draggable` 实现拖动
- 白色圆形指示器 + 径向渐变光晕
- 自动处理 RTL 布局方向

---

## 6. 弹簧物理引擎（SpringEngine & SpringMath）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/SpringUtils.kt`

现有文档完全没提到这个定制物理引擎。

### 6.1 阻尼公式

```kotlin
// 将归一化输入转换为阻尼距离
fun obtainDampingDistance(normalizedInput: Float, range: Float): Float {
    val x = normalizedInput.coerceIn(0f, 1f).toDouble()
    val dampedFactor = x - x.pow(2.0) + (x.pow(3.0) / 3.0)
    return (dampedFactor * range).toFloat()
}

// 反函数：从阻尼距离还原原始触摸距离（用于动画中断恢复）
fun obtainTouchDistance(currentPixelOffset: Float, range: Float): Float {
    val part2 = range.toDouble().pow(2.0 / 3.0) * sign(base) * abs(base).pow(1.0 / 3.0)
    return (range - part2).toFloat()
}
```

阻尼曲线特性（`x - x² + x³/3`）：
- x=0: 阻尼=0（完全无阻力）
- x=0.5: 阻尼≈0.292
- x=1: 阻尼≈0.333（最大阻力，手感温和不突兀）

### 6.2 SpringOperator

使用欧拉积分实现弹簧物理：

```kotlin
// 初始化
val angularFrequency = (2π / naturalPeriod)
stiffnessOverMass = angularFrequency²    // k/m = ω²
dampingCoefficient = 2 * ζ * ω          // c/m

// 每帧计算
velocity = velocity * exp(-dampingCoefficient * dt) + stiffnessOverMass * (target - current) * dt
position += dt * velocity
```

### 6.3 自适应弹簧周期

```kotlin
const val HIGH_VELOCITY_THRESHOLD = 5000.0     // 高速阈值 (px/s)
const val STANDARD_SPRING_PERIOD = 0.4f        // 标准周期 (秒)
const val SLOWER_SPRING_PERIOD_FOR_HIGH_VELOCITY = 0.55f  // 高速时用更慢的弹簧
```

当初速度超过 5000px/s 时，使用 0.55s 的较慢周期，避免回弹过于剧烈。

### 6.4 均衡检测

弹簧动画完成的判定：
- 弹簧穿过目标位置（从一侧到另一侧）
- 或位置与目标距离 < 1px

### 6.5 使用者

- `PullToRefresh`：用 `animateToSpring()` 驱动弹性动画
- `Overscroll`：用 `startSpringAnimation()` 做回弹
- 两处都使用 `withFrameNanos` 精确帧计时，而不是协程延迟

---

## 7. 过度滚动效果（Overscroll）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/Overscroll.kt`

现有文档完全没有涉及。这是 Compose Multiplatform 上实现的 iOS 风格弹性过度滚动。

### 7.1 修饰符 API

```kotlin
// 垂直过度滚动
fun Modifier.overScrollVertical(
    nestedScrollToParent: Boolean = true,
    isEnabled: () -> Boolean = { platform() == Platform.Android || platform() == Platform.IOS },
): Modifier

// 水平过度滚动
fun Modifier.overScrollHorizontal(
    nestedScrollToParent: Boolean = true,
    isEnabled: () -> Boolean = { platform() == Platform.Android || platform() == Platform.IOS },
): Modifier

// 通用过度滚动
fun Modifier.overScrollOutOfBound(
    isVertical: Boolean = true,
    nestedScrollToParent: Boolean = true,
    isEnabled: () -> Boolean = { platform() == Platform.Android || platform() == Platform.IOS },
): Modifier
```

### 7.2 工作原理

- 使用自定义 `LayoutModifierNode`（OverscrollNode）+ `NestedScrollConnection`
- 滚动到边界后，用 `placeWithLayer { translationY/translationX = offset }` 偏移内容
- 偏移量通过 `SpringMath.obtainDampingDistance()` 做非线性阻尼
- 松手后使用 `SpringEngine` 弹簧回弹到 0

### 7.3 与 PullToRefresh 的协作

- OverscrollNode 查询 `LocalPullToRefreshState` 的值
- 当 PullToRefresh 处于非 Idle 状态且方向为垂直时，Overscroll 自动旁路，让 PullToRefresh 完全接管
- 这避免了两种弹性效果同时作用导致的冲突

### 7.4 平台默认

默认只在 Android 和 iOS 上启用（检测 `platform()` 返回值），桌面端和 Web 端默认关闭。可通过 `isEnabled` 参数覆盖。

### 7.5 MiuixOverscrollFactory

路径：`utils/OverscrollFactory.kt`，将上述 overscroll 封装为标准 Compose `OverscrollFactory`，使 `LazyColumn` 等标准可滚动组件也能获得 MIUIX 风格的弹性效果。

---

## 8. Scaffold 页面骨架

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/Scaffold.kt`

现有文档多次强调"不要用 Scaffold 替换当前项目的 Gleep 骨架"，但没有说明 Scaffold 本身的能力。

### 8.1 布局槽位

```
┌─────────────────────────────┐
│          TopBar              │
├─────────────────────────────┤
│                             │
│         Content             │
│   (with contentPadding)     │
│                             │
├─────────────────────────────┤
│  [FloatingToolbar]          │ ← 8 个可选位置
│         [FAB]               │ ← 4 个可选位置
│      [Snackbar]             │
├─────────────────────────────┤
│        BottomBar             │
└─────────────────────────────┘
│         PopupHost            │ ← zIndex 最高，覆盖整个 Scaffold
└─────────────────────────────┘
```

### 8.2 FAB 位置

```kotlin
FabPosition.Start       // 底部左侧
FabPosition.Center      // 底部居中
FabPosition.End         // 底部右侧（默认）
FabPosition.EndOverlay  // 底部右侧，覆盖在 BottomBar 上方
```

### 8.3 FloatingToolbar 位置

8 个位置，对应屏幕的 8 个方位：

```kotlin
ToolbarPosition.TopStart / TopCenter / TopEnd
ToolbarPosition.CenterStart / CenterEnd
ToolbarPosition.BottomStart / BottomCenter / BottomEnd
```

### 8.4 内部架构

- 使用 `SubcomposeLayout` 按序测量和放置槽位
- 测量顺序：Popup → TopBar → Snackbar → FAB → BottomBar → FloatingToolbar → MainContent
- 放置顺序：MainContent（最底层）→ TopBar → Snackbar → BottomBar → FloatingToolbar → FAB → Popup（最顶层）
- Content padding 根据 TopBar/BottomBar 的实际测量高度动态计算
- `contentWindowInsets` 默认使用 `systemBars + displayCutout`，通过 `MutableWindowInsets` 避免不必要的重组

### 8.5 弹层作用域

Scaffold 内部创建了 4 个 CompositionLocal：

```kotlin
LocalPopupStates       ← 当前 Scaffold 的 Popup 状态列表
LocalDialogStates      ← 当前 Scaffold 的 Dialog 状态列表
LocalRootDialogStates  ← 引用根 Scaffold 的 Dialog 列表（嵌套时的代理）
LocalRootPopupStates   ← 引用根 Scaffold 的 Popup 列表（嵌套时的代理）
```

嵌套 Scaffold 时，子 Scaffold 的 `LocalRootDialogStates` 指向父的 `dialogStates`，使得子 Scaffold 中的弹层可以渲染在父级全屏范围内。

---

## 9. 滚动条（ScrollBar）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/ScrollBar.kt`

被标记为 `@ExperimentalScrollBarApi`。现有文档没有提及。

### 9.1 适配器模式

```kotlin
interface ScrollBarAdapter {
    val scrollOffset: Double   // 当前滚动位置
    val contentSize: Double    // 内容总大小
    val viewportSize: Double   // 视口大小
    suspend fun scrollTo(scrollOffset: Double)
}

// 工厂函数
fun rememberScrollBarAdapter(scrollState: ScrollState): ScrollBarAdapter
fun rememberScrollBarAdapter(scrollState: LazyListState): ScrollBarAdapter
fun rememberScrollBarAdapter(scrollState: LazyGridState): ScrollBarAdapter
```

### 9.2 两种方向

```kotlin
@Composable
fun VerticalScrollBar(
    adapter: ScrollBarAdapter,
    // ... 主题化参数
)

@Composable
fun HorizontalScrollBar(
    adapter: ScrollBarAdapter,
    // ... 主题化参数
)
```

### 9.3 交互行为

- **显示/隐藏**：滚动时显示（opacity=1.0），静止 1000ms 后自动淡出（500ms tween）
- **悬停**：鼠标悬停时保持显示，延迟隐藏计时
- **拖拽**：拖拽 thumb 时宽度从 3.64dp 扩展到 6dp（150ms tween），alpha 从 0.1 提升到 0.3
- **触摸目标**：触摸区域宽度为 48dp（远大于可视宽度 3.64dp），符合无障碍要求
- **Thumb 长度**：动画插值变化（150ms），平滑过渡

### 9.4 默认参数

```kotlin
object ScrollBarDefaults {
    val ThumbWidth = 3.64.dp
    val EndPadding = 3.46.dp
    val ThumbMinLength = 36.dp
    val TouchTargetWidth = 48.dp
    val DragThumbWidth = 6.dp
    val ThumbAlpha = 0.1f
    val DragThumbAlpha = 0.3f
    val FadeDelayMillis = 1000
    val FadeDurationMillis = 500
    val DragAnimationDurationMillis = 150
}
```

---

## 10. 浮动工具栏（FloatingToolbar）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/FloatingToolbar.kt`

现有文档只在组件列表中提到了它。

### 10.1 API

```kotlin
@Composable
fun FloatingToolbar(
    modifier: Modifier = Modifier,
    color: Color = FloatingToolbarDefaults.defaultColor(),  // surfaceContainer
    cornerRadius: Dp = FloatingToolbarDefaults.CornerRadius, // 50.dp
    outSidePadding: PaddingValues = FloatingToolbarDefaults.OutSidePadding, // 12dp, 8dp
    shadowElevation: Dp = 4.dp,
    showDivider: Boolean = false,  // 是否显示边框分隔线
    content: @Composable () -> Unit,
)
```

### 10.2 视觉效果

- 默认圆角 50dp（胶囊/药丸状）
- 带投影（`graphicsLayer { shadowElevation }`）
- `showDivider=true` 时额外绘制 0.75dp 的边框线（颜色来自 `MiuixTheme.colorScheme.dividerLine`）
- 内部使用 `pointerInput { detectTapGestures }` 消费点击事件，防止穿透
- 位置由父级 Scaffold 通过 `ToolbarPosition` 控制

### 10.3 在项目中的使用

FloatingToolbar 适合做页面内的浮动快捷操作栏，但不是替代 Gleep 导航体系的组件。

---

## 11. 标签页（TabRow）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/TabRow.kt`

现有文档只在组件列表中提到了它。

### 11.1 两种变体

**TabRow**：基础标签页

```kotlin
@Composable
fun TabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    minWidth: Dp = 76.dp,
    maxWidth: Dp = 98.dp,
    height: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
    itemSpacing: Dp = 9.dp,
    // ...
)
```

**TabRowWithContour**：带外轮廓的标签页（外层圆角 + 内层圆角形成双边框效果）

```kotlin
@Composable
fun TabRowWithContour(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    minWidth: Dp = 62.dp,
    maxWidth: Dp = 84.dp,
    height: Dp = 45.dp,
    cornerRadius: Dp = 8.dp,
    itemSpacing: Dp = 5.dp,
    // ...
)
```

### 11.2 自适应宽度算法

```kotlin
fun calculateTabWidth(tabCount, minWidth, maxWidth, spacing, availableWidth): Dp {
    val totalSpacing = (tabCount - 1) * spacing
    val contentWidth = availableWidth - totalSpacing
    val idealWidth = contentWidth / tabCount

    return when {
        idealWidth < minWidth  → minWidth    // 太窄，用最小宽度（可滚动）
        idealWidth > maxWidth  → maxWidth    // 太宽，用最大宽度
        else                   → idealWidth  // 刚好，填满可用空间
    }
}
```

### 11.3 动画机制

- 选中指示器（背景色块）使用 `Animatable` 在标签间动画移动（`tween(200, LinearEasing)`）
- 自动滚动 LazyRow 使选中标签居中（`animateScrollToItem`）
- 滚动偏移量跟踪：`firstVisibleItemIndex * (tabWidth + spacing) + firstVisibleItemScrollOffset`
- 指示器 `offset` 与滚动偏移量联动，确保在滚动时指示器始终在正确位置

### 11.4 颜色

```kotlin
TabRowColors(
    backgroundColor: Color,          // 未选中背景
    contentColor: Color,             // 未选中文字
    selectedBackgroundColor: Color,  // 选中背景（指示器色）
    selectedContentColor: Color,     // 选中文字
)
```

默认值来自主题 `MiuixTheme.colorScheme`。

---

## 12. 搜索栏（SearchBar & InputField）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/SearchBar.kt`

现有文档提到了它可以做"搜索框 + 展开结果区"，但没有深入 API。

### 12.1 SearchBar 容器

```kotlin
@Composable
fun SearchBar(
    inputField: @Composable () -> Unit,     // 输入框（通常用 InputField）
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    insideMargin: DpSize = DpSize(12.dp, 0.dp),
    expanded: Boolean = false,
    outsideEndAction: @Composable (() -> Unit)? = null,  // 展开时右侧额外操作
    content: @Composable ColumnScope.() -> Unit,          // 展开时的搜索结果区域
)
```

- 输入框和外部操作在 Row 中（输入框 weight(1f)）
- 外部操作通过 `AnimatedVisibility` + `expandHorizontally` + `slideInHorizontally` 入场
- 结果区域通过 `AnimatedVisibility(visible = expanded)` 显示
- 按返回键自动折叠（通过 `NavigationBackHandler`）

### 12.2 InputField 输入框

```kotlin
@Composable
fun InputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,              // IME 搜索按钮回调
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    label: String = "",                      // 未聚焦时的占位文字
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,   // 默认搜索图标
    trailingIcon: @Composable (() -> Unit)? = null,  // 默认清除按钮（有内容时显示）
    interactionSource: MutableInteractionSource? = null,
)
```

### 12.3 关键实现细节

- 使用 `BasicTextField` + `decorationBox` 自定义外观，背景为 `surfaceContainerHigh` + `miuixCapsuleShape()`
- 清除按钮使用 `fadeIn` / `fadeOut` 动画
- 键盘 IME Action 设为 `ImeAction.Search`
- **API 26-27 兼容性修复**：在这些版本上 focus 有 bug（`hasFocusReassignBug`），变通方案是在折叠时禁用 TextField，使用 `pointerInput` 检测点击来展开
- 折叠时如果输入不为空，先做文字淡出动画再清空查询内容

### 12.4 默认尺寸

```kotlin
object SearchBarDefaults {
    val InsideMargin = DpSize(12.dp, 0.dp)
    val InputFieldMinHeight = 45.dp
    val InputFieldFontSize = 17.sp
    val LeadingIconStartPadding = 16.dp
    val LeadingIconEndPadding = 8.dp
    val TrailingIconStartPadding = 8.dp
    val TrailingIconEndPadding = 16.dp
}
```

---

## 13. 颜色空间工具（color/）

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/color/`

现有文档几乎没有涉及。这些是颜色选择器的基础设施。

### 13.1 数据结构

```kotlin
data class Hsv(val h: Float, val s: Float, val v: Float)      // H: 0-360, S: 0-100, V: 0-100
data class OkHsv(val h: Float, val s: Float, val v: Float)     // H: 0-1, S: 0-1, V: 0-1
data class OkLab(val l: Float, val a: Float, val b: Float)     // L: 0-100, A: -100-100, B: -100-100
data class OkLch(val l: Float, val c: Float, val h: Float)     // L: 0-100, C: 0-100, H: 0-360
```

### 13.2 转换 API

```kotlin
// 扩展函数
fun Color.toOkLab(): OkLab
fun Color.toOkLch(): OkLch
fun Color.toHsv(): Hsv

// 反向转换
fun OkLab.toColor(alpha: Float = 1f): Color
fun OkLch.toColor(alpha: Float = 1f): Color
fun Hsv.toColor(alpha: Float = 1f): Color
fun OkHsv.toColor(alpha: Float = 1f): Color
```

### 13.3 Transforms 工具方法

`Transforms` 对象提供：
- `generateHsvHueColors()`：生成 HSV 色相渐变色列表
- `generateOkHsvHueColors()`：生成 OkHSV 色相渐变色列表
- `generateOkLchHueColors(l, c)`：生成 OkLch 色相渐变色列表
- `colorToOkhsv(color)` → `FloatArray(3)`
- `okhsvToColor(h, s, v, alpha)` → `Color`
- `oklchToColor(l, c, h, alpha)` → `Color`

---

## 14. 交互基础设施（interfaces/ + utils/Pressable.kt）

### 14.1 HoldDownInteraction

路径：`interfaces/HoldDownInteraction.kt`

```kotlin
sealed interface HoldDownInteraction : Interaction {
    data object HoldDown : HoldDownInteraction
    data object Release : HoldDownInteraction
}

fun InteractionSource.collectIsHeldDownAsState(): State<Boolean>
```

这是 MIUIX 对标准 Compose Interaction 体系的扩展。标准库只有 Press/Focus/Hover/Drag，没有长按状态。`HoldDownInteraction` 填补了这个空白，使得组件可以区分"快速点击"和"按住不放"。

### 14.2 pressable() 修饰符

路径：`utils/Pressable.kt`

MIUIX 的自定义按压手势处理：
- 可配置延迟（默认 150ms，避免滚动时误触发按压闪烁）
- 生成 `PressInteraction` 和 `HoldDownInteraction` 事件
- 使用 `AbstractPressableNode` + `PointerInputModifierNode` 实现
- 用于 `BasicComponent` 内部，支持按压视觉状态

### 14.3 MiuixIndication

路径：`utils/MiuixIndication.kt`

默认的按压波纹效果：
- 矩形叠加层（带圆角裁剪）
- 120ms 动画持续时间
- Press: alpha += 6%，Hover: alpha += 8%，Focus: alpha += 10%，HoldDown: alpha += 6%
- 使用 `placeWithLayer` 实现矩形缩放

### 14.4 scrollEndHaptic

路径：`utils/ScrollEndHaptic.kt`

一个修饰符，在投掷滚动到达边界时触发 `HapticFeedbackType.TextHandleMove` 触觉反馈。

---

## 15. MiuixIcons 图标权重体系

路径：`miuix-core/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon/MiuixIcons.kt`

```kotlin
object MiuixIcons {
    object Basic   // 基础线性（当前唯一有实现的权重）
    object Light   // 轻量（空壳，预留给未来）
    object Regular // 常规（空壳，预留给未来）
    object Heavy   // 粗重（空壳，预留给未来）
}
```

现有文档只提到 `miuix-icons` 是一个扩展图标库，但没有提到这个图标权重体系设计。目前只有 `Basic` 权重有具体实现（约 110 个 ImageVector 图标），`Light`/`Regular`/`Heavy` 是预留的扩展点。

---

## 16. Shape 平滑圆角系统

路径：`miuix-shapes/src/commonMain/kotlin/top/yukonga/miuix/kmp/shapes/`

### 16.1 G2 连续性

MIUIX 的平滑圆角使用 G2（曲率连续）Bezier 曲线，而不是标准圆角的 G1（切线连续）。G2 连续性消除了圆角与直线交接处的视觉"折痕"。

### 16.2 Shape 层级

```
miuixShape() / miuixCapsuleShape() / miuixUnevenShape()
    ↓ (由 MiuixTheme.smoothRounding 开关控制)
SmoothRoundedCornerShape / SmoothCapsuleShape / SmoothUnevenRoundedCornerShape  (平滑)
    或
RoundedCornerShape / CircleShape  (标准 Fallback)
```

### 16.3 CachedOutlineShape

`SmoothRounding.kt` 中定义的 Shape 包装器，缓存 Outline 计算结果。当 size/density/layoutDirection 不变时直接返回缓存，避免重复的 G2 路径计算。

---

## 17. 平台适配能力

目录：`miuix-core/src/*Main/kotlin/`

### 17.1 Platform 枚举

```kotlin
enum class Platform { Android, IOS, Desktop, WasmJs, MacOS, Js }
expect fun platform(): Platform
```

### 17.2 平台特定能力

| expect 声明 | Android | iOS | Desktop (JVM) | macOS | Web (Wasm/JS) |
|------------|---------|-----|---------------|-------|---------------|
| `platform()` | Android | IOS | Desktop | MacOS | WasmJs/Js |
| `getRoundedCorner()` | 从 WindowInsets 获取 | 返回 0 | 返回 0 | 返回 0 | 返回 0 |
| `platformDialogProperties()` | 标准 DialogProperties | 标准 | 标准 | 标准 | 标准 |
| `RemovePlatformDefaultDialogEffects()` | Android 特定处理 | No-op | No-op | No-op | No-op |
| `hasFocusReassignBug` | API 26-27 返回 true | false | false | false | false |

`hasFocusReassignBug` 被 `SearchBar` 用于兼容性变通方案（见第 12 节）。

---

## 18. 当前项目中的使用优先级建议

### 高优先级（已验证或可直接使用）

| 组件 | 适用场景 |
|------|---------|
| `NumberPicker` | 时间选择、数值步进输入（已验证） |
| `SearchBar` | 页面内搜索功能 |
| `TabRow` | 页面内标签切换 |
| `Overscroll` | 列表弹性效果（已通过 MiuixTheme 默认启用） |
| `ScrollBar` | 长列表滚动指示（实验性 API，按需开启） |

### 中优先级（能力边界了解）

| 组件 | 适用场景 |
|------|---------|
| `ColorPicker` | 主题色自定义、颜色配置 |
| `PullToRefresh` | 下拉刷新数据 |
| `FloatingToolbar` | 页面内浮动快捷操作 |
| `Scaffold` | 仅限新的独立子系统（不替换 Gleep 骨架） |
| PressFeedback（Sink/Tilt） | 增强交互反馈的可选方案 |

### 底层能力（开发者参考）

| 系统 | 用途 |
|------|------|
| `MiuixPopupUtils` | 理解弹层调度机制，调试弹层相关问题 |
| `SpringEngine` | 需要自定义弹簧物理效果时参考 |
| 颜色空间（OkLab/OkLch 等） | 需要颜色计算/转换时使用 |
| `HoldDownInteraction` | 需要长按状态的自定义组件 |

---

## 19. 未纳入本文档的范围

以下已在现有文档中充分覆盖：
- 基础组件 API（Button、TextField、Card 等）：见 `miuix-page-reuse-guide.md`
- 设置/偏好项组件：见 `miuix-page-reuse-guide.md` 第 8.4 节
- Overlay / Window 弹层组件 API：见 `miuix-page-reuse-guide.md` 第 8.5 节
- 主题系统（MiuixTheme、Colors、TextStyles）：见 `miuix-page-reuse-guide.md` 第 4.6 节和第 6 节
- Blur 能力（textureBlur、LayerBackdrop）：见 `miuix-page-reuse-guide.md` 第 4.7 节
- 动画系统（缓动函数、Spring 配置）：见 `animation.md`
- Backdrop 技术文档：见 `backdrop-technical-doc.md`
- Haze 模糊效果：见 `haze.md` 和 `haze-dibanmohu.md`
