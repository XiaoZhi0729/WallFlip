# MIUIX 页面复用指南

这份文档回答 5 个问题：

1. 当前仓库到底接入了哪些 MIUIX 模块。
2. 哪些能力只是本地源码参考，还不能直接在 app 里用。
3. 不同页面需求优先选什么组件。
4. 在这个项目里，Gleep 页面骨架和 MIUIX 内容控件该怎么分工。
5. 仓库里已经有哪些页面样例可以直接参考。

这不是 MIUIX 全量 API 手册，而是给当前仓库写页面时的落地总览。

## 1. 先定边界：什么保留 Gleep，什么交给 MIUIX

### 1.1 保留 Gleep 的页面骨架

这些属于项目自己的页面语言，通常不替换：

- 顶部渐进模糊
- `BackButton` 玻璃返回按钮
- 大标题 / 小标题滚动切换
- 页面级背景色与材质层
- 页面级卡片圆角语义（当前项目统一 29dp 左右）
- 页面转场和导航层级关系

参考文件：

- `app/src/main/java/com/xz/gleep/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`
- `docs/ui-design.md`
- `CLAUDE.md`

### 1.2 尽量交给 MIUIX 的内容控件

这些应优先回到 MIUIX 默认参数和默认 token：

- 输入框
- 按钮
- 小按钮 / 图标按钮
- 设置项行
- 内容卡
- 控件内文字样式
- 控件禁用态和状态色
- 局部 blur / popup / sheet / dialog 能力

原则只有一句：

- 页面像 Gleep，控件像 MIUIX。

### 1.3 当前仓库的硬约束

先看 3 个事实：

1. 当前 app 真正接入的 MIUIX 模块，以 `app/build.gradle.kts` 为准。
2. `settings.gradle.kts` 当前只 `include(":app")`，所以 `miuix-main/` 是源码参考区，不是当前 app 的编译输入。
3. 当前项目的页面壳层仍受项目规范约束：
   - 外层主圆角优先用 Capsule
   - 返回按钮底层材质必须优先用 Backdrop
   - 页面顶部模糊与大标题切换继续走现有 Gleep / Haze 方案

这意味着：

- 文档要广覆盖 MIUIX 组件能力。
- 但不能把 MIUIX 写成“接管整页页面骨架”的默认方案。

## 2. 当前仓库的 MIUIX 模块状态总表

| 模块 | 当前仓库状态 | 主要能力 | 在本项目的定位 | 是否可直接使用 |
| :-- | :-- | :-- | :-- | :-- |
| `top.yukonga.miuix.kmp:miuix-ui:0.9.0` | 已接入 | 基础控件、主题、overlay/window/layout、导航类基础组件 | 页面内容区主库 | 可以 |
| `top.yukonga.miuix.kmp:miuix-preference:0.9.0` | 已接入 | 设置项语义组件，如 `ArrowPreference`、`SwitchPreference` | 设置页和信息页条目行 | 可以 |
| `top.yukonga.miuix.kmp:miuix-blur:0.9.0` | 已接入 | `textureBlur`、`LayerBackdrop`、`BlurColors`、混色 blur | 局部材质层、局部玻璃块 | 可以 |
| `top.yukonga.miuix.kmp:miuix-shapes:0.9.0` | 已接入 | 平滑圆角实现，供 `miuixShape()` 等使用 | MIUIX 内部形状能力 | 可以 |
| `miuix-icons` | 已接入 | 扩展图标库，如 `MiuixIcons.Regular.Close/Ok` | 弹层头部确认 / 取消、补充型线性图标 | 可以 |
| `miuix-navigation3-ui` | 仅源码参考，未接入 | Navigation3 UI 组件 | 未来若单独采用该导航体系再评估 | 不可以，需先加依赖 |

补充：`miuix-ui` 会自动带上 `miuix-core`，但当前 app 没有单独声明 `miuix-core` 依赖。

## 3. 需求 → 推荐组件快速决策表

