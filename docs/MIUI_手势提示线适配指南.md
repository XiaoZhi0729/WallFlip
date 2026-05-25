# MIUI / HyperOS 全面屏手势提示线适配指南

> 基于小米官方文档 [全面屏手势提示线适配说明](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1629) 整理，补充 Jetpack Compose 实践方案。

---

## 一、背景

MIUI12 起引入"手势提示线"（gesture hint bar），位于屏幕底部虚拟键区域。在「设置 → 更多设置 → 全面屏」中可开关。

核心适配原则：**手势提示线的背景颜色需与页面整体背景保持一致**，避免底部出现一条突兀的色带。

两种适配思路：
1. **沉浸式虚拟键**：app 内容延伸到虚拟键区域，导航栏背景透明
2. **给虚拟键设置颜色**：导航栏不透明，手动匹配页面背景色

---

## 二、方案一：沉浸式导航栏（推荐）

适用于页面背景有纹理、渐变、图片、毛玻璃等复杂视觉的场景。

### 2.1 View 系统写法（官方示例）

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.test_layout)

    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT

    window.decorView.systemUiVisibility = (
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    )
}
```

### 2.2 Jetpack Compose 写法

```kotlin
// 在 Activity 中一次性设置
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 必须在 setContent 之前调用 enableEdgeToEdge
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            GleepTheme {
                // 内容会自动通过 WindowInsets 避开系统栏
                MainScreen()
            }
        }
    }
}
```

### 2.3 处理内容遮挡

沉浸式下系统栏会遮挡内容。官方推荐用 `fitsSystemWindows`，Compose 中用 `WindowInsets`。

**关键**：不要直接对整个页面加 padding，而是在需要避让的层级精确处理。

```kotlin
@Composable
fun MainScreen() {
    Scaffold(
        // Scaffold 默认处理了系统栏 insets
        // 如果底部有导航栏，它会自动上移
        bottomBar = { BottomNavBar() }
    ) { innerPadding ->
        // innerPadding 已包含状态栏 + 导航栏高度
        Content(modifier = Modifier.padding(innerPadding))
    }
}
```

对于没有 Scaffold 的页面，手动消费 insets：

```kotlin
@Composable
fun FullBleedImageScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 图片铺满屏幕（含导航栏区域）
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // 底部操作区需要避开导航栏
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()    // 仅在底部加导航栏 padding
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 按钮...
        }
    }
}
```

### 2.4 毛玻璃 / 半透明场景

Gleep 项目中涉及毛玻璃背景时，沉浸式导航栏会让底部内容自然透出，视觉一致性好。无需特殊处理，只要导航栏设为透明即可。

---

## 三、方案二：给导航栏设置颜色

适用于页面背景为纯色、底部有 Tab 栏等场景。

### 3.1 View 系统写法（官方示例）

```kotlin
window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
window.statusBarColor = Color.BLUE
window.navigationBarColor = Color.BLUE
```

### 3.2 Compose 写法

```kotlin
// 在需要时动态修改（如页面背景色变化时）
DisposableEffect(backgroundColor) {
    val window = (view.context as Activity).window
    window.navigationBarColor = backgroundColor
    onDispose { }
}
```

或结合 `enableEdgeToEdge` 使用不透明导航栏样式：

```kotlin
enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
    navigationBarStyle = SystemBarStyle.auto(
        lightScrim = Color.White,   // 浅色背景页面的导航栏色
        darkScrim = Color.Black     // 深色背景页面的导航栏色
    )
)
```

### 3.3 多页面适配

不同页面底色不同时，必须在页面切换时同步更新 `window.navigationBarColor`。推荐封装一个工具函数：

```kotlin
object NavigationBarColorHelper {
    fun setColor(activity: Activity, @ColorInt color: Int) {
        activity.window.navigationBarColor = color
    }

    fun setTransparent(activity: Activity) {
        activity.window.navigationBarColor = Color.TRANSPARENT
    }
}

// 在 Composable 中使用
@Composable
fun RememberNavBarColor(@ColorInt color: Int) {
    val activity = LocalContext.current as Activity
    DisposableEffect(color) {
        val previous = activity.window.navigationBarColor
        activity.window.navigationBarColor = color
        onDispose { activity.window.navigationBarColor = previous }
    }
}
```

---

## 四、深色模式适配

两个方案都需处理深色模式：

- **方案一（沉浸式）**：导航栏透明，无需额外处理；但需确保底部内容的对比度足够
- **方案二（着色）**：深色模式下需重新设置导航栏颜色，匹配深色背景

```kotlin
@Composable
fun rememberNavBarColorForTheme() {
    val isDark = isSystemInDarkTheme()
    val color = if (isDark) Color(0xFF1A1A1A) else Color.White

    RememberNavBarColor(color)
}
```

---

## 五、兼容性注意事项

| 情形 | 说明 |
|------|------|
| MIUI 12+ / HyperOS | 支持手势提示线，两种方案均有效 |
| 原生 Android 10+ | `FLAG_TRANSLUCENT_NAVIGATION` 表现为半透明而非全透明，用 `setNavigationBarColor(TRANSPARENT)` + flag 更可控 |
| 三键导航模式 | 导航栏区域较宽，沉浸式下按钮会叠在内容上，建议检测导航模式后降级为方案二 |
| 全面屏 + 隐藏提示线 | 用户关闭提示线后底部无视觉元素，方案一表现最佳 |

### 检测导航栏类型

```kotlin
fun Context.isGestureNavigation(): Boolean {
    val resources = this.resources
    val resId = resources.getIdentifier("config_navBarInteractionMode", "integer", "android")
    return if (resId > 0) {
        resources.getInteger(resId) == 2 // 2 = 手势导航
    } else {
        false
    }
}
```

---

## 六、决策速查

| 页面类型 | 推荐方案 | 核心操作 |
|---------|---------|---------|
| 有背景图/渐变/毛玻璃 | 方案一（沉浸式） | `enableEdgeToEdge` + 按需用 `navigationBarsPadding()` |
| 纯色背景 + 底部 Tab | 方案二（着色） | `window.navigationBarColor = 背景色` |
| 列表页（内容可滚动到底） | 方案一 | 列表最后一项加 `navigationBarsPadding()` |
| 视频播放全屏 | 方案一 | 全屏时隐藏系统栏 |
| 对话框 / BottomSheet | 跟随页面方案 | Compose 对话框默认处理 insets |

---

## 七、Gleep 项目建议

Gleep 主界面涉及毛玻璃卡片和深色模式，建议全局采用**方案一（沉浸式导航栏）**：

1. `MainActivity.onCreate` 中调用 `enableEdgeToEdge`，导航栏透明
2. 底部导航栏区域使用 `navigationBarsPadding()` 避免内容被遮挡
3. 毛玻璃背景自然会透过透明导航栏，视觉效果统一
4. 深色模式下无需额外处理，因为导航栏本身就是透明的
