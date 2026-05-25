# CLAUDE.md

## 项目概述

WallFlip 是一款 Android 自动换壁纸应用，根据用户设定的固定时间或系统深浅色自动更换系统壁纸。UI 使用 MIUIX 组件库（HyperOS 设计规范），通过 miuix-blur 实现毛玻璃效果、miuix-shapes 实现平滑圆角。

## 技术栈

- **语言**: Kotlin
- **UI**: Jetpack Compose + MIUIX（HyperOS 设计语言）
- **视觉效果**: miuix-blur（毛玻璃/纹理模糊）、miuix-shapes（G2 连续平滑圆角）
- **最低 SDK**: 33 (Android 13)
- **构建**: Gradle 9.x + AGP + Kotlin 2.x
- **架构**: MVVM, 单 Activity, Compose Navigation
- **依赖管理**: 阿里云镜像

## MIUIX 模块依赖

| 模块 | 用途 |
|------|------|
| `miuix-ui` | 核心 UI 组件（Button, Card, Surface, Scaffold, Switch, TopAppBar 等） |
| `miuix-shapes` | 平滑圆角（SmoothRoundedCornerShape, SmoothCapsuleShape） |
| `miuix-blur` | 毛玻璃模糊效果（textureBlur / drawBackdrop） |
| `miuix-preference` | 设置页组件（SwitchPreference, ArrowPreference, CheckboxPreference） |
| `miuix-icons` | 扩展图标库 |

## 核心功能

1. 定时换壁纸：用户可设定具体时间（如 08:00、18:00）自动切换壁纸
2. 系统深浅色模式：跟随系统浅色/深色模式应用对应壁纸
3. 壁纸源管理：本地图片、网络图片、纯色/渐变
4. 多时段规则：支持创建多个换壁纸规则（如早晨/中午/傍晚/夜间各一套）
5. 手动切换：即时预览并应用壁纸

## 架构设计

```
app/src/main/java/com/xz/wallflip/
├── MainActivity.kt           # 单 Activity 入口，MiuixTheme + Scaffold
├── WallFlipApp.kt            # Application 类
├── data/
│   ├── model/                # 数据模型
│   │   ├── WallpaperRule     # 换壁纸规则（触发条件 + 壁纸源）
│   │   ├── WallpaperSource   # 壁纸来源 sealed class
│   │   └── TriggerCondition  # 触发条件 sealed class
│   ├── local/                # Room 数据库
│   │   ├── AppDatabase
│   │   ├── RuleDao
│   │   └── RuleEntity
│   ├── repository/
│   │   └── RuleRepository
├── domain/
│   ├── scheduler/            # 调度逻辑
│   │   └── WallpaperScheduler # AlarmManager + WorkManager
│   └── wallpaper/            # 壁纸设置
│       └── WallpaperSetter   # WallpaperManager 封装
├── ui/
│   ├── theme/                # 主题（使用 MiuixTheme）
│   ├── home/                 # 首页 - 规则列表
│   │   ├── HomeScreen        # Scaffold + FAB + 规则列表
│   │   └── HomeViewModel
│   ├── editor/               # 规则编辑页
│   │   ├── RuleEditorScreen  # TopAppBar + 表单
│   │   └── RuleEditorViewModel
│   ├── picker/               # 壁纸选择页
│   │   ├── WallpaperPickerScreen
│   │   └── WallpaperPickerViewModel
│   ├── settings/             # 设置页
│   │   ├── SettingsScreen    # ArrowPreference 等组件
│   │   └── SettingsViewModel
│   └── components/           # 通用组件
│       ├── TimePickerDialog  # OverlayDialog + NumberPicker
│       ├── WallpaperThumbnail # textureBlur 毛玻璃缩略图
│       └── RuleCard          # Card + blur 效果
└── util/
    └── PermissionHelper       # 权限处理
```

## 关键依赖