| 需求 | 优先组件 | 说明 |
| :-- | :-- | :-- |
| 标准设置跳转项 | `ArrowPreference` | 标题 + 摘要 + 箭头的默认首选 |
| 设置项开关 | `SwitchPreference` | 带标题/摘要的布尔设置，优先于手写 `Row + Switch` |
| 设置项勾选 | `CheckboxPreference` | 多选项或确认项的设置行封装 |
| 设置项单选 | `RadioButtonPreference` | 单选设置项，优先于裸 `RadioButton` |
| 普通布尔输入但不带标题摘要行 | `Switch` | 适合卡片内部的纯控件输入 |
| 普通单选控件 | `RadioButton` | 适合自定义布局里的基础单选 |
| 普通勾选控件 | `Checkbox` | 适合自定义布局里的基础勾选 |
| 填写 API Key / URL / 模型名 | `TextField` | 当前项目已验证，用于表单型设置页 |
| 页面内搜索 + 展开结果 | `SearchBar` | 搜索框和展开内容是一体语义 |
| 小范围枚举选择 | `Dropdown` | 简单选项展开，不必先上整页设置行 |
| 连续数值调节 | `Slider` | 如阈值、灵敏度、强度 |
| 步进数值选择 | `NumberPicker` | 数量、时间粒度、离散步进值 |
| 时间选择底部弹层 | `WindowBottomSheet + NumberPicker` | 当前项目已验证，适合时间选择这类独立滚轮交互 |
| 主操作 / 次操作 | `Button` | 主次按钮优先回到 MIUIX 默认体系 |
| 弱存在感补充操作 | `IconButton` | 输入框尾部动作、显隐、清空、切换 |
| 悬浮主操作 | `FloatingActionButton` | 页面内强调单一主操作 |
| 卡片承载 | `Card` / `Surface` | 普通内容卡优先用 `Card`，更基础的承载层可用 `Surface` |
| 组标题 | `SmallTitle` | 适合内容区内部的小节标题 |
| 分割内容段落 | `Divider` | 比手写细线更统一 |
| 页面内标签切换 | `TabRow` | 局部标签页，不是整页导航替代 |
| 页面内底部导航容器 | `NavigationBar` | 仅适合局部采用 MIUIX 导航语义时使用 |
| 页面内侧边导航容器 | `NavigationRail` | 大屏或分栏布局场景 |
| 临时消息反馈 | `Snackbar` | 操作反馈、轻量提示 |
| 加载反馈 | `ProgressIndicator` | 统一加载视觉 |
| 临时底部操作面板 | `OverlayBottomSheet` | 当前仓库未实际使用，属能力说明 |
| 依赖当前页面 Scaffold 的弹窗 | `OverlayDialog` | 当前仓库未实际使用，属能力说明 |
| 页面内列表弹出层 | `OverlayListPopup` | 当前仓库未实际使用，属能力说明 |
| 独立弹窗确认 | `WindowDialog` | 当前仓库未实际使用，属能力说明 |
| 独立底部弹层 | `WindowBottomSheet` | 当前项目已验证，适合独立时间/时长设置弹层 |
| 独立列表弹层 | `WindowListPopup` | 当前仓库未实际使用，属能力说明 |
| 局部材质 blur 卡片 | `textureBlur` + `LayerBackdrop` | 当前项目已验证，适合局部玻璃层 |

## 4. MIUIX 源码位置与能力地图

### 4.1 基础组件

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/`

这一层主要承载页面内容区里的基础交互与基础承载。

高频入口：

- `Button.kt`：主按钮、次按钮
- `TextField.kt`：输入框
- `Card.kt`：内容卡片
- `IconButton.kt`：轻量图标按钮
- `Switch.kt` / `Checkbox.kt` / `RadioButton.kt`：基础布尔与选择控件
- `Dropdown.kt`：枚举项选择
- `SearchBar.kt`：搜索框 + 展开结果区
- `Slider.kt`：连续数值调节
- `NumberPicker.kt`：步进数值选择
- `ProgressIndicator.kt`：加载反馈
- `Snackbar.kt`：轻提示
- `Surface.kt`：更基础的承载层
- `Divider.kt`：分隔线
- `SmallTitle.kt`：小节标题
- `TopAppBar.kt`：顶栏能力
- `TabRow.kt`：标签切换
- `NavigationBar.kt` / `NavigationRail.kt`：导航组件

扩展入口：

- `FloatingActionButton.kt`
- `FloatingToolbar.kt`
- `ListPopup.kt`
- `PullToRefresh.kt`
- `ScrollBar.kt`
- `Scaffold.kt`
- `ColorPalette.kt`
- `ColorPicker.kt`
- `Icon.kt`
- `Text.kt`
- `Component.kt`（基础排版能力）

### 4.9 动画能力入口

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/anim/`

MIUIX 提供了一套自定义缓动函数和 Spring 配置工具：

- `AccelerateEasing.kt`：二次方 ease-in（y=x²）
- `DecelerateEasing.kt`：反抛物线 ease-out（1-(1-x)²）
- `SinOutEasing.kt`：正弦 ease-out
- `MiuixEasing.kt`：`folmeSpring()` 函数，从 damping/response 参数创建 SpringSpec

这些缓动函数在 MIUIX 组件内部被广泛使用，但当前项目通常不需要直接调用它们。

### 4.2 设置 / 偏好项组件

路径：`miuix-main/miuix-preference/src/commonMain/kotlin/top/yukonga/miuix/kmp/preference/`

这一层不是“普通控件”，而是“设置页语义封装”。

高频入口：

- `ArrowPreference.kt`：标题 + 摘要 + 右箭头
- `SwitchPreference.kt`：带标题摘要的开关设置项
- `CheckboxPreference.kt`：带标题摘要的勾选设置项
- `RadioButtonPreference.kt`：带标题摘要的单选设置项

扩展入口：

- `OverlayDropdownPreference.kt`
- `OverlaySpinnerPreference.kt`
- `WindowDropdownPreference.kt`
- `WindowSpinnerPreference.kt`

它们的共同价值不是“能显示控件”，而是省掉一整套手写的设置项行排版和状态色处理。

### 4.3 覆盖层与弹层组件

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/overlay/`

- `OverlayDialog.kt`
- `OverlayBottomSheet.kt`
- `OverlayListPopup.kt`

这一层是 Scaffold-hosted overlay 组件，更像“页面内覆盖层”。

### 4.4 独立窗口级弹层组件

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/window/`

- `WindowDialog.kt`
- `WindowBottomSheet.kt`
- `WindowListPopup.kt`

这一层是独立窗口级弹层，更像“脱离普通页面内容流”的对话与选择能力。

### 4.5 弹层内容布局骨架

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/layout/`

- `DialogContentLayout.kt`
- `BottomSheetContentLayout.kt`
- `ListPopupLayout.kt`

这一层不一定直接成为你首选调用入口，但它说明 MIUIX 的 dialog / sheet / popup 背后本来就有一套内容布局骨架，不必自己再从零拼一层。

### 4.6 主题、文字与形状入口

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/`

最关键的入口：

