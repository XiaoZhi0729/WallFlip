# MIUIX 完整使用文档

本文档整合了 MIUIX 库的全部文档内容，包括：仓库总览、页面复用指南、动画系统、深层能力。

---

## 目录

1. [仓库总览](#1-仓库总览)
2. [模块接入状态](#2-模块接入状态)
3. [Gleep 与 MIUIX 的分工边界](#3-gleep-与-miuix-的分工边界)
4. [主题系统](#4-主题系统)
5. [基础组件详解](#5-基础组件详解)
6. [设置与偏好组件](#6-设置与偏好组件)
7. [弹层系统](#7-弹层系统)
8. [动画系统](#8-动画系统)
9. [交互反馈系统](#9-交互反馈系统)
10. [下拉刷新](#10-下拉刷新)
11. [数字选择器与颜色选择器](#11-数字选择器与颜色选择器)
12. [弹簧物理引擎与过度滚动](#12-弹簧物理引擎与过度滚动)
13. [Scaffold 页面骨架](#13-scaffold-页面骨架)
14. [搜索栏、标签页、滚动条、浮动工具栏](#14-搜索栏标签页滚动条浮动工具栏)
15. [颜色空间与形状系统](#15-颜色空间与形状系统)
16. [Blur 能力](#16-blur-能力)
17. [平台适配与图标体系](#17-平台适配与图标体系)
18. [页面范式与场景决策](#18-页面范式与场景决策)
19. [项目使用优先级](#19-项目使用优先级)
20. [边界与反模式](#20-边界与反模式)

---

## 1. 仓库总览

### 1.1 什么是 MIUIX

MIUIX (`top.yukonga.miuix.kmp`) 是一个 Compose Multiplatform UI 组件库，目标平台为 Android、iOS、Desktop (JVM)、macOS、Web (Wasm/JS)。它提供 MIUI 风格组件，包括平滑圆角、Material You (Monet) 动态取色、弹簧弹性滚动物理效果，以及分层弹窗/对话框系统。

### 1.2 仓库目录结构

```
miuix-main/
├── miuix-core/            核心工具：图标基类、平台工具（platform()、getRoundedCorner() 等）
├── miuix-ui/              主 UI 库：基础组件、主题、颜色、动画、overlay/window/layout、工具
├── miuix-preference/      设置组件：SwitchPreference、CheckboxPreference 等
├── miuix-blur/            模糊效果：textureBlur、LayerBackdrop、BlurColors（Android minSdk=31）
├── miuix-icons/           扩展图标库：约 110 个 ImageVector 图标
├── miuix-shapes/          平滑圆角形状：G2 连续性圆角实现
├── miuix-navigation3-ui/  独立导航框架：无 miuix 依赖
├── example/               示例应用：Android、Desktop、iOS、macOS、Web
├── baselineprofile/       Android 基准配置文件生成
├── docs/                  VitePress 文档站点
├── build-plugins/         自定义 Gradle 插件
└── gradle/                版本目录和 wrapper
```

### 1.3 组件源码布局

```
miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/
├── basic/        基础组件：Button、Switch、TextField、Surface、Card、
│                 PullToRefresh、NumberPicker、ColorPicker、SearchBar、
│                 ScrollBar、Slider、TabRow、Scaffold 等
├── overlay/      Scaffold 托管的 overlay 组件：OverlayDialog、OverlayBottomSheet 等
├── window/       平台窗口组件：WindowDialog、WindowBottomSheet 等
├── layout/       共享布局组件：DialogContentLayout、BottomSheetContentLayout 等
├── theme/        主题：MiuixTheme、Colors（61 色槽）、TextStyles（14 样槽）、
│                 ThemeController、SmoothRounding、DynamicColors
├── color/        颜色工具：OkLab、OkLch、Hsv、OkHsv 色彩空间及转换
├── anim/         动画工具：AccelerateEasing、DecelerateEasing、SinOutEasing、folmeSpring()
├── utils/        通用工具：MiuixPopupUtils、PressFeedback、SpringEngine、Overscroll 等
├── icon/         内置基础图标：ArrowRight、Check、Search 等
└── interfaces/   HoldDownInteraction、ExperimentalScrollBarApi
```

### 1.4 平台源集

```
commonMain
├── androidMain
└── skikoMain（Skiko 渲染 — 所有非 Android 目标）
    ├── darwinMain（iOS + macOS）
    │   ├── iosMain
    │   └── macosMain
    ├── desktopMain（JVM）
    └── webMain
        ├── wasmJsMain
        └── jsMain
```

99% 的 UI 逻辑在 `commonMain` 中。仅对真正平台特定的代码使用平台源集。

### 1.5 代码规范

**参数顺序**（每个 Composable 函数）：
1. 必需参数（回调函数优先）
2. `modifier: Modifier = Modifier`
3. 布尔标志（如 `enabled: Boolean = true`）
4. 可视化参数（带 `Defaults` 的默认值）
5. 内容 lambda（始终最后）

**关键模式**：
- `rememberUpdatedState`：用于回调函数，在 `LaunchedEffect`/`DisposableEffect` 和 Modifier 工厂捕获的 lambda 中稳定引用
- `remember` 配合键：用于派生值
- `@NonRestartableComposable`：用于完全委托给其他 composable 的薄包装器
- `@Immutable`：用于颜色/样式数据类
- **形状**：使用 `miuixShape()`、`miuixCapsuleShape()`、`miuixUnevenShape()`——这些会根据 `MiuixTheme.smoothRounding` 自动选择平滑形状或标准形状。不要在组件中直接使用 `RoundedCornerShape`/`CircleShape`
- **主题颜色**：始终使用 `MiuixTheme.colorScheme.*`，永远不要硬编码颜色
- **文本样式**：始终使用 `MiuixTheme.textStyles.*`

**关键约束**：`BasicComponent` 使用自定义 `Layout` 和加权分配算法（2:5:3）。不要用 `Row + weight(1f)` 替换它——这会导致文本渲染为单个垂直字符的灾难性布局破坏。

**格式化**：使用 Spotless + ktlint 1.8.0。每次提交前运行 `./gradlew spotlessApply`。

---

## 2. 模块接入状态

| 模块 | 当前状态 | 主要能力 | 是否可直接使用 |
|------|---------|---------|--------------|
| `miuix-ui:0.9.0` | 已接入 | 基础控件、主题、overlay/window/layout、导航组件 | 是 |
| `miuix-preference:0.9.0` | 已接入 | 设置语义组件（ArrowPreference、SwitchPreference 等） | 是 |
| `miuix-blur:0.9.0` | 已接入 | textureBlur、LayerBackdrop、BlurColors、混色模糊 | 是 |
| `miuix-shapes:0.9.0` | 已接入 | 平滑圆角实现 | 是 |
| `miuix-icons` | 已接入 | 扩展图标库 | 是 |
| `miuix-navigation3-ui` | 仅源码参考 | Navigation3 UI 组件 | 否（需先加依赖） |

注意：`miuix-ui` 会自动引入 `miuix-core`，当前 app 未单独声明 `miuix-core` 依赖。

---

## 3. Gleep 与 MIUIX 的分工边界

原则：**页面像 Gleep，控件像 MIUIX。**

### 3.1 保留 Gleep 的页面骨架（不替换）

- 顶部渐进模糊
- `BackButton` 玻璃返回按钮
- 大标题 / 小标题滚动切换
- 页面级背景色与材质层
- 页面级卡片圆角语义（约 29dp）
- 页面转场和导航层级关系

### 3.2 交给 MIUIX 的内容控件

- 输入框（TextField）
- 按钮（Button、IconButton）
- 设置项行（preference 家族）
- 内容卡（Card、Surface）
- 控件内文字样式
- 控件禁用态和状态色
- 局部 blur / popup / sheet / dialog 能力

### 3.3 硬约束

- 外层主圆角优先用 Capsule
- 返回按钮材质优先用 Backdrop
- 页面顶部模糊与大标题切换继续走 Gleep / Haze 方案
- 不能把 MIUIX 写成"接管整页页面骨架"的默认方案

---

## 4. 主题系统

### 4.1 MiuixTheme 入口

```kotlin
MiuixTheme(colors = miuixColors) {
    // 内容
}
```

源码：`theme/MiuixTheme.kt`。职责是给 MIUIX 控件提供默认颜色和文字样式，不是重画页面骨架。

### 4.2 颜色系统（Colors）

路径：`theme/Colors.kt`。61 个颜色槽位，分为几个语义组：

**页面层**：
- `background` / `onBackground`：页面底色与主文本色
- `onSurface`：弹层标题文字色

**内容卡**：
- `surfaceContainer` / `onSurfaceContainer`：内容卡背景与主文字

**按钮**：
- 主按钮：`primary` / `onPrimary` / `disabledPrimaryButton` / `disabledOnPrimaryButton`
- 次按钮：`secondaryVariant` / `onSecondaryVariant` / `disabledSecondaryVariant` / `disabledOnSecondaryVariant`

**输入框**：
- `secondaryContainer` / `onSecondaryContainer`
- 边框：跟 `primary`

**文字层级**：
- `onSurfaceVariantSummary`：次级说明文字
- `onSurfaceVariantActions`：操作说明文字

**状态色**：
- 错误：`errorContainer` / `onErrorContainer`
- 成功：优先 `primaryContainer` / `onPrimaryContainer`

**弹层**：
- `windowDimming`：dim 层颜色

### 4.3 文字样式（TextStyles）

路径：`theme/TextStyles.kt`。14 个语义槽位：

| 样式 | 字号 | 用途 |
|------|------|------|
| `main` | 17sp | 输入框文本 |
| `body1` | 16sp | 正文 |
| `body2` | 14sp | 副说明 |
| `button` | 17sp | 按钮文案 |
| `headline2` | 16sp | 卡片标题 |
| `title1` | 32sp | 大标题 |
| `title2` | 24sp | 中标题 |
| `title3` | 20sp | 小标题 |

### 4.4 主题控制器（ThemeController）

路径：`theme/ThemeController.kt`。

- `ColorSchemeMode`：System / Light / Dark / MonetSystem / MonetLight / MonetDark
- `ThemePaletteStyle`（9 种）：TonalSpot、Neutral、Vibrant、Expressive、Rainbow、FruitSalad、Monochrome、Fidelity、Content
- `ThemeColorSpec`：Spec2021 / Spec2025
- 使用 `material-kolor` 库实现 Material You HCT 动态取色

### 4.5 在本项目中的映射方式

推荐做法是在页面内容区做局部映射，不重建全局主题：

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

参考文件：`AiSettingsScreen.kt`

### 4.6 形状入口

```kotlin
miuixShape(cornerRadius)    // 统一圆角形状
miuixCapsuleShape()         // 胶囊（药丸）形状
miuixUnevenShape(...)        // 不均匀圆角形状
```

这些函数根据 `MiuixTheme.smoothRounding` 自动在平滑（G2）和标准形状之间选择。

---

## 5. 基础组件详解

### 5.1 Button

源码：`basic/Button.kt`

**默认尺寸**：MinWidth=58dp, MinHeight=40dp, CornerRadius=16dp

**次按钮**（`buttonColors()`）：
- 背景：`secondaryVariant`，禁用：`disabledSecondaryVariant`
- 文字：`onSecondaryVariant`，禁用：`disabledOnSecondaryVariant`

**主按钮**（`buttonColorsPrimary()`）：
- 背景：`primary`，禁用：`disabledPrimaryButton`
- 文字：`onPrimary`，禁用：`disabledOnPrimaryButton`

原则：页面决定主次关系，不手写按钮高度、字号、颜色。

### 5.2 TextField

源码：`basic/TextField.kt`。支持 label、前后缀 slot、单行/多行、密码态。

**默认外观**：背景=`secondaryContainer`，标签=`onSecondaryContainer`，边框=`primary`，文本=`MiuixTheme.textStyles.main`。CornerRadius=16dp, InsideMargin=DpSize(16dp, 16dp)。

原则：只传业务必要参数，不优先覆写颜色/字号。如果不对先调 `MiuixTheme.colorScheme.copy()`。

### 5.3 Card

源码：`basic/Card.kt`。背景=`surfaceContainer`，内容=`onSurfaceContainer`。CornerRadius=16dp。

原则：优先直接用 MIUIX Card。如需叠 blur/haze/自定义材质，保留项目自己的容器。

### 5.4 IconButton

源码：`basic/IconButton.kt`。MinWidth=40dp, MinHeight=40dp, CornerRadius=40dp。

适用：输入框尾部显隐/清空/切换，弱存在感辅助操作。

### 5.5 Switch、Checkbox、RadioButton、Dropdown

基础布尔和选择控件。优先在自定义布局里使用裸控件。如果是"设置项行"语义（标题+摘要），应使用 preference 家族。

### 5.6 Slider

连续数值调节。适合阈值、灵敏度、强度等场景。

### 5.7 Divider、SmallTitle

- Divider：比手写细线更统一
- SmallTitle：适合内容区内部小节标题

### 5.8 ProgressIndicator、Snackbar

- ProgressIndicator：统一加载视觉
- Snackbar：操作反馈、轻量提示

### 5.9 Surface

更基础的承载层。有普通版和可点击版两个重载。带 shadow elevation、border、clipping、content color。

### 5.10 TopAppBar、NavigationBar、NavigationRail

MIUIX 有自己的顶栏和导航组件。但在当前项目中，这些不是默认页面骨架。只在未来局部区域或新子系统使用。

### 5.11 Icon、Text

基础的图标显示和文本组件，提供 MIUIX 一致的默认外观。

### 5.12 Component（BasicComponent）

源码：`basic/Component.kt`。核心构建块——带 start/end/bottom 槽位的布局 composable。使用自定义 Layout 和加权分配算法（2:5:3）。注意：不能用 `Row + weight(1f)` 替代。

---

## 6. 设置与偏好组件

路径：`miuix-preference/src/commonMain/kotlin/top/yukonga/miuix/kmp/preference/`

### 6.1 核心组件

- **ArrowPreference**：标题 + 摘要 + 右箭头，设置页标准行组件
- **SwitchPreference**：带标题摘要的开关设置项
- **CheckboxPreference**：带标题摘要的勾选设置项
- **RadioButtonPreference**：带标题摘要的单选设置项

所有 preference 组件内部使用 `BasicComponent` 保持一致的布局，并自动处理状态色。

### 6.2 扩展组件

- `OverlayDropdownPreference`：overlay 版本下拉
- `OverlaySpinnerPreference`：overlay 版本 spinner
- `WindowDropdownPreference`：window 版本下拉
- `WindowSpinnerPreference`：window 版本 spinner

### 6.3 使用原则

只要需求是"设置项行"，先找 preference 家族，不手写 `Row + Text + Switch/Chevron/Radio`。`endActions` 适合右侧补充短文案、版本号、状态值。

当前项目已验证：标题/摘要颜色可通过 `BasicComponentDefaults.titleColor()` 和 `summaryColor()` 做轻量映射。

---

## 7. 弹层系统

### 7.1 架构总览

MIUIX 弹层分两层能力：

**Overlay 族**（页面内覆盖层）：
- `OverlayDialog`、`OverlayBottomSheet`、`OverlayListPopup`
- 渲染在当前 Scaffold 内，需要 Scaffold 作为宿主

**Window 族**（独立窗口级弹层）：
- `WindowDialog`、`WindowBottomSheet`、`WindowListPopup`
- 更独立，脱离普通页面内容流

**布局骨架**（底层支持）：
- `DialogContentLayout`、`BottomSheetContentLayout`、`ListPopupLayout`
- 不必直接调用，但说明 dialog/sheet/popup 背后有一套内容布局骨架

### 7.2 MiuixPopupUtils 内部机制

路径：`utils/MiuixPopupUtils.kt`

所有弹层由 `MiuixPopupUtils` 统一管理，分 Dialog 和 Popup 两条独立轨道。

**Z-Index 自动递增**：每个弹层获得唯一的 zIndex（从 1.0 开始），dim 层为 `zIndex - 0.001`。所有弹层关闭后 zIndex 重置为 1.0。

**双轨道分离**：Dialog 和 Popup 使用独立的 `snapshotStateList`，互不干扰。

**Scaffold 作用域**：弹层可渲染在根 Scaffold（默认，`renderInRootScaffold=true`）或当前 Scaffold。通过四组 CompositionLocal 实现代理：`LocalDialogStates`、`LocalPopupStates`、`LocalRootDialogStates`、`LocalRootPopupStates`。

**动画队列保护**：使用 `MutableTransitionState` + `pendingOpen` 防止快速开关导致的动画冲突。

**键盘协同**：Dialog 关闭时自动检查 IME 状态，如显示则先隐藏键盘。

### 7.3 DialogLayout 与 PopupLayout

**DialogLayout 参数**：
| 参数 | 说明 |
|------|------|
| `visible` | 显示状态 |
| `enterTransition` / `exitTransition` | 自定义进入/退出动画 |
| `enableWindowDim` | 是否启用窗口变暗 |
| `enableAutoLargeScreen` | 是否自动检测大屏并调整动画 |
| `dimEnterTransition` / `dimExitTransition` | dim 层动画 |
| `dimAlpha` | 动态控制 dim 层透明度（可用于滑动关闭渐隐） |
| `onDismissFinished` | 完全关闭后的回调 |
| `renderInRootScaffold` | 是否在根 Scaffold 中渲染 |

### 7.4 大屏自适应动画

通过 `isLargeScreen()` 判断（宽度 ≥ 840dp 且高度 ≥ 480dp）：

| 屏幕 | 进入动画 | 退出动画 |
|------|---------|---------|
| 大屏 | fadeIn + scaleIn(0.8→1.0)，spring(damping=0.9, stiffness=438.6) | fadeOut + scaleOut(1.0→0.8)，tween(200, DecelerateEasing(1.5)) |
| 小屏 | slideInVertically，spring(damping=0.88, stiffness=450) | slideOutVertically，tween(200, DecelerateEasing(1.5)) |

| Dim 层 | Dialog 进入/退出 | Popup 进入/退出 |
|--------|-----------------|-----------------|
| 动画 | fadeIn(300, Decelerate(1.5)) / fadeOut(250, Decelerate(1.5)) | fadeIn(300, SinOut) / fadeOut(150, SinOut) |

### 7.5 WindowBottomSheet 验证组合

当前项目已验证的组合（`BedtimeSettingScreen.kt`）：

```kotlin
WindowBottomSheet(visible = showSheet, ...) {
    // 时间选择
    Row {
        NumberPicker(value = hour, range = 0..23, label = { "%02d".format(it) })
        Text(":")
        NumberPicker(value = minute, range = 0..59, label = { "%02d".format(it) })
    }
    // 或时长调节
    Slider(value = duration, ...)
}
```

弹层背景优先用 `background`，不直接复用半透明卡片色做整块底板。深色下标题颜色不对先检查局部 `MiuixTheme` 是否补了 `onSurface`。

---

## 8. 动画系统

### 8.1 缓动函数

路径：`anim/`

**AccelerateEasing**（加速缓动）：`y = x^(2*factor)`，默认 factor=1.0 为二次 ease-in。

**DecelerateEasing**（减速缓动）：`y = 1 - (1-x)^(2*factor)`，常用于弹层退出动画（factor=1.5）。

**SinOutEasing**（正弦缓动）：`sin(x * π/2)`，常用于 Popup dim 层动画。

### 8.2 folmeSpring

```kotlin
fun <T> folmeSpring(damping: Float, response: Float): SpringSpec<T>
```

- `damping`：阻尼比。1.0=临界阻尼（无过冲），<1.0=欠阻尼，>1.0=过阻尼
- `response`：响应时间（秒），值越小动画越快
- 内部：`stiffness = (2π / response)²`

### 8.3 常用 Spring 参数速查

| 场景 | dampingRatio | stiffness | 说明 |
|------|-------------|-----------|------|
| 按钮/开关 thumb | 0.7 | 987 | Switch thumb offset |
| 按钮/开关 scale | 0.6 | 987 | Switch thumb scale |
| Slider | 0.9 / 0.96 | 1755 / 322 | 不同滑动阶段 |
| 弹层（大屏） | 0.9 | 438.6 | Dialog fadeIn + scaleIn |
| 弹层（小屏） | 0.88 | 450 | Dialog slideIn |
| Snackbar | 0.88 | 450 | 进入动画 |
| Sink 反馈 | 0.8 | 600 | 按压缩放 |
| Tilt 反馈 | 0.6 | 400 | 按压旋转 |
| TopAppBar snap | - | 2500 | 滚动吸附 |

### 8.4 组件动画模式

MIUIX 内部使用三种模式：

**状态驱动（updateTransition）**：适合多属性同步变化的复杂状态转换。如 Checkbox 的勾选动画。每个属性可有独立 transitionSpec。

**属性驱动（animateXAsState）**：适合单属性简单动画。如 Switch thumb 位置动画。简洁直观，自动处理目标值变化。

**可见性动画（AnimatedVisibility）**：适合元素显示/隐藏。支持组合多个 enter/exit transition。如 SearchBar 清除按钮、Snackbar 进入/退出。

### 8.5 在当前项目中的参考策略

适合参考的场景：使用 MIUIX 组件时（内部动画已配置好）、需要类似交互反馈时、弹层动画不确定时、Spring 参数调优时。

不适合照搬的场景：页面转场动画、页面级滚动动画（Gleep 大标题切换有自己实现）、业务特定动画、已有稳定视觉锚点的动画。

---

## 9. 交互反馈系统

路径：`utils/PressFeedback.kt`

### 9.1 SinkFeedback（下沉反馈）

按压时组件缩放到 94%，释放时弹簧恢复。

```kotlin
@Immutable
data class SinkFeedback(
    val sinkAmount: Float = 0.94f,
    val animationSpec: AnimationSpec<Float> = spring(0.8f, 600f)
) : IndicationNodeFactory
```

通过 `placeWithLayer` 修改 scaleX/scaleY。同时监听 `PressInteraction` 和 `HoldDownInteraction`，长按期间保持缩放态。

### 9.2 TiltFeedback（倾斜反馈）

根据触摸位置计算 3D 旋转（最大 8°），产生"卡片被按压"的物理感。

```kotlin
@Immutable
data class TiltFeedback(
    val tiltAmount: Float = 8f,
    val animationSpec: AnimationSpec<Float> = spring(0.6f, 400f)
) : IndicationNodeFactory
```

- 根据触摸位置动态设置旋转方向（rotationX/rotationY）
- 动态 pivot（触摸点在左→旋转轴在右）
- `cameraDistance = 12 * density` 控制透视强度

### 9.3 PressFeedbackType

```kotlin
enum class PressFeedbackType { None, Sink, Tilt }
```

### 9.4 HoldDownInteraction

MIUIX 对 Compose 标准 Interaction 体系的扩展：

```kotlin
sealed interface HoldDownInteraction : Interaction {
    data object HoldDown : HoldDownInteraction
    data object Release : HoldDownInteraction
}
```

填补了标准库没有长按状态的空白，被 `BasicComponent`、`SinkFeedback`、`TiltFeedback` 使用。

### 9.5 其他交互工具

- **pressable()**：自定义按压手势处理（可配延迟 150ms，避免滚动误触）
- **MiuixIndication**：默认矩形叠加波纹（Press +6%、Hover +8%、Focus +10%、HoldDown +6%）
- **scrollEndHaptic**：滚动到边界时触发 `TextHandleMove` 触觉反馈

---

## 10. 下拉刷新

路径：`basic/PullToRefresh.kt`

### 10.1 API

```kotlin
@Composable
fun PullToRefresh(
    isRefreshing: Boolean,             // 由调用方（ViewModel）管理
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    pullToRefreshState: PullToRefreshState = rememberPullToRefreshState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    topAppBarScrollBehavior: ScrollBehavior? = null,
    color: Color = PullToRefreshDefaults.color,
    circleSize: Dp = PullToRefreshDefaults.circleSize,
    refreshTexts: List<String> = PullToRefreshDefaults.refreshTexts,
    refreshTextStyle: TextStyle = PullToRefreshDefaults.refreshTextStyle,
    content: @Composable () -> Unit,
)
```

### 10.2 五态状态机

```
Idle → Pulling → ThresholdReached → Refreshing → RefreshComplete → Idle
```

- **Idle**：静止
- **Pulling**：拖拽中，未到阈值
- **ThresholdReached**：超过阈值，触觉反馈（`GestureThresholdActivate`）
- **Refreshing**：调用 `onRefresh()`，指示器保持在阈值位置
- **RefreshComplete**：外部设 `isRefreshing=false` 后触发完成动画

### 10.3 核心技术细节

- 最大拖拽距离 = 屏幕高度 / 6，阈值 = 最大拖拽距离 / 4
- 使用 `NestedScrollConnection` 链：TopAppBar → PullToRefresh → Overscroll
- `Refreshing`/`RefreshComplete` 期间 Overscroll 被旁路
- 弹簧回弹使用 `SpringEngine` + `withFrameNanos` 精确帧计时

### 10.4 指示器绘制

| 状态 | 绘制方式 |
|------|---------|
| Pulling | alpha 渐变的圆环 |
| ThresholdReached | 两段半圆弧 + 两侧直线（胶囊拉伸形态） |
| Refreshing | 固定圆环 + 绕轨道旋转的小圆点（800ms 匀速，随机初始角度） |
| RefreshComplete | 逐渐缩小圆环 + alpha 衰减 |

### 10.5 默认文案

```
"Pull down to refresh" → "Release to refresh" → "Refreshing..." → "Refreshed successfully"
```

---

## 11. 数字选择器与颜色选择器

### 11.1 NumberPicker

路径：`basic/NumberPicker.kt`

```kotlin
@Composable
fun NumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange = 0..10,
    label: (Int) -> String = { it.toString() },
    visibleItemCount: Int = 5,        // 必须奇数，最小 3
    wrapAround: Boolean = false,      // 无限循环滚动
    colors: NumberPickerColors = NumberPickerDefaults.colors(),
    textStyle: TextStyle = MiuixTheme.textStyles.title1,
    itemHeight: Dp = 45.dp,
)
```

**视觉效果算法**：
```kotlin
alpha = (1 - normalizedDistance) * (1 - normalizedDistance * 0.5)
scale = 1 - 0.2 * normalizedDistance
```

中心项 alpha=1.0/scale=1.0，边缘项 alpha≈0.5/scale≈0.8。

**滚动物理**：拖拽用 `DraggableState`，松手后用 `exponentialDecay(frictionMultiplier=2f)` 惯性减速，然后 `spring(damping=1f, stiffness=400f)` 吸附到最近项。每经过一项触发 `TextHandleMove` 触觉反馈。

### 11.2 ColorPicker

路径：`basic/ColorPicker.kt`

支持 4 种颜色空间：

| 模式 | 说明 |
|------|------|
| HSV | 传统色相/饱和度/明度（默认） |
| OKHSV | 基于 OkLab 的感知均匀 HSV |
| OKLAB | OkLab 色彩空间（L + a 绿-红 + b 蓝-黄） |
| OKLCH | OkLch 空间（Lightness + Chroma + Hue） |

每个模式 4 个滑块（3 色彩通道 + alpha），带棋盘格背景。双向颜色同步：外部颜色变化自动更新内部滑块。

所有滑块基于统一的 `ColorSlider` 组件：`Brush.horizontalGradient` 轨道 + 白色圆形指示器 + 径向渐变光晕 + 自动 RTL 处理。

---

## 12. 弹簧物理引擎与过度滚动

### 12.1 SpringEngine & SpringMath

路径：`utils/SpringUtils.kt`

MIUIX 定制了完整的弹簧物理引擎。

**阻尼公式**（`x - x² + x³/3`）：
- x=0：阻尼=0（无阻力）
- x=0.5：阻尼≈0.292
- x=1：阻尼≈0.333（最大阻力，手感温和）

**反函数**用于在动画被触摸中断时，从当前阻尼位置还原原始触摸距离。

**SpringEngine** 使用欧拉积分：
```
ω = 2π / naturalPeriod
k/m = ω²
c/m = 2 * ζ * ω

velocity *= exp(-c/m * dt)
velocity += k/m * (target - current) * dt
position += dt * velocity
```

**自适应周期**：初速度 > 5000px/s 时，周期从 0.4s 切换为 0.55s，避免回弹过猛。

使用者：`PullToRefresh` 的弹性动画、`Overscroll` 的回弹动画。

### 12.2 Overscroll（过度滚动）

路径：`utils/Overscroll.kt`

iOS 风格的弹性过度滚动效果，通过 `LayoutModifierNode` + `NestedScrollConnection` 实现。

```kotlin
fun Modifier.overScrollVertical(
    nestedScrollToParent: Boolean = true,
    isEnabled: () -> Boolean = { platform() == Platform.Android || platform() == Platform.IOS },
): Modifier

fun Modifier.overScrollHorizontal(...): Modifier
```

**工作原理**：滚动到边界后用 `placeWithLayer { translationX/Y = offset }` 偏移内容。偏移量通过 `SpringMath` 做非线性阻尼。松手后 `SpringEngine` 回弹到 0。

**与 PullToRefresh 协作**：PullToRefresh 非 Idle 时 Overscroll 自动旁路。

**平台默认**：仅在 Android/iOS 启用。桌面/Web 默认关闭。

**MiuixOverscrollFactory**（`utils/OverscrollFactory.kt`）：将 overscroll 封装为标准 Compose `OverscrollFactory`，使 `LazyColumn` 等标准滚动组件自动获得 MIUIX 弹性效果。

---

## 13. Scaffold 页面骨架

路径：`basic/Scaffold.kt`

### 13.1 布局槽位

```
┌──────────────────────┐
│       TopBar          │
├──────────────────────┤
│      Content          │
│  (with contentPadding)│
├──────────────────────┤
│ [FloatingToolbar]     │ ← 8 个可选位置
│       [FAB]           │ ← 4 个可选位置
│     [Snackbar]        │
├──────────────────────┤
│     BottomBar         │
└──────────────────────┘
│     PopupHost          │ ← zIndex 最高，覆盖整个 Scaffold
└──────────────────────┘
```

### 13.2 关键参数

**FAB 位置**：`FabPosition.Start`、`Center`、`End`（默认）、`EndOverlay`

**FloatingToolbar 位置**（8 个）：`TopStart`、`TopCenter`、`TopEnd`、`CenterStart`、`CenterEnd`、`BottomStart`、`BottomCenter`、`BottomEnd`

### 13.3 内部架构

- `SubcomposeLayout` 顺序测量和放置
- 测量顺序：Popup → TopBar → Snackbar → FAB → BottomBar → FloatingToolbar → MainContent
- 放置顺序：MainContent（底层）→ TopBar → Snackbar → BottomBar → FloatingToolbar → FAB → Popup（顶层）
- Content padding 由 TopBar/BottomBar 实际高度动态计算
- `contentWindowInsets` 默认 `systemBars + displayCutout`

### 13.4 弹层作用域

嵌套 Scaffold 时，子 Scaffold 的 `LocalRootDialogStates` 代理到父的 `dialogStates`。子 Scaffold 中的弹层可渲染在父级全屏范围。

### 13.5 在当前项目中的定位

MIUIX Scaffold 有自己的页面内导航和栏位能力，但当前项目默认页面骨架是 Gleep。**不要把 TopAppBar/NavigationBar/NavigationRail 写成默认页面骨架方案。**

---

## 14. 搜索栏、标签页、滚动条、浮动工具栏

### 14.1 SearchBar

路径：`basic/SearchBar.kt`

**SearchBar 容器**：
```kotlin
@Composable
fun SearchBar(
    inputField: @Composable () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    expanded: Boolean = false,
    outsideEndAction: @Composable (() -> Unit)? = null,  // 展开时右侧操作
    content: @Composable ColumnScope.() -> Unit,          // 搜索结果区域
)
```

**InputField 输入框**：
```kotlin
@Composable
fun InputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,            // IME 搜索按钮
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    label: String = "",                    // 占位文字
    leadingIcon: @Composable (() -> Unit)? = null,   // 默认搜索图标
    trailingIcon: @Composable (() -> Unit)? = null,  // 默认清除按钮
)
```

**关键细节**：
- 使用 `BasicTextField` + `decorationBox`，背景 `surfaceContainerHigh` + `miuixCapsuleShape()`
- IME Action = `ImeAction.Search`
- API 26-27 兼容性修复：折叠时禁用 TextField，用 `pointerInput` 处理展开
- 按返回键自动折叠（`NavigationBackHandler`）

### 14.2 TabRow

路径：`basic/TabRow.kt`

**两种变体**：

| 变体 | 高度 | 圆角 | tab 宽度范围 | 间距 |
|------|------|------|------------|------|
| TabRow | 42dp | 12dp | 76-98dp | 9dp |
| TabRowWithContour | 45dp | 8dp (外层) | 62-84dp | 5dp |

**自适应宽度算法**：如果 tab 数量少且可用空间大，平均分配；如果空间不够，设定最小宽度并允许水平滚动；如果 tab 过多，限制最大宽度。

**动画**：选中指示器使用 `Animatable` + `tween(200, LinearEasing)` 在标签间移动。自动滚动 LazyRow 使选中标签居中。

### 14.3 ScrollBar

路径：`basic/ScrollBar.kt`（标记 `@ExperimentalScrollBarApi`）

适配器模式支持三种滚动状态：`ScrollState`、`LazyListState`、`LazyGridState`。

**交互行为**：
- 滚动时显示（opacity=1.0），静止 1000ms 后淡出（500ms）
- 鼠标悬停保持可见
- 拖拽时尺寸扩大（3.64dp→6dp），alpha 提升（0.1→0.3），均 150ms 动画
- 触摸目标 48dp（远大于可视尺寸），满足无障碍要求

### 14.4 FloatingToolbar

路径：`basic/FloatingToolbar.kt`

默认圆角 50dp（胶囊状），带 4dp 投影。可选边框分隔线（0.75dp，`dividerLine` 颜色）。位置由 Scaffold 通过 `ToolbarPosition` 控制。适合页面内浮动快捷操作。

---

## 15. 颜色空间与形状系统

### 15.1 颜色空间

路径：`color/`

| 结构 | 字段 | 范围 |
|------|------|------|
| `Hsv` | h, s, v | H:0-360, S:0-100, V:0-100 |
| `OkHsv` | h, s, v | 0-1 |
| `OkLab` | l, a, b | L:0-100, A,B:-100-100 |
| `OkLch` | l, c, h | L:0-100, C:0-100, H:0-360 |

**转换 API**：`Color.toOkLab()`、`Color.toOkLch()`、`Color.toHsv()` 及反向转换。

`Transforms` 工具对象：生成色相渐变颜色列表、颜色空间转换函数。

### 15.2 平滑圆角（G2 连续性）

路径：`miuix-shapes/`

MIUIX 的平滑圆角使用 G2（曲率连续）Bezier 曲线。G2 连续性消除了圆角与直线交接处的视觉"折痕"，比标准 G1 圆角更自然。

**Shape 自动选择链**：
```
miuixShape(cornerRadius)
  ↓ MiuixTheme.smoothRounding=true
SmoothRoundedCornerShape（平滑）
  ↓ MiuixTheme.smoothRounding=false
RoundedCornerShape（标准 Fallback）
```

**CachedOutlineShape**：缓存 Outline 计算结果，避免 size/density/layoutDirection 不变时重复 G2 路径计算。

---

## 16. Blur 能力

路径：`miuix-blur/`

当前 app 已接入 `miuix-blur`。核心调用链：

```kotlin
val backdrop = rememberLayerBackdrop()

// 标记背景层
Content(modifier = Modifier.layerBackdrop(backdrop))

// 玻璃效果控件
Box(
    Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(24.dp) },
        effects = {
            vibrancy()
            blur(8f.dp.toPx())
            lens(16f.dp.toPx(), 32f.dp.toPx())
        },
        onDrawSurface = { drawRect(Color.White.copy(alpha = 0.4f)) }
    )
)
```

效果链顺序：`color filter → blur → lens`

关键约束：
- `hazeSource` 和 `hazeEffect` 必须共享同一个 `HazeState`
- 不能在 Dialog 的 Surface 上用 Haze tint（会遮内容），应设为半透明 `color`
- `lens` 折射需要 Android 13+，shape 必须是 `CornerBasedShape`
- Backdrop 模糊核心：内容层必须用 `.layerBackdrop(backdrop)`，不要在内容层之上额外放一个空的 `layerBackdrop` Box

---

## 17. 平台适配与图标体系

### 17.1 Platform 枚举与平台能力

```kotlin
enum class Platform { Android, IOS, Desktop, WasmJs, MacOS, Js }
expect fun platform(): Platform
```

| expect 声明 | Android | 其他平台 |
|------------|---------|---------|
| `getRoundedCorner()` | 从 WindowInsets 获取 | 返回 0 |
| `hasFocusReassignBug` | API 26-27 = true | false |

`hasFocusReassignBug` 被 SearchBar 用于兼容性变通。

### 17.2 MiuixIcons 图标权重体系

```kotlin
object MiuixIcons {
    object Basic   // 基础线性（当前唯一有实现的权重，约 110 个图标）
    object Light   // 轻量（预留）
    object Regular // 常规（预留）
    object Heavy   // 粗重（预留）
}
```

目前仅 `Basic` 权重有实现，`Light`/`Regular`/`Heavy` 是预留扩展点。

---

## 18. 页面范式与场景决策

### 18.1 需求 → 组件决策表

| 需求 | 优先组件 | 说明 |
|------|---------|------|
| 标准设置跳转项 | ArrowPreference | 标题 + 摘要 + 箭头 |
| 设置项开关 | SwitchPreference | 优于手写 Row + Switch |
| 设置项勾选 | CheckboxPreference | 多选/确认设置行封装 |
| 设置项单选 | RadioButtonPreference | 优于裸 RadioButton |
| 裸布尔/选择控件 | Switch/Checkbox/RadioButton | 卡片内部自定义布局 |
| 表单输入 | TextField | API Key、URL、参数填写 |
| 搜索 + 结果 | SearchBar | 一体语义 |
| 枚举选择 | Dropdown | 轻量展开，非整页设置行 |
| 连续数值 | Slider | 阈值、灵敏度、强度 |
| 步进数值 | NumberPicker | 数量、时间粒、离散值 |
| 时间/时长弹层 | WindowBottomSheet + NumberPicker/Slider | 已验证组合 |
| 主/次操作 | Button | 回到 MIUIX 默认体系 |
| 辅操作 | IconButton | 输入框尾动作、显隐、清空 |
| 悬浮操作 | FloatingActionButton | 页面单主操作 |
| 卡片承载 | Card / Surface | 内容卡用 Card，基础层用 Surface |
| 组标题 | SmallTitle | 小节标题 |
| 分割 | Divider | 比手写线更统一 |
| 标签切换 | TabRow | 局部标签页 |
| 加载 | ProgressIndicator | 统一加载视觉 |
| 轻提示 | Snackbar | 操作反馈 |

### 18.2 三种页面范式

**列表型设置页**（参考 `SettingsScreen.kt`）：
- 骨架：Gleep 自己的
- 内容：按组展示，组内用 `ArrowPreference`
- 容器：项目自己的 Capsule 圆角 + 背景

**表单型设置页**（参考 `AiSettingsScreen.kt`）：
- 骨架：Gleep 二级页
- 内容：`MiuixCard` + `MiuixTextField` + `MiuixButton` + `MiuixIconButton`
- 通过局部 `MiuixTheme` 映射颜色 token

**信息展示型页面**（参考 `AboutScreen.kt`）：
- 外层材质：项目自己的背景 + `textureBlur`
- 条目：`ArrowPreference` + `endActions` 补充信息
- 文本：`MiuixTheme.textStyles` + 颜色 token

### 18.3 场景分组

**输入与表单**：TextField、Switch、Checkbox、RadioButton、Dropdown、SearchBar、Slider、NumberPicker

**操作与反馈**：Button、IconButton、ProgressIndicator、Snackbar、FloatingActionButton、FloatingToolbar

**信息承载与导航**：Card、Surface、Divider、SmallTitle、TopAppBar、TabRow、NavigationBar、NavigationRail

**设置页语义**：ArrowPreference、SwitchPreference、CheckboxPreference、RadioButtonPreference、四类 Dropdown/Spinner Preference

**覆盖层与弹层**：Overlay 族（页面内覆盖层）、Window 族（独立弹层）、配套布局骨架

**视觉与形状**：textureBlur、LayerBackdrop、BlurColors、miuixShape() 系列

---

## 19. 项目使用优先级

### 高优先级（已接入、已验证）

| 组件 | 适用场景 |
|------|---------|
| Button、TextField、Card、IconButton | 表单型页面基础控件 |
| ArrowPreference、SwitchPreference 等 | 设置页标准行 |
| WindowBottomSheet | 时间/时长独立弹层 |
| NumberPicker | 时间选择、步进数值 |
| SearchBar | 页面内搜索 |
| TabRow | 页面内标签切换 |
| textureBlur、LayerBackdrop | 局部玻璃材质 |

### 中优先级（能力就绪、按需使用）

| 组件 | 适用场景 |
|------|---------|
| PullToRefresh | 下拉刷新数据 |
| ColorPicker | 主题色自定义 |
| FloatingToolbar | 浮动快捷操作 |
| Slider | 数值连续调节 |
| ProgressIndicator、Snackbar | 加载与反馈 |
| Surface | 基础承载层 |
| PressFeedback（Sink/Tilt） | 增强交互反馈 |

### 低到中（需要明确适配场景）

| 组件 | 说明 |
|------|------|
| Scaffold | 仅限新独立子系统 |
| TopAppBar | 不替换 Gleep 顶栏 |
| NavigationBar/Rail | 不替换现有导航 |
| ScrollBar | 实验性 API |
| miuixShape() 系列 | 供 MIUIX 内部使用，不替代项目 Capsule |

### 底层能力（开发者参考）

| 系统 | 用途 |
|------|------|
| MiuixPopupUtils | 理解弹层调度机制 |
| SpringEngine | 自定义弹簧物理效果 |
| 颜色空间（OkLab等） | 颜色计算和转换 |
| HoldDownInteraction | 需要长按状态的自定义组件 |

---

## 20. 边界与反模式

### 不推荐做法

1. 把所有页面外壳都改成 MIUIX 自带页面容器
2. 把未接入模块写成当前 app 可直接使用
3. 为了贴近库默认而破坏项目既有 Capsule / Backdrop / Haze 规则
4. 看到一个控件就逐个硬覆写颜色，绕过 theme token 链路
5. 明明是设置项行，却手写 `Row + Text + Switch/Chevron/Radio`
6. 把 `TopAppBar`、`NavigationBar`、`NavigationRail` 写成当前项目默认页面骨架
7. 把 `miuixShape()` 写成对项目所有外层圆角容器的替代方案
8. 把 `miuix-main/` 里的源码参考误写成当前 app 的真实运行状态

### 改造前检查清单

1. 这个页面的骨架是不是已经有成熟 Gleep 范式
2. 内容区属于列表型、表单型，还是信息展示型
3. 这是基础控件问题，还是设置项语义问题
4. 颜色问题能不能通过局部 `MiuixTheme` 解决
5. 当前需求需要的是页内覆盖层，还是独立窗口级弹层
6. 当前用到的能力是否已经接入 app，而不是只存在于源码里

### 落地检查

- 是否保留了项目统一的顶部骨架
- 是否优先用了 `ArrowPreference` / `SwitchPreference` / `TextField` / `Button` / `Card` / `IconButton`
- 是否减少了控件级手动颜色覆写
- 是否减少了字号和尺寸硬编码
- 是否让禁用态、焦点态、主次层级回到了 MIUIX token 链路
- 是否仍保留了项目明确要求的页面圆角和背景语义
- 是否把未接入模块和已接入模块区分清楚
