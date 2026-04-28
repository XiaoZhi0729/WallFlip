# WallFlip MIUIX UI 设计规范

## 1. 总体原则

1. **MIUIX 优先** — 所有 UI 组件优先使用 MIUIX，禁止引入 Material3 组件
2. **平滑圆角统一** — 全部使用 `miuixShape()` / `miuixCapsuleShape()`，不允许 `RoundedCornerShape` / `CircleShape`
3. **毛玻璃场景化** — 关键视觉焦点使用 `textureBlur` 毛玻璃，不是所有容器都用
4. **HyperOS 配色** — 通过 `MiuixTheme.colorScheme` 取色，不硬编码颜色
5. **Sink 反馈** — 可交互卡片使用 `PressFeedbackType.Sink`

## 2. 主题系统

### 2.1 MiuixTheme 配置

```kotlin
MiuixTheme(
    controller = rememberThemeController(
        initialColorSchemeMode = ColorSchemeMode.System  // 默认跟随系统
    )
) {
    WallFlipApp()
}
```

### 2.2 配色方案

| 模式 | ColorSchemeMode | 说明 |
|------|-----------------|------|
| 跟随系统 | System | 默认，Android 12+ 自动跟随壁纸取色 |
| 浅色 | Light | 强制浅色 |
| 深色 | Dark | 强制深色 |
| 动态取色-系统 | MonetSystem | Android 12+ 壁纸取色，跟随系统深浅 |
| 动态取色-浅色 | MonetLight | 壁纸取色，强制浅色 |
| 动态取色-深色 | MonetDark | 壁纸取色，强制深色 |

### 2.3 主题色令牌

应用内使用的关键颜色（通过 `MiuixTheme.colorScheme.xxx` 访问）：

| 令牌 | 用途 |
|------|------|
| `primary` | 主按钮、选中态、FAB |
| `onPrimary` | 主按钮文字 |
| `surface` | 页面背景 |
| `onSurface` | 正文文字 |
| `surfaceContainer` | 卡片/容器背景 |
| `onSurfaceContainer` | 卡片内文字 |
| `surfaceContainerHigh` | 弹窗/浮层背景 |
| `secondaryContainer` | 次要容器（日出日落标签） |
| `dividerLine` | 分割线 |
| `windowDimming` | OverlayDialog 背景变暗 |
| `onSurfaceVariantSummary` | 副标题/摘要文字 |
| `onSurfaceVariantActions` | 操作按钮文字色 |

### 2.4 文字样式

| 样式 | 用途 |
|------|------|
| `title2` (24sp) | 页面大标题 |
| `title3` (20sp) | 弹窗标题 |
| `headline1` (17sp) | 规则名称 |
| `headline2` (16sp) | 卡片标题 |
| `body1` (16sp) | 正文 |
| `body2` (14sp) | 摘要/副标题 |
| `subtitle` (14sp Bold) | 时间/触发条件标签 |
| `footnote1` (13sp) | 辅助信息 |

## 3. 圆角规范

### 3.1 统一使用 MIUIX 圆角函数

```kotlin
// 统一圆角
miuixShape(16.dp)     // 卡片、容器
miuixShape(24.dp)     // 弹窗
miuixShape(12.dp)     // 小元素（缩略图、标签）

// 胶囊形圆角
miuixCapsuleShape()   // FAB、胶囊按钮

// 非对称圆角（RTL 感知）
miuixUnevenShape(
    topStart = 24.dp,
    topEnd = 24.dp,
    bottomEnd = 0.dp,
    bottomStart = 0.dp
)  // 底部 Sheet
```

### 3.2 各组件圆角标准

| 组件 | 圆角 | 函数 |
|------|------|------|
| 规则卡片 | 16dp | `miuixShape(16.dp)` |
| FAB | 胶囊形 | `miuixCapsuleShape()` |
| 弹窗 (OverlayDialog) | 24dp | `miuixShape(24.dp)` |
| 毛玻璃缩略图 | 12dp | `miuixShape(12.dp)` |
| 按钮 (Button) | 16dp | `miuixShape(16.dp)`（Button 默认值） |
| 纯色色块 | 12dp | `miuixShape(12.dp)` |
| 全屏预览工具栏 | 顶部 24dp / 底部 0 | `miuixUnevenShape` |
| 底部 Sheet | 顶 24dp / 底 0 | `miuixUnevenShape` |
| 小标签/Badge | 8dp | `miuixShape(8.dp)` |