- `MiuixTheme.kt`：主题入口
- `Colors.kt`：颜色 token 定义
- `TextStyles.kt`：文字样式定义
- `SmoothRounding.kt`：`miuixShape()`、`miuixCapsuleShape()`、`miuixUnevenShape()`

### 4.7 Blur 能力入口

当前 app 已接入 `miuix-blur`，实际可以关注：

- `rememberLayerBackdrop()`
- `Modifier.layerBackdrop(backdrop)`
- `textureBlur(...)`
- `LayerBackdrop`
- `BlurColors`
- `BlendColorEntry`
- `BlurBlendMode`

落地时最常见的调用链是：先用 `rememberLayerBackdrop()` 创建 backdrop，再用 `Modifier.layerBackdrop(backdrop)` 记录背景层，最后把这个 backdrop 交给 `textureBlur(...)`。

项目内证据：

- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/components/blend/ColorBlendToken.kt`

### 4.8 目录索引文档

可以先看：

- `docs/miuixreadme.md`
- `miuix-main/README.md`
- `miuix-main/CLAUDE.md`

它们适合先定位模块，再进具体组件源码。

## 5. MIUIX 动画系统

### 5.1 动画系统概览

MIUIX 的动画系统是基于 Compose Animation API 构建的，提供了：

- 自定义缓动函数（Easing）
- 统一的 Spring 物理参数配置
- 组件级动画模式（状态驱动、属性驱动、可见性动画）
- 交互反馈动画（按压缩放、旋转）
- 弹层与过渡动画

这套动画系统的核心价值不是"替换项目所有动画"，而是：

1. 让 MIUIX 组件内部的动画保持一致性
2. 提供可复用的动画参数和模式
3. 在需要时可以参考其动画实现

### 5.2 缓动函数与 Spring 配置

#### 5.2.1 自定义缓动函数

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/anim/`

MIUIX 提供了三个自定义缓动函数：

**AccelerateEasing**（加速缓动）

```kotlin
AccelerateEasing(factor = 1.0f)
```

- 实现：`y = x^(2*factor)`
- `factor = 1.0f` 时为标准二次方 ease-in（y=x²）
- 增大 factor 会加剧加速效果（启动更慢，结束更快）

**DecelerateEasing**（减速缓动）

```kotlin
DecelerateEasing(factor = 1.0f)
```

- 实现：`y = 1 - (1-x)^(2*factor)`
- `factor = 1.0f` 时为反抛物线 ease-out
- 增大 factor 会加剧减速效果（启动更快，结束更慢）
- 常用于弹层退出动画：`DecelerateEasing(1.5f)`

**SinOutEasing**（正弦缓动）

```kotlin
val SinOutEasing: Easing
```

- 实现：`sin(x * π/2)`
- 提供平滑的 ease-out 效果
- 常用于 Popup dim 层动画

#### 5.2.2 Spring 配置工具

**folmeSpring**

```kotlin
fun <T> folmeSpring(damping: Float, response: Float): SpringSpec<T>
```

从物理参数创建 SpringSpec：

- `damping`：阻尼比
  - `1.0` = 临界阻尼（无过冲）
  - `< 1.0` = 欠阻尼（有振荡）
  - `> 1.0` = 过阻尼
- `response`：响应时间（秒），值越小动画越快

内部实现：`stiffness = (2π / response)²`

使用示例（TopAppBar 小标题动画）：

```kotlin
// 显示动画：较慢的响应
folmeSpring(damping = 1.0f, response = 0.3f)

// 隐藏动画：更快的响应
folmeSpring(damping = 1.0f, response = 0.15f)
```

#### 5.2.3 常用 Spring 参数速查

| 场景 | dampingRatio | stiffness | 说明 |
| :-- | :-- | :-- | :-- |
| 按钮/开关 thumb | 0.7 | 987 | Switch thumb offset |
| 按钮/开关 scale | 0.6 | 987 | Switch thumb scale |
| Slider | 0.9 / 0.96 | 1755 / 322 | 不同滑动阶段 |
| 弹层（大屏） | 0.9 | 438.6 | Dialog fadeIn + scaleIn |
| 弹层（小屏） | 0.88 | 450 | Dialog slideIn |
| Snackbar | 0.88 | 450 | 进入动画 |
| 交互反馈（Sink） | 0.8 | 600 | 按压缩放 |
| 交互反馈（Tilt） | 0.6 | 400 | 按压旋转 |
| TopAppBar snap | - | 2500 | 滚动吸附 |

### 5.3 组件动画模式

MIUIX 组件使用三种主要动画模式：

#### 5.3.1 状态驱动动画（updateTransition）

适合多属性同步变化的复杂状态转换。

示例：Checkbox 的勾选动画

```kotlin
val transition = updateTransition(state, label = "CheckboxTransition")

val backgroundColor = transition.animateColor(
    transitionSpec = { tween(300, FastOutSlowInEasing) },
    label = "BackgroundColor"
) { /* ... */ }

val checkAlpha = transition.animateFloat(
    transitionSpec = { tween(10) },
    label = "CheckAlpha"
) { if (it != ToggleableState.Off) 1f else 0f }
```

特点：
- 多个动画属性共享同一个 transition 状态
- 每个属性可以有独立的 transitionSpec
- 适合需要精确控制多个属性时序的场景

#### 5.3.2 属性驱动动画（animateXAsState）

适合单一属性的简单动画。

示例：Switch thumb 位置动画

```kotlin
val thumbOffset by animateDpAsState(
    targetValue = if (checked) maxOffset else 0.dp,
    animationSpec = spring(dampingRatio = 0.7f, stiffness = 987f)
)
```