```toml
[versions]
room = "2.7.1"
work = "2.10.0"
coil = "3.1.0"
miuix = "1.0.0"  # MIUIX 核心（本地模块引用）

[libraries]
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
work-runtime = { module = "androidx.work:work-runtime-ktx", version.ref = "work" }
coil-compose = { module = "io.coil-kt.coil3:coil-compose", version.ref = "coil" }
miuix-ui = { module = "top.yukonga.miuix.kmp:miuix-ui", version.ref = "miuix" }
miuix-preference = { module = "top.yukonga.miuix.kmp:miuix-preference", version.ref = "miuix" }
miuix-shapes = { module = "top.yukonga.miuix.kmp:miuix-shapes", version.ref = "miuix" }
miuix-blur = { module = "top.yukonga.miuix.kmp:miuix-blur", version.ref = "miuix" }
miuix-icons = { module = "top.yukonga.miuix.kmp:miuix-icons", version.ref = "miuix" }
```

## 权限需求

- `android.permission.SET_WALLPAPER` — 设置壁纸（普通权限）
- `android.permission.SCHEDULE_EXACT_ALARM` — 精确闹钟（用于定时切换）
- `android.permission.POST_NOTIFICATIONS` — 通知权限（Android 13 运行时请求）
- `android.permission.INTERNET` — 网络图片加载*

## 数据库设计

### rules 表

| 字段 | 类型 | 说明 |
|------|------|------|
| id | INTEGER PK | 规则 ID |
| name | TEXT | 规则名称 |
| enabled | INTEGER | 是否启用 (0/1) |
| triggerType | TEXT | 触发类型: "fixed_time" / "system_theme" |
| triggerTime | TEXT | 定时时间 (HH:mm)，仅 fixed_time |
| wallpaperType | TEXT | 壁纸类型: "local" / "url" / "color" |
| wallpaperUri | TEXT | 本地图片 URI 或 URL |
| wallpaperColor | INTEGER | 纯色值 (ARGB) |
| sortOrder | INTEGER | 排序顺序 |
| createdAt | INTEGER | 创建时间戳 |

## MIUIX 组件使用约定

### 必须使用 MIUIX 组件的场景（禁止使用 Material3 替代）

| Material3 组件 | 替换为 MIUIX 组件 |
|---------------|-------------------|
| `MaterialTheme` / `md3.MaterialTheme` | `MiuixTheme` |
| `md3.Scaffold` | MIUIX `Scaffold` |
| `md3.TopAppBar` | MIUIX `TopAppBar` / `SmallTopAppBar` |
| `md3.FloatingActionButton` | MIUIX `FloatingActionButton` |
| `md3.Button` / `md3.TextButton` | MIUIX `Button` / `TextButton` |
| `md3.Card` | MIUIX `Card` |
| `md3.Surface` | MIUIX `Surface` |
| `md3.Switch` | MIUIX `Switch` |
| `md3.AlertDialog` | MIUIX `OverlayDialog`（需在 Scaffold 内） |
| `md3.Slider` | MIUIX `Slider` |
| `RoundedCornerShape` / `CircleShape` | `miuixShape()` / `miuixCapsuleShape()` |

### 图标使用约定（强制）

- **禁止使用 Material Icons**（`androidx.compose.material.icons.*`），所有图标必须使用 **MIUIX Icons**（`top.yukonga.miuix.kmp.icon.extended.*`）
- **粗细统一使用 Regular（中档）**，即 `MiuixIcons.Xxx`（等同于 `MiuixIcons.Regular.Xxx`）
- 导入方式：`import top.yukonga.miuix.kmp.icon.MiuixIcons` + `import top.yukonga.miuix.kmp.icon.extended.<Name>`
- 已记录的替换映射：

| Material Icons | MIUIX Icons |
|---------------|-------------|
| `Icons.AutoMirrored.Filled.ArrowBack` | `MiuixIcons.Back` |
| `Icons.Default.Add` | `MiuixIcons.Add` |
| `Icons.Default.Check` | `MiuixIcons.Ok` |
| `Icons.Default.Close` | `MiuixIcons.Close` |
| `Icons.Outlined.Wallpaper` | `MiuixIcons.Photos` |