## 4. 毛玻璃效果规范

### 4.1 三步模式

所有毛玻璃效果遵循统一的「创建 backdrop → 标记源 → 应用效果」三步模式：

```kotlin
// 1. 创建 backdrop 状态
val backdrop = rememberLayerBackdrop()

// 2. 标记内容源
Box(Modifier.layerBackdrop(backdrop)) {
    // 页面内容
}

// 3. 毛玻璃元素
Box(
    Modifier.textureBlur(
        backdrop = backdrop,
        shape = miuixShape(24.dp),
        blurRadius = 20f,
        colors = BlurDefaults.blurColors(
            blendColors = listOf(
                BlendColorEntry(
                    color = Color.White.copy(alpha = 0.3f),
                    blendMode = BlurBlendMode.SrcOver
                )
            ),
            saturation = 1.5f
        )
    )
)
```

### 4.2 场景参数标准

#### 规则卡片（首页列表）

毛玻璃卡片展示规则信息，叠加白色半透明形成玻璃质感。

```kotlin
textureBlur(
    backdrop = backdrop,
    shape = miuixShape(16.dp),
    blurRadius = 20f,  // 中等模糊
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(Color.White.copy(alpha = 0.3f), BlurBlendMode.SrcOver)
        ),
        saturation = 1.5f,  // 提高饱和度
        brightness = 0f,
        contrast = 1f
    )
)
```

#### 弹窗底板（OverlayDialog）

强模糊 + 深色叠加，让弹窗与背景形成清晰层次。

```kotlin
textureBlur(
    backdrop = backdrop,
    shape = miuixShape(24.dp),
    blurRadius = 30f,  // 大模糊
    noiseCoefficient = 0.15f,  // 细微噪点质感
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(Color.Black.copy(alpha = 0.35f), BlurBlendMode.SrcOver)
        ),
        saturation = 1.2f
    )
)
```

#### 卡片内缩略图

小尺寸、轻模糊，仅做视觉修饰。

```kotlin
textureBlur(
    backdrop = parentBackdrop,  // 可 export 自卡片 backdrop
    shape = miuixShape(12.dp),
    blurRadius = 8f,
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(Color.White.copy(alpha = 0.15f), BlurBlendMode.SrcOver)
        ),
        saturation = 1.2f,
        brightness = 0.05f  // 略微提亮
    )
)
```

#### FAB 按钮

胶囊形、主题色叠加。

```kotlin
textureBlur(
    backdrop = backdrop,
    shape = miuixCapsuleShape(),
    blurRadius = 16f,
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(
                MiuixTheme.colorScheme.primary.copy(alpha = 0.2f),
                BlurBlendMode.Hue  // Hue 混合保留玻璃透明感
            )
        ),
        saturation = 1.5f
    )
)
```

#### 全屏预览工具栏（顶部/底部）

垂直方向的渐进模糊或标准模糊。

```kotlin
// 顶部工具栏
textureBlur(
    backdrop = backdrop,
    shape = miuixUnevenShape(24.dp, 24.dp, 0.dp, 0.dp),
    blurRadius = 16f,
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(Color.Black.copy(alpha = 0.25f), BlurBlendMode.SrcOver)
        )
    )
)

// 底部操作栏
textureBlur(
    backdrop = backdrop,
    shape = miuixUnevenShape(0.dp, 0.dp, 24.dp, 24.dp),
    blurRadius = 16f,
    // 同上
)
```

### 4.3 毛玻璃层级规则

| 层级 | 场景 | blurRadius | 叠加透明度 |
|------|------|-----------|-----------|
| L1 轻 | 缩略图/小图标 | 8f | 10~15% |
| L2 中 | 卡片/FAB | 16~20f | 20~30% |
| L3 重 | 弹窗/Sheet | 30f+ | 35~45% |
| L4 工具 | 全屏工具栏 | 16f | 25% |

### 4.4 性能注意事项

- 同一屏幕内毛玻璃元素不超过 5 个（含卡片列表中的实例）。LazyColumn 中复用 backdrop 不受此限。
- `backdrop` 信号与毛玻璃元素必须在同一 Compose 层级树内，不能跨 Window
- 弹窗 (OverlayDialog) 的场景：弹窗内部不要新开 backdrop，应获取弹窗外层的 backdrop 引用
- API 33+ 自动启用 RuntimeShader 渐进模糊，API 31-32 使用多层 GraphicsLayer（约 2× 开销）