特点：
- 简洁直观
- 适合单一属性变化
- 自动处理目标值变化

#### 5.3.3 可见性动画（AnimatedVisibility）

适合元素的显示/隐藏动画。

示例：SearchBar 清除按钮

```kotlin
AnimatedVisibility(
    visible = query.isNotEmpty(),
    enter = fadeIn(),
    exit = fadeOut()
) {
    Icon(/* 清除图标 */)
}
```

示例：Snackbar 进入/退出

```kotlin
AnimatedVisibility(
    visibleState = visibleState,
    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut() + shrinkVertically()
) {
    /* Snackbar 内容 */
}
```

特点：
- 支持组合多个 enter/exit transition
- 自动处理布局变化
- 适合弹层、提示、展开/收起等场景

### 5.4 交互反馈动画

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/PressFeedback.kt`

MIUIX 提供了两种按压反馈动画：

#### 5.4.1 SinkFeedback（下沉反馈）

按压时组件缩小，释放时恢复。

```kotlin
@Immutable
data class SinkFeedback(
    val sinkAmount: Float = 0.94f,  // 缩放到 94%
    val animationSpec: AnimationSpec<Float> = spring(0.8f, 600f)
) : IndicationNodeFactory
```

使用场景：
- 按钮按压反馈
- 卡片点击反馈
- 大部分可点击元素

#### 5.4.2 TiltFeedback（倾斜反馈）

按压时组件根据触摸位置旋转，释放时恢复。

```kotlin
@Immutable
data class TiltFeedback(
    val tiltAmount: Float = 8f,  // 旋转角度
    val animationSpec: AnimationSpec<Float> = spring(0.6f, 400f)
) : IndicationNodeFactory
```

特点：
- 根据触摸位置计算旋转方向
- 自动设置 transformOrigin
- 提供更强的空间感

使用场景：
- 需要更强视觉反馈的按钮
- 卡片式交互元素

### 5.5 弹层与过渡动画

#### 5.5.1 Dialog 动画

路径：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/utils/MiuixPopupUtils.kt`

**大屏设备（≥840dp 宽 且 ≥480dp 高）**

进入动画：
```kotlin
fadeIn(spring(dampingRatio = 0.9f, stiffness = 438.6f)) +
scaleIn(initialScale = 0.8f, spring(dampingRatio = 0.9f, stiffness = 438.6f))
```

退出动画：
```kotlin
fadeOut(tween(200, DecelerateEasing(1.5f))) +
scaleOut(targetScale = 0.8f, tween(200, DecelerateEasing(1.5f)))
```

**小屏设备**

进入动画：
```kotlin
slideInVertically(
    initialOffsetY = { it },
    animationSpec = spring(dampingRatio = 0.88f, stiffness = 450f)
)
```

退出动画：
```kotlin
slideOutVertically(
    targetOffsetY = { it },
    animationSpec = tween(200, DecelerateEasing(1.5f))
)
```

**Dim 层动画**

进入：`fadeIn(tween(300, DecelerateEasing(1.5f)))`
退出：`fadeOut(tween(250, DecelerateEasing(1.5f)))`

#### 5.5.2 Popup 动画

进入：`fadeIn(tween(200))`
退出：`fadeOut(tween(150))`

Dim 层：
- 进入：`fadeIn(tween(300, SinOutEasing))`
- 退出：`fadeOut(tween(150, SinOutEasing))`

#### 5.5.3 SearchBar 展开动画

清除按钮：
```kotlin
AnimatedVisibility(
    visible = query.isNotEmpty(),
    enter = fadeIn(),
    exit = fadeOut()
)
```

外部动作按钮：
```kotlin
AnimatedVisibility(
    visible = expanded,
    enter = expandHorizontally() + slideInHorizontally(initialOffsetX = { it }),
    exit = shrinkHorizontally() + slideOutHorizontally(targetOffsetX = { it })
)
```

#### 5.5.4 TopAppBar 滚动动画

小标题显示/隐藏：

```kotlin
// 显示动画（当滚动到阈值）
val showSpec = folmeSpring<Float>(damping = 1.0f, response = 0.3f)
launch { smallTitleAlpha.animateTo(1f, showSpec) }
launch { smallTitleTranslationY.animateTo(0f, showSpec) }

// 隐藏动画（当滚动回顶部）
val hideSpec = folmeSpring<Float>(damping = 1.0f, response = 0.15f)
launch { smallTitleAlpha.animateTo(0f, hideSpec) }
launch { smallTitleTranslationY.animateTo(20f, hideSpec) }
```

大标题 alpha：
```kotlin
val largeTitleAlpha = 1f - (abs(heightOffset) / expandedHeightPx * 3).coerceIn(0f, 1f)
```

颜色过渡：
```kotlin
val animatedTitleColor by animateColorAsState(
    targetValue = titleColor,
    animationSpec = tween(durationMillis = 50)
)
```

### 5.6 在当前项目中的应用建议

#### 5.6.1 什么时候参考 MIUIX 动画

适合参考的场景：

1. **使用 MIUIX 组件时**：组件内部动画已经配置好，无需额外处理
2. **需要类似的交互反馈**：可以参考 SinkFeedback/TiltFeedback 的参数
3. **弹层动画不确定**：可以参考 Dialog/Popup 的动画组合方式
4. **Spring 参数调优**：可以参考常用场景的 dampingRatio/stiffness 值

#### 5.6.2 什么时候不要照搬 MIUIX 动画

不适合直接替换的场景：