### 毛玻璃效果（miuix-blur）

三步使用法：
```kotlin
// 1. 创建 backdrop 状态
val backdrop = rememberLayerBackdrop()

// 2. 内容容器标记为 backdrop 源
Box(Modifier.layerBackdrop(backdrop)) { /* 页面内容 */ }

// 3. 毛玻璃元素
Box(Modifier.textureBlur(
    backdrop = backdrop,
    shape = miuixShape(24.dp),
    blurRadius = 20f,
    colors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(Color.White.copy(alpha = 0.3f), BlurBlendMode.SrcOver)
        ),
        saturation = 1.5f
    )
))
```

### 平滑圆角（miuix-shapes）

- 统一圆角：`miuixShape(cornerRadius)` — 取决于 MiuixTheme.smoothRounding 自动选平滑版
- 胶囊形状：`miuixCapsuleShape()` — 自动 G2 连续曲率
- 非对称圆角：`miuixUnevenShape(topStart, topEnd, bottomEnd, bottomStart)` — RTL 感知

### 主题控制器

```kotlin
MiuixTheme(
    controller = rememberThemeController(
        initialColorSchemeMode = ColorSchemeMode.System
    )
) { /* content */ }
```

支持模式：System / Light / Dark / MonetSystem / MonetLight / MonetDark（Monet 即 Android 12+ 取色）。

## 核心逻辑

### 调度策略

两种场景使用不同机制：
- **精确定时**（如 08:00）：`AlarmManager.setExactAndAllowWhileIdle()` — 精确到分钟，Doze 模式下也能触发
- **系统深浅色**：监听配置变化，在系统浅色/深色模式切换时立即应用对应壁纸

### 壁纸设置

使用 `WallpaperManager.setBitmap()` / `setStream()` / `setResource()`。
Android 13+ 锁屏和桌面壁纸可独立设置（`WallpaperManager.FLAG_LOCK` / `FLAG_SYSTEM`）。

## 编码规范

- 单一 Activity 架构，Navigation Compose 管理页面跳转
- ViewModel + StateFlow 管理 UI 状态
- Room 作为本地持久化方案，TypeConverter 序列化 sealed class
- Coil 加载网络/本地图片
- MIUIX 组件作为 UI 第一选择，不引入 Material3 组件
- 所有圆角使用 `miuixShape()` / `miuixCapsuleShape()`，不直接使用 Material 圆角
- Overlay 组件（OverlayDialog、OverlayBottomSheet）必须在 Scaffold 内使用
- 毛玻璃效果统一使用 miuix-blur 的 `textureBlur` API
- 不使用通配符导入
- **页面内容容器必须显式设置 `.background(MiuixTheme.colorScheme.background)`**，否则 Card 的 `surfaceContainer` 与 Scaffold 的 `surface` 色值重叠，视觉层级消失

## 动画规范

**重要：实现任何动画前，必须先检查 `docs/transition-animations/` 目录中的可复用实现。**

该目录包含完整的 MIUIX 转场动画实现，涵盖：
- **导航转场**（NavDisplay.kt）：前进/返回/预测性返回动画，500ms NavTransitionEasing
- **对话框动画**（DialogContentLayout.kt）：大屏缩放+淡入，小屏垂直滑入，260ms 退出
- **底部抽屉动画**（BottomSheetContentLayout.kt）：folmeSpring 弹性动画，拖拽手势支持
- **弹窗动画**（MiuixPopupUtils.kt）：淡入淡出 + 遮罩层管理
- **自定义缓动**（NavTransitionEasing.kt）：基于弹簧物理模型的缓动曲线

详细参数和使用示例见 `docs/transition-animations/README.md`。优先复用这些实现以保证动画一致性和质量。

# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:
- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:
```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.