## 5. 页面布局规范

### 5.1 根布局模板

每个页面遵循此模板：

```kotlin
Scaffold(
    topBar = { /* TopAppBar 或 SmallTopAppBar */ },
    floatingActionButton = { /* 可选 FAB */ },
    floatingActionButtonPosition = FABPosition.End,
    containerColor = MiuixTheme.colorScheme.surface
) { padding ->
    // 内容区
    Box(Modifier.padding(padding)) { ... }
}
```

### 5.2 首页（HomeScreen）

```
┌──────────────────────────────┐
│  TopAppBar                  │  ← 大标题「WallFlip」+ 设置图标
│  largeTitle = "WallFlip"    │
├──────────────────────────────┤
│                              │
│  ┌── 毛玻璃 Card ─────────┐ │  ← LazyColumn
│  │ ☀ 日出时切换   [Switch]│ │    Card + textureBlur
│  │ [缩略图]         [立即]│ │
│  └────────────────────────┘ │
│                              │
│  ┌── 毛玻璃 Card ─────────┐ │
│  │ 🌙 日落后 30 分[Switch]│ │
│  │ [████ 色块]      [立即]│ │
│  └────────────────────────┘ │
│                              │
│  ┌── 毛玻璃 Card ─────────┐ │
│  │ 🕐 12:00        [Switch]│ │
│  │ [缩略图]         [立即]│ │
│  └────────────────────────┘ │
│                              │
│                        [＋]  │  ← FAB 胶囊形毛玻璃
└──────────────────────────────┘
```

组件清单：
- `Scaffold` — 根布局
- `TopAppBar` — 大标题（title="WallFlip"），actions 含设置 `IconButton`
- `LazyColumn` — 规则列表，item 为 Card
- `Card` + `textureBlur` — 每条规则
- `Switch` — 启用/停用
- `TextButton` — 「立即应用」
- `FloatingActionButton` + `textureBlur` — 新增

### 5.3 规则编辑页（RuleEditorScreen）

```
┌──────────────────────────────┐
│  ← 返回          新增规则   │  ← SmallTopAppBar
├──────────────────────────────┤
│  名称: [_________________]  │  ← TextField
│                              │
│  触发条件:                  │  ← 分组标题 SmallTitle
│  ┌─ BasicComponent ───────┐ │
│  │ 固定时间     [08:00]   │ │  ← 点击弹出 OverlayDialog
│  └────────────────────────┘ │    (NumberPicker 时/分)
│  ┌─ BasicComponent ───────┐ │
│  │ 日出         [+30 分]  │ │  ← 点击弹出偏移量 NumberPicker
│  └────────────────────────┘ │
│  ┌─ BasicComponent ───────┐ │
│  │ 日落         [  0 分]  │ │
│  └────────────────────────┘ │
│                              │
│  壁纸来源:                  │  ← 分组标题
│  ┌─ BasicComponent ───────┐ │
│  │ 本地图片    [选择图片] │ │
│  └────────────────────────┘ │
│  ┌─ BasicComponent ───────┐ │
│  │ 网络图片    [___URL___]│ │
│  └────────────────────────┘ │
│  ┌─ BasicComponent ───────┐ │
│  │ 纯色        [███████]  │ │  ← 点击进 ColorPicker
│  └────────────────────────┘ │
│                              │
│       [删除此规则]          │  ← TextButton (红色)
└──────────────────────────────┘
```

组件清单：
- `SmallTopAppBar` — 带返回箭头 + 标题 + 保存按钮
- `TextField` — 名称输入
- `SmallTitle` — 分组标题
- `BasicComponent` — 每行设置项（标题 + 右侧操作区）
- `OverlayDialog` — 时间选择器（内含 2 个 NumberPicker）
- `NumberPicker` — 时/分/偏移量选择
- `ColorPicker` — 纯色选择
- `TextButton` — 删除按钮

### 5.4 设置页（SettingsScreen）

```
┌──────────────────────────────┐
│  ← 返回           设置      │  ← SmallTopAppBar
├──────────────────────────────┤
│  主题                      │  ← ArrowPreference → 主题页
│  跟随系统                  │
├──────────────────────────────┤
│  位置                      │  ← 分组
│  手动设置经纬度    →       │  ← ArrowPreference → 输入页
│  当前位置: 已定位          │
├──────────────────────────────┤
│  通知                      │
│  壁纸切换通知      [Switch]│  ← SwitchPreference
│  下载失败通知      [Switch]│  ← SwitchPreference
├──────────────────────────────┤
│  其他                      │
│  关于              →       │  ← ArrowPreference → 关于页
└──────────────────────────────┘
```