1. **页面转场动画**：当前项目有自己的导航转场规则
2. **页面级滚动动画**：Gleep 的大标题切换有自己的实现
3. **特定业务动画**：如睡眠动物动画、提醒层级动画等
4. **已有稳定视觉锚点**：如果项目某个动画已经成为用户认知的一部分

#### 5.6.3 推荐的参考方式

**场景 1：自定义按钮需要按压反馈**

不要：直接复制 SinkFeedback 源码
推荐：参考其 spring 参数（0.8f, 600f）和缩放比例（0.94f）

**场景 2：自定义弹层需要动画**

不要：完全照搬 Dialog 动画逻辑
推荐：
- 参考大屏/小屏的判断逻辑（840dp × 480dp）
- 参考 enter/exit transition 的组合方式
- 参考 dim 层的独立动画处理

**场景 3：需要平滑的 ease-out 效果**

不要：引入整个 MIUIX anim 模块
推荐：
- 简单场景直接用 Compose 内置的 `FastOutSlowInEasing`
- 需要更强减速效果时，可以参考 `DecelerateEasing(1.5f)` 的实现自己写一个

**场景 4：调试 Spring 动画参数**

推荐流程：
1. 先从常用参数表中找相似场景
2. 在此基础上微调 dampingRatio（控制过冲）
3. 再调整 stiffness（控制速度）
4. 记录最终参数，形成项目自己的动画规范

#### 5.6.4 动画性能注意事项

MIUIX 动画系统的性能考虑：

1. **LaunchedEffect 键值**：只包含实际读取的值，避免不必要的重启
2. **remember 缓存**：动画 spec 通常用 `remember` 缓存
3. **Animatable vs animateXAsState**：
   - 需要手动控制时用 `Animatable`
   - 简单属性跟随用 `animateXAsState`
4. **updateTransition**：多属性同步变化时比多个独立动画更高效

当前项目建议：
- 继续使用项目现有的动画性能优化策略
- 只在遇到性能问题时才参考 MIUIX 的实现细节

## 6. 主题入口怎么接到当前项目里

### 6.1 入口

MIUIX 的局部主题入口是：

```kotlin
MiuixTheme(colors = miuixColors) {
    // content
}
```

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/MiuixTheme.kt`

它的职责不是重画页面骨架，而是给里面的 MIUIX 控件提供默认颜色和文字样式。

### 6.2 在这个项目里怎么包

推荐做法不是全局重建一套主题，而是在页面内容区做局部映射：

```kotlin
val miuixColors = MiuixTheme.colorScheme.copy(
    background = themeColors.bgPage,
    onBackground = themeColors.txtPrimary,
    primary = GleepPrimary,
    onPrimary = Color.White,
    secondaryVariant = themeColors.bgCard,
    onSecondaryVariant = themeColors.txtPrimary,
    surfaceContainer = themeColors.bgCard,
    onSurfaceContainer = themeColors.txtPrimary,
    onSurfaceVariantSummary = themeColors.txtSecondary,
    onSurfaceVariantActions = themeColors.txtSecondary,
)
```

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

这个映射的核心意思是：

- 页面背景、卡片背景、主色仍由项目控制。
- 具体控件怎么取色，交给 MIUIX 默认 token 链路。

### 6.3 这个项目里最常用的 token 理解

页面层：

- `background / onBackground`：页面底色与主文本色
- `onSurface`：独立 `WindowBottomSheet` / `WindowDialog` 这类弹层标题文字色

内容卡：

- `surfaceContainer / onSurfaceContainer`：内容卡背景与主文字

次操作按钮：

- `secondaryVariant / onSecondaryVariant`
- `disabledSecondaryVariant / disabledOnSecondaryVariant`

主操作按钮：

- `primary / onPrimary`
- `disabledPrimaryButton / disabledOnPrimaryButton`

输入框：

- `secondaryContainer / onSecondaryContainer`
- 聚焦边框通常跟 `primary`

次级说明文字：

- `onSurfaceVariantSummary`
- `onSurfaceVariantActions`

结果状态：

- 失败优先：`errorContainer / onErrorContainer`
- 成功优先先尝试：`primaryContainer / onPrimaryContainer`
- 如果业务上已有稳定视觉锚点，可以单点保留项目自己的成功态视觉

### 6.4 判断规则

如果你发现：

- 输入框颜色不对
- 按钮禁用态不对
- 卡片里的文字层级不对
- preference 行里的说明文字不对

先检查：

- `MiuixTheme(colors = ...)` 映射是不是缺 token 了

不要第一反应就给单个组件塞：

- `backgroundColor = ...`
- `labelColor = ...`
- `borderColor = ...`
- `textStyle = ...`
- `fontSize = ...sp`

## 7. 当前项目最常用的核心组件速查

### 7.1 Button

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/Button.kt`

职责：

- 承载主操作、次操作按钮

默认尺寸：

- `MinWidth = 58.dp`
- `MinHeight = 40.dp`
- `CornerRadius = 16.dp`

默认颜色来源：

#### 次按钮

`ButtonDefaults.buttonColors()` 默认取：

- 背景：`MiuixTheme.colorScheme.secondaryVariant`
- 禁用背景：`disabledSecondaryVariant`
- 文字：`onSecondaryVariant`
- 禁用文字：`disabledOnSecondaryVariant`

#### 主按钮

`ButtonDefaults.buttonColorsPrimary()` 默认取：

- 背景：`primary`
- 禁用背景：`disabledPrimaryButton`
- 文字：`onPrimary`
- 禁用文字：`disabledOnPrimaryButton`

项目里的用法建议：

- 页面只决定主次关系。
- 不要再手写按钮高度、字号、白字颜色。
- 按钮文案优先直接用 `MiuixTheme.textStyles.button`。

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

### 7.2 TextField

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/TextField.kt`

职责：

- 文本输入
- 支持 `label`、前后缀 slot、单行、多行、密码态

默认外观来源：

- 背景：`secondaryContainer`
- Label：`onSecondaryContainer`
- 边框：`primary`
- 文本样式：`MiuixTheme.textStyles.main`

默认尺寸语义：

- `CornerRadius = 16.dp`
- `InsideMargin = DpSize(16.dp, 16.dp)`

项目里的用法建议：

- 只传业务必要参数：`value`、`onValueChange`、`label`、`keyboardOptions`、`visualTransformation`、`trailingIcon`、`singleLine`
- 不要优先在单个 `TextField` 上覆写 `backgroundColor`、`labelColor`、`borderColor`、`textStyle`
- 如果页面主题不对，先调局部 `MiuixTheme.colorScheme.copy(...)`

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

### 7.3 Card

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/Card.kt`

职责：

- 承载一组相关内容
- 也可以作为可点击卡片

默认颜色来源：

- 背景：`surfaceContainer`
- 内容：`onSurfaceContainer`

默认尺寸：

- `CornerRadius = 16.dp`
- `InsideMargin = PaddingValues(0.dp)`

项目里的用法建议：

- 如果是“内容卡”语义，优先直接用 `MiuixCard`
- 如果页面外层还要叠 blur / haze / 自定义材质，允许保留项目自己的容器，再把 MIUIX 组件放进去
- 结果提示块也优先先看 `Card + token` 能不能解决，不够再做单点特化

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

### 7.4 IconButton

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/IconButton.kt`

职责：

- 轻量、补充型操作

默认尺寸：

- `MinWidth = 40.dp`
- `MinHeight = 40.dp`
- `CornerRadius = 40.dp`

项目里的用法建议：

- 适合放在输入框尾部做显隐、清空、切换这类动作
- 如果原本是个很突兀的文字小按钮，优先考虑换成 `IconButton`
- 这类按钮的目标是“弱存在感但仍好点”，不是抢主操作层级

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

### 7.5 ArrowPreference

源码：`miuix-main/miuix-preference/src/commonMain/kotlin/top/yukonga/miuix/kmp/preference/ArrowPreference.kt`

职责：

- 设置页标准行组件
- 自带标题、摘要、尾箭头、点击行为

默认箭头颜色来源：

- `onSurfaceVariantActions`
- 禁用态：`disabledOnSecondaryVariant`

项目里的用法建议：

- 列表型设置页优先用它，不要自己手写 `Row + Text + Chevron`
- 只在标题色、摘要色上做轻量映射，保持与项目页面文字层级一致
- 如果右侧还要放补充文案，可以走 `endActions`

参考文件：

- `app/src/main/java/com/xz/gleep/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`

### 7.6 WindowBottomSheet

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/window/WindowBottomSheet.kt`

职责：

- 承载独立窗口级底部弹层
- 适合时间选择、时长调节、确认型底部操作面板

当前项目已验证的组合：

- `WindowBottomSheet + NumberPicker`：时间选择
- `WindowBottomSheet + Slider`：睡眠时长调节
- `WindowBottomSheet + MiuixIcons.Regular.Close/Ok + MiuixIconButton`：头部取消 / 确认动作

项目里的用法建议：