组件清单：
- `SmallTopAppBar` — 带返回箭头 + 标题
- `ArrowPreference` — 带箭头的导航行
- `SwitchPreference` — 带开关的设置行

## 6. 组件速查表

| 场景 | 组件 | 包路径 |
|------|------|--------|
| 根布局 | `Scaffold` | `top.yukonga.miuix.kmp.basic.Scaffold` |
| 页面背景 | `Surface` | `top.yukonga.miuix.kmp.basic.Surface` |
| 卡片 | `Card` | `top.yukonga.miuix.kmp.basic.Card` |
| 按钮 | `Button`, `TextButton` | `top.yukonga.miuix.kmp.basic.Button` |
| 开关 | `Switch` | `top.yukonga.miuix.kmp.basic.Switch` |
| 文字输入 | `TextField` | `top.yukonga.miuix.kmp.basic.TextField` |
| 文字显示 | `Text` | `top.yukonga.miuix.kmp.basic.Text` |
| 顶部栏 | `TopAppBar`, `SmallTopAppBar` | `top.yukonga.miuix.kmp.basic.TopAppBar` |
| 浮动按钮 | `FloatingActionButton` | `top.yukonga.miuix.kmp.basic.FloatingActionButton` |
| 弹窗 | `OverlayDialog` | `top.yukonga.miuix.kmp.overlay.OverlayDialog` |
| 底部 Sheet | `OverlayBottomSheet` | `top.yukonga.miuix.kmp.overlay.OverlayBottomSheet` |
| 数字滚轮 | `NumberPicker` | `top.yukonga.miuix.kmp.basic.NumberPicker` |
| 颜色选择 | `ColorPicker` | `top.yukonga.miuix.kmp.basic.ColorPicker` |
| 设置行 | `BasicComponent` | `top.yukonga.miuix.kmp.basic.BasicComponent` |
| 设置开关行 | `SwitchPreference` | `top.yukonga.miuix.kmp.preference.SwitchPreference` |
| 设置导航行 | `ArrowPreference` | `top.yukonga.miuix.kmp.preference.ArrowPreference` |
| 分组标题 | `SmallTitle` | `top.yukonga.miuix.kmp.basic.SmallTitle` |
| 分割线 | `Divider` | `top.yukonga.miuix.kmp.basic.Divider` |
| 毛玻璃 | `textureBlur()` | `top.yukonga.miuix.kmp.blur.textureBlur` |
| 毛玻璃源 | `rememberLayerBackdrop()` | `top.yukonga.miuix.kmp.blur.rememberLayerBackdrop` |
| SN 圆角 | `miuixShape()` | `top.yukonga.miuix.kmp.theme.miuixShape` |
| 胶囊圆角 | `miuixCapsuleShape()` | `top.yukonga.miuix.kmp.theme.miuixCapsuleShape` |
| 非对称圆角 | `miuixUnevenShape()` | `top.yukonga.miuix.kmp.theme.miuixUnevenShape` |

## 7. 图标使用

使用 MIUIX 自带图标，禁止引入 Material Icons：

```kotlin
// ✅ 正确
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Sun
import top.yukonga.miuix.kmp.icon.extended.Moon
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Image
import top.yukonga.miuix.kmp.icon.extended.ColorPalette
import top.yukonga.miuix.kmp.icon.extended.Link

// ❌ 禁止
import androidx.compose.material.icons.Icons
```

## 8. 交互规范

### 8.1 按压反馈

- 可点击 Card：`pressFeedbackType = PressFeedbackType.Sink`
- Button：默认已带 Sink 反馈
- BasicComponent（`holdDownState = true`）：自动 Sink
- FAB：默认已含按压反馈

### 8.2 过度动画

- 页面切换使用 Navigation Compose 默认转场
- OverlayDialog 弹出使用默认淡入 + 缩放
- Switch 切换使用 MIUIX 内置动画（弹性回弹）
- NumberPicker 滚动使用 MIUIX 内置惯性滚动

### 8.3 空状态

规则列表为空时显示居中提示（用 `Text` + `body1` 样式）：
```
还没有换壁纸规则
点击右下角 + 创建第一条
```

### 8.4 加载状态

图片加载使用 Coil + 毛玻璃占位图，网络请求失败显示灰色破损图标占位。