- 当前页面骨架仍是 Gleep 时，优先把它当独立弹层使用，不要为了接弹层去改整页宿主结构
- 时间选择优先用双 `NumberPicker` 组合 24 小时制小时 / 分钟，不必继续依赖 Material3 `TimePicker`
- 深色下如果标题颜色不对，先检查局部 `MiuixTheme(colors = ...)` 是否补了 `onSurface`
- 弹层背景优先用 `background`，不要直接复用半透明卡片色做整块底板

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/BedtimeSettingScreen.kt`

### 7.7 TextStyles

源码：`miuix-main/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/TextStyles.kt`

当前最常用的几个语义样式：

- `main = 17.sp`
- `body1 = 16.sp`
- `body2 = 14.sp`
- `button = 17.sp`
- `headline2 = 16.sp`
- `title1 = 32.sp`
- `title2 = 24.sp`
- `title3 = 20.sp`

项目里的用法建议：

- 输入框文本优先跟 `main`
- 副说明文字优先跟 `body2`
- 卡片标题 / 字段标题优先跟 `headline2`
- 按钮文案优先跟 `button`
- 页面大标题仍按项目自己的标题体系处理，不强行替换成 MIUIX 标题样式

## 8. 按场景分组的组件复用地图

## 8.1 输入与表单

适合场景：

- API 设置
- 账号设置
- 参数填写页
- 卡片内局部输入

核心组件：

- `TextField`：标准输入首选
- `Switch`：卡片内部的纯布尔控件
- `Checkbox`：卡片内部勾选
- `RadioButton`：卡片内部单选
- `Dropdown`：较轻量的枚举选择

扩展组件：

- `SearchBar`：搜索输入 + 展开结果区
- `Slider`：连续值调节
- `NumberPicker`：步进值选择

当前项目优先级：

- 高：`TextField`
- 中：`Switch`、`Dropdown`
- 低到中：`SearchBar`、`Slider`、`NumberPicker`

注意事项：

- 带标题和摘要的设置行，不要先上裸 `Switch` / `RadioButton`，优先看 preference 家族。
- 颜色、边框、禁用态先调主题 token，不先改单控件。
- 需要输入框尾部动作时，优先配 `IconButton`。
- 需要时间输入时，优先判断是不是更适合走 `WindowBottomSheet + NumberPicker`，而不是把时间编辑硬塞回普通输入框。

已验证样例：

- `app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/BedtimeSettingScreen.kt`

## 8.2 操作与反馈

适合场景：

- 表单提交
- 测试连接
- 辅助动作
- 加载过程
- 轻量提示

核心组件：

- `Button`：主次操作按钮
- `IconButton`：补充型动作
- `ProgressIndicator`：加载反馈
- `Snackbar`：轻量提示

扩展组件：

- `FloatingActionButton`
- `FloatingToolbar`

当前项目优先级：

- 高：`Button`、`IconButton`
- 中：`ProgressIndicator`
- 中到低：`Snackbar`、`FloatingActionButton`

注意事项：

- 主次关系优先交给 `buttonColors()` 和 `buttonColorsPrimary()`。
- 小动作优先降级为图标按钮，不要做抢层级的重文字小按钮。
- 当前仓库在 `AiSettingsScreen.kt` 里加载菊花仍用了 Material3 的 `CircularProgressIndicator`，这不影响你知道 MIUIX 自身也有 `ProgressIndicator` 能力。
- 弹层头部的取消 / 确认动作，如果只是弱操作和确认操作组合，优先考虑 `MiuixIconButton + MiuixIcons.Regular.Close/Ok`。

已验证样例：

- `app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/BedtimeSettingScreen.kt`

## 8.3 信息承载与导航元素

适合场景：

- 内容卡
- 小节标题
- 内容分组
- 局部标签切换
- 局部导航区域

核心组件：

- `Card`
- `Surface`
- `Divider`
- `SmallTitle`

扩展组件：

- `TopAppBar`
- `TabRow`
- `NavigationBar`
- `NavigationRail`
- `ListPopup`
- `Scaffold`

当前项目优先级：

- 高：`Card`
- 中：`Surface`、`Divider`、`SmallTitle`
- 低到中：`TabRow`
- 低：`TopAppBar`、`NavigationBar`、`NavigationRail`

注意事项：

- 这些组件说明 MIUIX 有自己的页面内导航与栏位能力。
- 但当前项目默认页面骨架不是它们，尤其不要把 `TopAppBar` 写成当前项目的默认二级页顶栏方案。
- `NavigationBar` / `NavigationRail` 只适合未来某些局部区域或新的子系统，不是对现有 Gleep 导航壳的直接替换。

已验证样例：

- `app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`（`Card`）
- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`（材质容器 + preference 组合）

## 8.4 设置页语义组件

适合场景：

- 设置首页
- 多分组设置页
- 列表型详情页
- 信息展示页中的跳转和说明条目

核心组件：

- `ArrowPreference`
- `SwitchPreference`
- `CheckboxPreference`
- `RadioButtonPreference`

扩展组件：

- `OverlayDropdownPreference`
- `OverlaySpinnerPreference`
- `WindowDropdownPreference`
- `WindowSpinnerPreference`

当前项目优先级：

- 高：`ArrowPreference`
- 中到高：`SwitchPreference`、`RadioButtonPreference`
- 中：`CheckboxPreference`
- 中到低：四个 dropdown / spinner preference

注意事项：

- 只要你的需求本质上还是“设置项行”，就先找 preference 家族，不要先手写 `Row + Text + Switch/Chevron/Radio`。
- 当前项目已经验证了 `BasicComponentDefaults.titleColor()` 和 `summaryColor()` 这种轻量映射方式。
- `endActions` 很适合右侧补充短文案、版本号、状态值。

已验证样例：

- `app/src/main/java/com/xz/gleep/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`

## 8.5 覆盖层与弹层

适合场景：

- 临时确认
- 底部操作面板
- 局部列表弹出
- 未来可能的页内浮层交互

核心组件：

- `OverlayDialog`
- `OverlayBottomSheet`
- `OverlayListPopup`
- `WindowDialog`
- `WindowBottomSheet`
- `WindowListPopup`

配套布局骨架：

- `DialogContentLayout`
- `BottomSheetContentLayout`
- `ListPopupLayout`

当前项目优先级：

- 中：`WindowBottomSheet`
- 其余当前仍以“能力边界说明”为主

注意事项：

- `overlay` 族更偏页面内覆盖层语义。
- `window` 族更偏独立弹层语义。
- 当前项目的二级页主结构仍以 Gleep 页面骨架为主，这一组组件不是用来替换整页骨架的。
- 时间选择这类不依赖页面宿主结构的交互，优先考虑 `WindowBottomSheet`。
- 当前项目已验证：`WindowBottomSheet + 双 NumberPicker` 适合时间设置，`WindowBottomSheet + Slider` 适合时长设置。

当前仓库状态：

- 已验证页面样例：`app/src/main/java/com/xz/gleep/ui/settings/BedtimeSettingScreen.kt`
- 其它 overlay / window 组件当前仍主要以源码参考为主

## 8.6 视觉与形状能力

适合场景：

- 局部玻璃材质
- blur 卡片
- 混色材质层
- MIUIX 内部控件形状能力

核心组件与能力：

- `textureBlur`
- `LayerBackdrop`
- `BlurColors`
- `BlendColorEntry`
- `BlurBlendMode`

形状入口：

- `miuixShape()`
- `miuixCapsuleShape()`
- `miuixUnevenShape()`

当前项目优先级：

- 高：`textureBlur`、`LayerBackdrop`
- 中：`BlurColors`、`BlendColorEntry`
- 中到低：`miuixShape()` 系列

注意事项：

- MIUIX blur 适合做局部材质层，不要把文档写成“全页到处都该上 blur”。
- 当前项目外层容器圆角语义仍优先由 Capsule 管。
- `miuixShape()` 系列更适合说明 MIUIX 组件内部形状能力和库默认形状机制，不是为了替代项目所有外层 Capsule 容器。
- `SmoothRounding.kt` 的本质是：平滑圆角开关打开时用 `miuix-shapes`，关闭时退回普通 shape。

已验证样例：

- `app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`
- `app/src/main/java/com/xz/gleep/ui/components/blend/ColorBlendToken.kt`


## 9. 当前项目里推荐复用的三种页面范式

## 9.1 列表型设置页

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/SettingsScreen.kt`

特点：

- 页面骨架是 Gleep 自己的
- 内容区按组展示
- 每组内部主要使用 `ArrowPreference`

组件映射：

- 组容器：项目自己的 Capsule 圆角 + 背景
- 组内条目：`ArrowPreference`
- 标题 / 摘要颜色：`BasicComponentDefaults.titleColor()` / `summaryColor()`
- 未来扩展：`SwitchPreference`、`CheckboxPreference`、`RadioButtonPreference`

适合：

- 设置首页
- 多入口分发页
- 条目式二级页

## 9.2 表单型设置页

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AiSettingsScreen.kt`

特点：

- 页面骨架仍是 Gleep 二级页
- 内容区主要由 `MiuixCard + MiuixTextField + MiuixButton + MiuixIconButton` 组成
- 通过局部 `MiuixTheme` 把页面背景和主色映射进 MIUIX token

组件映射：

- 外层骨架：Gleep 标题、返回按钮、haze
- 内容卡：`MiuixCard`
- 文本输入：`MiuixTextField`
- 小动作：`MiuixIconButton`
- 主次操作：`MiuixButton`
- 状态提示：`Card + token` 或必要时保留业务视觉锚点

适合：

- 账号设置
- API 设置
- 各种填写型二级页

## 9.3 信息展示型页面

参考文件：`app/src/main/java/com/xz/gleep/ui/settings/AboutScreen.kt`

特点：

- 页面视觉材质更重
- 内容区可以保留 blur / texture / 自定义卡片承载层
- 卡片内部仍然优先用 MIUIX preference 组件和 text token

组件映射：

- 外层材质：项目自己的背景 + `textureBlur`
- 条目行：`ArrowPreference`
- 右侧补充信息：`endActions`
- 文本层级：`MiuixTheme.textStyles` 与颜色 token

适合：

- 关于页
- 说明页
- 以展示和跳转为主的二级页

## 10. 未接入但可参考的能力

### 10.1 `miuix-icons`

它是什么：

- MIUIX 的扩展图标库，补充 `miuix-ui` 自带基础图标之外的图标资源。

适合场景：

- 当前项目未来出现成体系的 MIUI 风格图标需求
- Material Icons 不够用，且希望统一到 MIUIX 图标语义

为什么现在不写成默认方案：

- 当前 `app/build.gradle.kts` 没有接入它。
- 所以现在只能把它写成“本地源码可参考的可选模块”，不能写成“当前 app 可直接使用”。

### 10.2 `miuix-navigation3-ui`

它是什么：

- 独立的 Navigation3 UI 组件模块。

适合场景：

- 未来若有新的导航子系统，且明确决定采用这一套导航语义

为什么现在不写成默认方案：

- 当前 `app/build.gradle.kts` 没有接入它。
- 当前项目页面骨架和导航切换也不是基于它构建的。
- 所以它只能作为能力边界和未来可选项，不是当前页面复用默认答案。

## 11. 使用边界与反模式

不推荐做法：

- 把所有页面外壳都改成 MIUIX 自带页面容器
- 把未接入模块写成当前 app 可直接使用
- 为了贴近库默认而破坏项目既有 Capsule / Backdrop / Haze 规则
- 看到一个控件就逐个硬覆写颜色，绕过 theme token 链路
- 明明是设置项行，却手写 `Row + Text + Switch/Chevron/Radio`
- 把 `TopAppBar`、`NavigationBar`、`NavigationRail` 写成当前项目默认页面骨架
- 把 `miuixShape()` 写成对项目所有外层圆角容器的替代方案
- 把 `miuix-main/` 里的源码参考误写成当前 app 的真实运行状态

## 12. 复写其他页面时的检查清单

开始前先问 6 个问题：

1. 这个页面的骨架是不是已经有成熟 Gleep 范式。
2. 内容区属于列表型、表单型，还是信息展示型。
3. 这是基础控件问题，还是设置项语义问题。
4. 颜色问题能不能通过局部 `MiuixTheme` 解决。
5. 当前需求需要的是页内覆盖层，还是独立窗口级弹层。
6. 当前用到的能力是否已经接入 app，而不是只存在于 `miuix-main/` 源码里。

落地时逐项检查：

- 是否保留了项目统一的顶部骨架
- 是否优先用了 `ArrowPreference` / `SwitchPreference` / `TextField` / `Button` / `Card` / `IconButton`
- 是否减少了控件级手动颜色覆写
- 是否减少了字号和尺寸硬编码
- 是否让禁用态、焦点态、主次层级回到了 MIUIX token 链路
- 是否仍保留了项目明确要求的页面圆角和背景语义
- 是否把未接入模块和已接入模块区分清楚

如果以上七项里有四项以上是否定，说明这次改造大概率还是“套了 MIUIX 壳”，还没真正回到 MIUIX 体系。
