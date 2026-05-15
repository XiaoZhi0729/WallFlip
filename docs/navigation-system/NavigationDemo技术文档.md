# NavigationDemo 技术文档

> 基于 Jetpack Compose 的声明式导航动画系统完整指南

---

## 第一章：概述和核心概念

### 1.1 NavigationDemo 简介

NavigationDemo 是一个完整的 Compose 导航动画系统，提供了三种高质量的页面转场动画类型。与传统的 Jetpack Navigation Compose 不同，NavigationDemo 采用声明式 API 设计，内置丰富的手势交互支持，并提供了开箱即用的预测性返回（Predictive Back）功能。

**核心特性**：
- **三种转场类型**：Swipe（滑动）、Zoom（缩放）、Stretch（拉伸）
- **手势交互**：边缘滑动返回、多点触控缩放/旋转、拖拽中断
- **预测性返回**：Android 13+ 原生手势支持，跟随手指实时预览
- **共享元素转场**：从源位置平滑过渡到目标位置
- **生命周期管理**：完整的页面生命周期控制（CREATED/STARTED/RESUMED/DESTROYED）
- **物理动画**：基于欠阻尼弹簧系统的自然缓动曲线

### 1.2 核心架构

NavigationDemo 的架构由三个核心组件构成：

#### 1.2.1 NavPath（导航栈管理器）

NavPath 负责管理导航栈状态，处理页面的 push/pop 操作，并创建对应的转场动画实例。

```kotlin
// 文件位置：pulsus/navigation/path/NavPath.kt

class NavPath<T : Any>(
    private val animationScope: CoroutineScope,
    val sharedTransitionState: ZoomNavTransitionState = ZoomNavTransitionState()
) {
    val states = mutableStateListOf<NavItemState<T>>()  // 导航栈
    val canGoBack: Boolean get() = states.size > 1      // 是否可以返回
    
    // 导航到新页面
    fun push(item: T, type: NavTransitionType, sharedKey: String? = null)
    
    // 返回上一页
    fun pop()
}
```

**关键职责**：
- 维护导航栈状态（`states: SnapshotStateList<NavItemState<T>>`）
- 根据转场类型创建对应的动画实例（SwipeNavTransition / ZoomNavTransition / StretchNavTransition）
- 管理共享元素状态（ZoomNavTransitionState）
- 防止并发导航冲突

#### 1.2.2 NavDisplay（UI 渲染器）

NavDisplay 负责渲染导航栈中的所有页面，管理页面生命周期，处理预测性返回手势，并应用转场动画效果。

```kotlin
// 文件位置：pulsus/navigation/ui/NavDisplay.kt

@Composable
fun <T : Any> NavDisplay(
    path: NavPath<T>,
    modifier: Modifier = Modifier,
    contentProvider: @Composable (T) -> Unit
) {
    // 渲染导航栈中的所有页面
    // 管理页面生命周期
    // 处理预测性返回手势
    // 应用转场动画和背景效果
}
```

**关键职责**：
- 渲染导航栈中的页面（仅渲染顶部两个页面以优化性能）
- 管理页面生命周期状态（顶层页面 RESUMED，背景页面 STARTED）
- 处理预测性返回手势（PredictiveBackHandler）
- 应用背景模糊和遮罩效果

#### 1.2.3 NavTransition（动画抽象）

NavTransition 是所有转场动画的抽象基类，定义了动画的生命周期和状态管理接口。

```kotlin
// 文件位置：pulsus/navigation/transition/NavTransition.kt

abstract class NavTransition {
    abstract val progress: Float                    // 动画进度 (0f-1f)
    abstract val modifier: Modifier                 // 手势处理 Modifier
    abstract val animationScope: CoroutineScope     // 动画协程作用域
    var appearance: NavItemAppearance               // 页面状态
    var isPredictiveBacking: Boolean                // 是否在预测性返回中
    
    abstract suspend fun enter()                    // 进入动画
    abstract suspend fun exit()                     // 退出动画
}
```

**三种具体实现**：
- **SwipeNavTransition**：滑动转场，支持四个方向（Up/Down/Left/Right）
- **ZoomNavTransition**：缩放转场，支持多点触控手势
- **StretchNavTransition**：拉伸转场，支持方向性展开

### 1.3 与 Jetpack Navigation Compose 的对比

| 特性 | Navigation Compose | NavigationDemo |
|------|-------------------|----------------|
| **API 风格** | 命令式（NavController.navigate()） | 声明式（NavPath.push()） |
| **路由定义** | 字符串路由 + 参数解析 | 类型安全的 sealed class |
| **动画配置** | enterTransition/exitTransition | NavTransitionType 枚举 |
| **手势返回** | 需要自定义实现 | 内置边缘手势检测 |
| **预测性返回** | 需要手动集成 | 自动启用，无需额外代码 |
| **共享元素** | SharedTransitionLayout + Modifier | NavSharedElement 组件 |
| **多点触控** | 不支持 | Zoom 转场原生支持 |
| **生命周期** | 依赖 Navigation 组件 | 独立的生命周期管理 |

### 1.4 适用场景

**推荐使用 NavigationDemo 的场景**：
- 需要高质量转场动画的应用（图片浏览、详情页、设置页）
- 需要共享元素转场的场景（卡片展开、图片放大）
- 需要手势交互的导航（边缘滑动、缩放返回）
- 需要预测性返回的现代 Android 应用

**不推荐使用的场景**：
- 复杂的多层级导航（建议使用 Navigation Compose）
- 需要深度链接和参数序列化的场景
- 需要与 ViewModel SavedStateHandle 深度集成的场景

### 1.5 项目结构

```
NavigationDemo/NavigationDemo/navigation/src/main/kotlin/pulsus/navigation/
├── path/
│   └── NavPath.kt                    # 导航栈管理
├── ui/
│   ├── NavDisplay.kt                 # UI 渲染和预测性返回
│   └── NavSharedElement.kt           # 共享元素组件
├── transition/
│   ├── NavTransition.kt              # 动画抽象基类
│   ├── NavTransitionType.kt          # 转场类型枚举
│   ├── NavAnimationSpecs.kt          # 动画参数配置
│   ├── swipe/
│   │   └── SwipeNavTransition.kt     # 滑动转场实现
│   ├── zoom/
│   │   ├── ZoomNavTransition.kt      # 缩放转场实现
│   │   └── ZoomNavTransitionState.kt # 共享元素状态管理
│   └── stretch/
│       └── StretchNavTransition.kt   # 拉伸转场实现
└── animation/
    └── NavTransitionEasing.kt        # 自定义缓动曲线
```

### 1.6 关键文件索引

| 文件 | 路径 | 关键行号 | 说明 |
|------|------|---------|------|
| NavPath.kt | `pulsus/navigation/path/` | 20-158 | 导航栈管理核心逻辑 |
| NavDisplay.kt | `pulsus/navigation/ui/` | 71-346 | UI 渲染和预测性返回 |
| SwipeNavTransition.kt | `pulsus/navigation/transition/swipe/` | 28-296 | 滑动转场完整实现 |
| ZoomNavTransition.kt | `pulsus/navigation/transition/zoom/` | 32-594 | 缩放转场完整实现 |
| StretchNavTransition.kt | `pulsus/navigation/transition/stretch/` | 36-422 | 拉伸转场完整实现 |
| NavSharedElement.kt | `pulsus/navigation/ui/` | 20-69 | 共享元素注册和追踪 |
| MainActivity.kt | `com/navigation/demo/` | 1-674 | 完整使用示例 |

---

## 第二章：快速开始

### 2.1 最小可用示例

以下是一个完整的最小可用示例，展示如何在 4 步内集成 NavigationDemo：

```kotlin
package com.example.myapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import pulsus.navigation.path.NavPath
import pulsus.navigation.transition.NavTransitionType
import pulsus.navigation.ui.NavDisplay

// 步骤 1：定义导航目标（使用 sealed class 保证类型安全）
sealed class Screen {
    data object Home : Screen()
    data class Detail(val id: Int) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                // 步骤 2：创建导航路径
                val scope = rememberCoroutineScope()
                val navPath = remember {
                    NavPath<Screen>(scope).apply {
                        // 初始化根页面
                        push(Screen.Home, NavTransitionType.SwipeRight)
                    }
                }
                
                // 处理系统返回键
                BackHandler(enabled = navPath.canGoBack) {
                    navPath.pop()
                }
                
                // 步骤 3：渲染导航容器
                NavDisplay(path = navPath) { screen ->
                    // 步骤 4：根据导航目标渲染对应页面
                    when (screen) {
                        is Screen.Home -> HomeScreen(
                            onNavigateToDetail = { id ->
                                navPath.push(Screen.Detail(id), NavTransitionType.SwipeRight)
                            }
                        )
                        is Screen.Detail -> DetailScreen(
                            id = screen.id,
                            onBack = { navPath.pop() }
                        )
                    }
                }
            }
        }
    }
}

// 首页
@Composable
fun HomeScreen(onNavigateToDetail: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("首页", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { onNavigateToDetail(1) }) {
                Text("查看详情 #1")
            }
        }
    }
}

// 详情页
@Composable
fun DetailScreen(id: Int, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("详情页 #$id", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBack) {
                Text("返回")
            }
        }
    }
}
```

**代码说明**：
1. **定义导航目标**：使用 `sealed class` 定义所有可能的页面，支持携带参数（如 `Detail(val id: Int)`）
2. **创建导航路径**：使用 `NavPath<Screen>(scope)` 创建导航管理器，并初始化根页面
3. **渲染导航容器**：使用 `NavDisplay` 组件渲染导航栈中的页面
4. **页面路由**：在 `NavDisplay` 的 lambda 中根据 `screen` 类型渲染对应的 Composable

### 2.2 基础导航操作

#### 2.2.1 前进导航（push）

```kotlin
// 基础用法
navPath.push(Screen.Detail(id = 1), NavTransitionType.SwipeRight)

// 带共享元素的导航
navPath.push(
    item = Screen.Detail(id = 1),
    type = NavTransitionType.Zoom,
    sharedKey = "hero_image_1"  // 共享元素的唯一标识
)
```

**参数说明**：
- `item: T` - 导航目标，必须是 `NavPath<T>` 泛型类型的实例
- `type: NavTransitionType` - 转场动画类型（详见第三、四、五章）
- `sharedKey: String?` - 可选的共享元素标识（用于 Zoom 和 Stretch 转场）

#### 2.2.2 返回导航（pop）

```kotlin
// 返回上一页
navPath.pop()

// 检查是否可以返回
if (navPath.canGoBack) {
    navPath.pop()
}
```

**注意事项**：
- 当导航栈只有一个页面时，`canGoBack` 返回 `false`
- 调用 `pop()` 时会自动触发退出动画
- 系统返回键需要手动绑定到 `pop()` 操作（使用 `BackHandler`）

#### 2.2.3 系统返回键处理

```kotlin
// 方式 1：使用 BackHandler（推荐）
BackHandler(enabled = navPath.canGoBack) {
    navPath.pop()
}

// 方式 2：在 Activity 中重写 onBackPressed（不推荐）
override fun onBackPressed() {
    if (navPath.canGoBack) {
        navPath.pop()
    } else {
        super.onBackPressed()
    }
}
```

### 2.3 转场类型快速选择

| 转场类型 | 使用场景 | 是否需要共享元素 |
|---------|---------|----------------|
| `SwipeRight` | 标准页面导航（从右向左） | 否 |
| `SwipeLeft` | 标准页面导航（从左向右） | 否 |
| `SwipeUp` | 底部弹出页面 | 否 |
| `SwipeDown` | 顶部下拉页面 | 否 |
| `Zoom` | 图片/卡片详情页 | 可选（推荐使用） |
| `StretchUp` | 从底部元素展开 | **必须** |
| `StretchDown` | 从顶部元素展开 | **必须** |
| `StretchLeft` | 从左侧元素展开 | **必须** |
| `StretchRight` | 从右侧元素展开 | **必须** |

### 2.4 CompositionLocal 传递导航实例

在复杂的页面结构中，可以使用 `CompositionLocal` 传递导航实例，避免层层传递参数：

```kotlin
// 定义 CompositionLocal
val LocalNavPath = compositionLocalOf<NavPath<Screen>> {
    error("No NavPath provided")
}

// 在根组件提供实例
CompositionLocalProvider(LocalNavPath provides navPath) {
    NavDisplay(path = navPath) { screen ->
        // 页面内容
    }
}

// 在子组件中使用
@Composable
fun SomeDeepComponent() {
    val nav = LocalNavPath.current
    Button(onClick = { nav.push(Screen.Detail(1), NavTransitionType.SwipeRight) }) {
        Text("导航到详情")
    }
}
```

**参考实现**：`MainActivity.kt` 第 34-70 行

### 2.5 完整示例项目

NavigationDemo 提供了一个完整的示例项目，展示了所有三种转场类型的使用方法：

**文件位置**：`NavigationDemo/app/src/main/kotlin/com/navigation/demo/MainActivity.kt`

**示例包含**：
- 三种转场类型的切换演示（Swipe / Zoom / Stretch）
- 共享元素转场的使用示例
- 多级导航的处理（Home → Detail → DeepPage）
- 手势交互的完整展示

---

## 第三章：Swipe 转场详解

### 3.1 Swipe 转场概述

Swipe 转场是最常用的页面导航动画，新页面从指定方向滑入，背景页面应用视差效果。支持边缘手势返回，提供流畅的原生体验。

**核心特性**：
- **四个方向**：SwipeUp / SwipeDown / SwipeLeft / SwipeRight
- **边缘手势**：50dp 触发区域，从屏幕边缘滑动返回
- **视差效果**：背景页面移动 25% 距离，增强层次感
- **速度追踪**：支持快速滑动（velocity > 0.5f 即可触发返回）
- **动态圆角**：转场期间显示设备圆角，增强沉浸感
- **阴影效果**：25dp 阴影深度，突出前景页面

**文件位置**：`pulsus/navigation/transition/swipe/SwipeNavTransition.kt`（第 28-296 行）

### 3.2 基础用法

```kotlin
// 从右向左滑入（最常用）
navPath.push(Screen.Detail(1), NavTransitionType.SwipeRight)

// 从左向右滑入
navPath.push(Screen.Detail(1), NavTransitionType.SwipeLeft)

// 从下向上滑入（底部弹出）
navPath.push(Screen.Detail(1), NavTransitionType.SwipeUp)

// 从上向下滑入（顶部下拉）
navPath.push(Screen.Detail(1), NavTransitionType.SwipeDown)
```

**手势返回**：
- 从屏幕**左边缘**向右滑动 → 返回（SwipeRight 转场）
- 从屏幕**右边缘**向左滑动 → 返回（SwipeLeft 转场）
- 从屏幕**顶部边缘**向下滑动 → 返回（SwipeDown 转场）
- 从屏幕**底部边缘**向上滑动 → 返回（SwipeUp 转场）

### 3.3 边缘手势检测

Swipe 转场使用 50dp 的边缘触发区域，只有从边缘开始的滑动才会触发返回动画。

```kotlin
// 源码：SwipeNavTransition.kt 第 48-68 行
override val modifier: Modifier = Modifier.pointerInput(direction) {
    val edgeWidthPx = 50.dp.toPx()  // 边缘触发区域宽度
    
    detectHorizontalDragGestures(
        onDragStart = { offset ->
            // 检测是否在边缘区域
            val isValidEdge = if (direction == NavDirection.Right) {
                offset.x <= edgeWidthPx  // 左边缘
            } else {
                offset.x >= size.width - edgeWidthPx  // 右边缘
            }
            
            if (isValidEdge && appearance == NavItemAppearance.Entered) {
                activeDrag = true  // 激活拖拽
                velocityTracker.resetTracking()  // 重置速度追踪
                expandedCornerAnim.snapTo(1f)  // 立即显示圆角
            }
        },
        onHorizontalDrag = { change, dragAmount ->
            // 实时更新进度
            val delta = (dragAmount * sign) / size.width
            val newProgress = (progressAnim.value + delta).coerceIn(0f, 1f)
            progressAnim.snapTo(newProgress)
        }
    )
}
```

**边缘检测逻辑**：
- **SwipeRight**：检测左边缘（`offset.x <= 50dp`）
- **SwipeLeft**：检测右边缘（`offset.x >= width - 50dp`）
- **SwipeUp**：检测底部边缘（`offset.y >= height - 50dp`）
- **SwipeDown**：检测顶部边缘（`offset.y <= 50dp`）

### 3.4 速度追踪和退出判断

Swipe 转场使用 `VelocityTracker` 追踪手势速度，支持快速滑动触发返回。

```kotlin
// 源码：SwipeNavTransition.kt 第 70-88 行
onDragEnd = {
    if (activeDrag) {
        activeDrag = false
        
        // 计算速度
        val velocityX = velocityTracker.calculateVelocity().x
        val sign = if (direction == NavDirection.Right) 1f else -1f
        val progressVelocity = (velocityX * sign) / size.width
        
        // 退出判断：进度 > 15% 或 速度 > 0.5f
        if (progressAnim.value > 0.15f || progressVelocity > 0.5f) {
            exitVelocity = progressVelocity.coerceAtLeast(0f)
            exit()  // 触发退出动画
        } else {
            // 恢复到初始状态
            progressAnim.animateTo(0f, NavAnimationSpecs.Default.swipeEnter)
            expandedCornerAnim.animateTo(0f, tween(150))
        }
    }
}
```

**退出条件**（满足任一即可）：
1. **进度阈值**：`progress > 0.15f`（滑动超过 15% 屏幕宽度）
2. **速度阈值**：`velocity > 0.5f`（快速滑动）

### 3.5 视差效果

背景页面应用 25% 的视差移动，增强层次感和深度感。

```kotlin
// 源码：SwipeNavTransition.kt 第 219-247 行
@Composable
override fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progressAnim.value.coerceIn(0f, 1f)
                
                // 视差计算：背景移动 25% 距离
                val parallax = (p - 1f) * 0.25f
                
                when (direction) {
                    NavDirection.Right -> translationX = size.width * parallax
                    NavDirection.Left -> translationX = -size.width * parallax
                    NavDirection.Up -> translationY = -size.height * parallax
                    NavDirection.Down -> translationY = size.height * parallax
                }
            }
    ) {
        content()
        
        // 遮罩层：alpha 从 0.4 渐变到 0
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - p) * 0.4f }
                .background(Color.Black)
        )
    }
}
```

**视差效果说明**：
- 前景页面移动 100% 距离（从屏幕外滑入）
- 背景页面移动 25% 距离（轻微跟随）
- 遮罩层透明度从 0.4 渐变到 0（背景逐渐变亮）

### 3.6 动态圆角和阴影

转场期间，前景页面显示设备圆角和阴影效果，增强沉浸感。

```kotlin
// 源码：SwipeNavTransition.kt 第 176-217 行
@Composable
override fun Content(topProgress: Float, content: @Composable () -> Unit) {
    val maxCornerPx = rememberDeviceCornerRadiusPx()  // 获取设备圆角半径
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progressAnim.value.coerceIn(0f, 1f)
                
                // 平移动画
                when (direction) {
                    NavDirection.Right -> translationX = size.width * p
                    NavDirection.Left -> translationX = -size.width * p
                    NavDirection.Up -> translationY = -size.height * p
                    NavDirection.Down -> translationY = size.height * p
                }
                
                // 圆角动画：从设备圆角渐变到 0
                val currentRatio = expandedCornerAnim.value.coerceIn(0f, 1f)
                val currentRadiusPx = currentRatio * maxCornerPx
                
                if (p > 0f || currentRadiusPx > 0f) {
                    // 显示阴影和圆角
                    shadowElevation = 25.dp.toPx()
                    spotShadowColor = Color.Black.copy(alpha = 0.60f)
                    ambientShadowColor = Color.Black.copy(alpha = 0.40f)
                    shape = RoundedCornerShape(currentRadiusPx)
                    clip = true
                } else {
                    // 完全进入后移除效果
                    clip = false
                    shadowElevation = 0f
                }
            }
    ) { 
        content() 
    }
}
```

**圆角动画时序**：
1. **拖拽开始**：`expandedCornerAnim.snapTo(1f)` → 立即显示设备圆角
2. **进入动画**：`expandedCornerAnim.animateTo(0f, tween(150ms))` → 圆角渐变到 0
3. **退出动画**：`expandedCornerAnim.animateTo(1f, tween(100ms))` → 圆角渐变到设备圆角

### 3.7 动画参数

```kotlin
// 源码：NavAnimationSpecs.kt
data class NavAnimationSpecs(
    val swipeEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,  // 无回弹
        stiffness = 300f                              // 刚度
    ),
    val swipeExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    )
)
```

**动画时长**：约 300-500ms（取决于初始速度）

### 3.8 完整使用示例

```kotlin
@Composable
fun SwipeDemo() {
    val scope = rememberCoroutineScope()
    val navPath = remember {
        NavPath<Screen>(scope).apply {
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }
    
    BackHandler(enabled = navPath.canGoBack) {
        navPath.pop()
    }
    
    NavDisplay(path = navPath) { screen ->
        when (screen) {
            is Screen.Home -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF5F5F5)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("首页", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // 从右向左滑入
                        Button(onClick = {
                            navPath.push(Screen.Detail(1), NavTransitionType.SwipeRight)
                        }) {
                            Text("SwipeRight 转场")
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // 从下向上滑入
                        Button(onClick = {
                            navPath.push(Screen.Detail(2), NavTransitionType.SwipeUp)
                        }) {
                            Text("SwipeUp 转场")
                        }
                    }
                }
            }
            is Screen.Detail -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("详情页 #${screen.id}", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(24.dp))
                        Text("从屏幕边缘向内滑动即可返回", color = Color.Gray)
                    }
                }
            }
        }
    }
}
```

### 3.9 注意事项

1. **边缘手势冲突**：如果页面内有横向滚动组件（如 HorizontalPager），可能与边缘手势冲突。建议在滚动组件上使用 `Modifier.pointerInput` 消费事件。

2. **方向选择**：
   - 标准页面导航：使用 `SwipeRight`（从右向左）
   - 底部弹出页面：使用 `SwipeUp`（从下向上）
   - 避免使用 `SwipeLeft` 和 `SwipeDown`（不符合用户习惯）

3. **性能优化**：Swipe 转场使用 `graphicsLayer` 实现，性能开销较小，适合频繁导航的场景。

---

## 第四章：Zoom 转场详解

### 4.1 Zoom 转场概述

Zoom 转场是最具交互性的转场类型，支持多点触控缩放、旋转、平移等手势操作。特别适合图片详情、卡片展开等需要共享元素的场景。

**核心特性**：
- **多维手势**：单指平移、双指缩放、双指旋转
- **软边界阻尼**：距离越远阻力越大，提供自然的物理反馈
- **退出条件**：缩放 < 0.85 或 偏移 > 30% 短边即可返回
- **飞出动画**：无共享元素时，页面飞出屏幕外
- **背景效果**：模糊 25px + 遮罩 0.4-0.6 alpha
- **共享元素**：从源位置平滑过渡到全屏

**文件位置**：`pulsus/navigation/transition/zoom/ZoomNavTransition.kt`（第 32-594 行）

### 4.2 基础用法

```kotlin
// 基础 Zoom 转场（无共享元素）
navPath.push(
    item = Screen.Detail(id),
    type = NavTransitionType.Zoom
)

// 带共享元素的 Zoom 转场（推荐）
navPath.push(
    item = Screen.Detail(id),
    type = NavTransitionType.Zoom,
    sharedKey = "hero_image_$id"  // 与 NavSharedElement 的 key 对应
)
```

**手势交互**：
- **单指平移**：拖动页面（20px 激活阈值）
- **双指缩放**：捏合缩小/张开放大（范围：0.5f - 2.0f）
- **双指旋转**：旋转页面
- **退出手势**：捏小到 0.85 以下或拖远超过 30% 短边

### 4.3 多点触控手势处理

Zoom 转场实现了完整的多点触控手势识别系统。

```kotlin
// 源码：ZoomNavTransition.kt 第 60-180 行
override val modifier: Modifier = Modifier.pointerInput(Unit) {
    val safeShortSide = minOf(screenWidth, screenHeight)
    
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        
        // 初始化手势状态
        var pinchScale = scaleAnim.value        // 缩放比例
        var gestureRotation = rotAnim.value     // 旋转角度
        var gestureOffset = Offset(offsetXAnim.value, offsetYAnim.value)  // 偏移量
        var lastCentroid = firstDown.position   // 上一次的中心点
        var totalPan = 0f                       // 累计平移距离
        var gestureActive = false               // 手势是否激活
        
        loop@ while (true) {
            val event = awaitPointerEvent()
            val active = event.changes.filter { it.pressed }
            if (active.isEmpty()) break@loop
            
            val count = active.size
            val centroid = active.fold(Offset.Zero) { acc, c -> 
                acc + c.position 
            } / count.toFloat()
            
            // 双指缩放和旋转
            if (count >= 2) {
                val span = (active[0].position - active[1].position).getDistance()
                val angle = atan2(
                    (active[1].position.y - active[0].position.y).toDouble(),
                    (active[1].position.x - active[0].position.x).toDouble()
                ) * (180.0 / PI)
                
                if (lastSpan > 0f) {
                    val spanRatio = span / lastSpan
                    // 缩放范围限制：0.5f - 2.0f
                    pinchScale = (pinchScale * spanRatio).coerceIn(0.5f, 2.0f)
                }
                
                // 旋转角度归一化（-180° ~ 180°）
                var rotDelta = angle - lastAngle
                if (rotDelta > 180f) rotDelta -= 360f
                if (rotDelta < -180f) rotDelta += 360f
                gestureRotation += rotDelta
                
                lastSpan = span
                lastAngle = angle
            }
            
            // 激活阈值：平移 > 20px 或 双指触控
            if (!gestureActive && (totalPan > 20f || count >= 2)) {
                gestureActive = true
                expandedCornerAnim.snapTo(1f)  // 显示圆角
            }
            
            // 平移处理（带阻尼）
            if (gestureActive) {
                val panDelta = centroid - lastCentroid
                lastCentroid = centroid
                totalPan += panDelta.getDistance()
                
                // 软边界阻尼计算
                val softRadius = safeShortSide * 0.30f
                val dist = gestureOffset.getDistance()
                val factor = (softRadius / (softRadius + dist * 0.7f)).coerceIn(0.15f, 1.0f)
                gestureOffset += panDelta * factor  // 应用阻尼
                
                // 实时更新动画状态
                scaleAnim.snapTo(pinchScale)
                rotAnim.snapTo(gestureRotation)
                offsetXAnim.snapTo(gestureOffset.x)
                offsetYAnim.snapTo(gestureOffset.y)
            }
        }
    }
}
```

**手势识别要点**：
1. **激活阈值**：平移 > 20px 或双指触控才激活手势
2. **缩放限制**：0.5f - 2.0f（防止过度缩放）
3. **旋转归一化**：角度差超过 180° 时自动归一化
4. **阻尼系数**：`factor = softRadius / (softRadius + dist * 0.7f)`

### 4.4 软边界阻尼算法

Zoom 转场使用软边界阻尼算法，距离越远阻力越大，提供自然的物理反馈。

```kotlin
// 源码：ZoomNavTransition.kt 第 142-145 行
val softRadius = safeShortSide * 0.30f  // 软边界半径（30% 短边）
val dist = gestureOffset.getDistance()   // 当前偏移距离
val factor = (softRadius / (softRadius + dist * 0.7f)).coerceIn(0.15f, 1.0f)
gestureOffset += panDelta * factor       // 应用阻尼
```

**阻尼曲线**：
- 距离 = 0：factor = 1.0（无阻力）
- 距离 = softRadius：factor ≈ 0.59（中等阻力）
- 距离 = 2 * softRadius：factor ≈ 0.37（高阻力）
- 距离 → ∞：factor → 0.15（最大阻力）

**物理意义**：模拟弹性边界，越拉越难拉，但永远不会完全停止。

### 4.5 退出条件判断

Zoom 转场支持两种退出条件，满足任一即可触发返回。

```kotlin
// 源码：ZoomNavTransition.kt 第 182-225 行
if (gestureActive) {
    val exitDist = safeShortSide * 0.30f  // 退出距离阈值
    
    // 退出条件：缩放 < 0.85 或 偏移 > 30% 短边
    val shouldBack = pinchScale < 0.85f || gestureOffset.getDistance() > exitDist
    
    if (shouldBack) {
        // 判断是否有共享元素
        val topRect = sharedElementKey?.let { 
            sharedState.sharedElementRects[it] 
        }
        
        if (topRect != null) {
            // 有共享元素：回到源位置
            scaleAnim.animateTo(1f, NavAnimationSpecs.Default.zoomExit)
            rotAnim.animateTo(0f, NavAnimationSpecs.Default.zoomExit)
            offsetXAnim.animateTo(0f, NavAnimationSpecs.Default.zoomExit)
            offsetYAnim.animateTo(0f, NavAnimationSpecs.Default.zoomExit)
        } else {
            // 无共享元素：飞出屏幕
            val norm = gestureOffset / gestureOffset.getDistance()
            val flyOffset = gestureOffset + norm * (safeShortSide * 0.22f)
            
            scaleAnim.animateTo(scaleAnim.value * 0.88f, NavAnimationSpecs.Default.zoomExit)
            offsetXAnim.animateTo(flyOffset.x, NavAnimationSpecs.Default.zoomExit)
            offsetYAnim.animateTo(flyOffset.y, NavAnimationSpecs.Default.zoomExit)
        }
        exit()
    } else {
        // 未达到退出条件：恢复到初始状态
        scaleAnim.animateTo(1f, NavAnimationSpecs.Default.zoomEnter)
        rotAnim.animateTo(0f, NavAnimationSpecs.Default.zoomEnter)
        offsetXAnim.animateTo(0f, NavAnimationSpecs.Default.zoomEnter)
        offsetYAnim.animateTo(0f, NavAnimationSpecs.Default.zoomEnter)
        expandedCornerAnim.animateTo(0f, tween(150))
    }
}
```

**退出条件**：
1. **缩放退出**：`pinchScale < 0.85f`（捏小到 85% 以下）
2. **拖拽退出**：`offset.getDistance() > 30% 短边`（拖远超过阈值）

**退出动画**：
- **有共享元素**：回到源位置（scale/rotation/offset 归零）
- **无共享元素**：飞出屏幕（沿拖拽方向继续移动 22% 短边）

### 4.6 共享元素转场

Zoom 转场的共享元素从源位置平滑过渡到全屏，支持位置、尺寸、圆角的插值。

```kotlin
// 使用示例：在源页面标记共享元素
NavSharedElement(
    key = "hero_image_$id",
    cornerRadius = 12.dp,
    modifier = Modifier
        .size(100.dp)
        .clickable {
            navPath.push(
                item = Screen.Detail(id),
                type = NavTransitionType.Zoom,
                sharedKey = "hero_image_$id"  // 传递相同的 key
            )
        }
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = Modifier.fillMaxSize()
    )
}

// 目标页面自动全屏展开，无需额外代码
```

**共享元素插值**（详见第六章）：
- **位置插值**：从源矩形中心点到屏幕中心点
- **尺寸插值**：从源矩形尺寸到屏幕尺寸
- **圆角插值**：从源圆角到设备圆角

### 4.7 背景模糊和遮罩

Zoom 转场的背景页面应用模糊和遮罩效果，突出前景内容。

```kotlin
// 源码：ZoomNavTransition.kt 第 450-490 行
@Composable
override fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        
        // 遮罩层：alpha 从 0.4 渐变到 0.6
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progressAnim.value.coerceIn(0f, 1f)
                    alpha = 0.4f + (1f - p) * 0.2f  // 0.4 → 0.6
                }
                .background(Color.Black)
        )
    }
}
```

**背景效果**：
- **模糊半径**：25px（需要 miuix-blur 支持）
- **遮罩透明度**：0.4 → 0.6（进入时逐渐变暗）

### 4.8 动画参数

```kotlin
// 源码：NavAnimationSpecs.kt
data class NavAnimationSpecs(
    val zoomEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val zoomExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    )
)
```

**动画时长**：约 300-500ms（取决于初始速度）

### 4.9 完整使用示例

```kotlin
@Composable
fun ZoomDemo() {
    val scope = rememberCoroutineScope()
    val navPath = remember {
        NavPath<Screen>(scope).apply {
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }
    
    BackHandler(enabled = navPath.canGoBack) {
        navPath.pop()
    }
    
    NavDisplay(path = navPath) { screen ->
        when (screen) {
            is Screen.Home -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(20) { index ->
                        // 每个卡片都是共享元素
                        NavSharedElement(
                            key = "image_$index",
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable {
                                    navPath.push(
                                        item = Screen.Detail(index),
                                        type = NavTransitionType.Zoom,
                                        sharedKey = "image_$index"
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Color(
                                            red = (index * 30) % 255,
                                            green = (index * 60) % 255,
                                            blue = (index * 90) % 255
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$index",
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            is Screen.Detail -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "图片 #${screen.id}",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "捏小或拖远即可返回",
                            color = Color.Gray,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
```

### 4.10 注意事项

1. **共享元素推荐**：Zoom 转场强烈建议配合共享元素使用，否则退出动画会显得突兀（飞出屏幕）。

2. **手势冲突**：如果详情页包含可滚动内容，建议在滚动组件上使用 `Modifier.pointerInput` 消费事件，避免与 Zoom 手势冲突。

3. **性能考虑**：Zoom 转场使用 `graphicsLayer` 的 `scale`、`rotation`、`translation` 属性，性能开销较小。但如果页面内容复杂，建议在手势激活时暂停动画或降低渲染质量。

4. **多点触控支持**：Zoom 转场完整支持多点触控，但在某些设备上可能存在触控延迟。建议在真机上测试手势响应性。

---

## 第五章：Stretch 转场详解

### 5.1 Stretch 转场概述

Stretch 转场是一种方向性拉伸动画，共享元素从源位置沿指定方向展开到全屏。特别适合底部卡片、侧边栏等需要方向性展开的场景。

**核心特性**：
- **方向性拉伸**：支持四个方向（Up / Down / Left / Right）
- **统一缩放**：保持宽高比的缩放，避免变形
- **方向性裁剪**：根据方向裁剪可见区域，实现从边缘展开的效果
- **必须配合共享元素**：Stretch 转场依赖共享元素的位置信息
- **手势拖拽**：支持拖拽中断返回（阈值 30%）
- **阴影效果**：25dp 阴影深度，随进度渐变

**文件位置**：`pulsus/navigation/transition/stretch/StretchNavTransition.kt`（第 36-422 行）

### 5.2 基础用法

```kotlin
// Stretch 转场必须提供 sharedKey
NavSharedElement(
    key = "bottom_sheet",
    cornerRadius = 16.dp,
    modifier = Modifier
        .fillMaxWidth()
        .height(200.dp)
        .align(Alignment.BottomCenter)
        .clickable {
            navPath.push(
                item = Screen.Detail(id),
                type = NavTransitionType.StretchUp,  // 从底部向上展开
                sharedKey = "bottom_sheet"
            )
        }
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Text("点击展开", modifier = Modifier.align(Alignment.Center))
    }
}
```

**四个方向**：
- `StretchUp`：从底部向上展开（最常用）
- `StretchDown`：从顶部向下展开
- `StretchLeft`：从右侧向左展开
- `StretchRight`：从左侧向右展开

**注意**：如果不提供 `sharedKey`，Stretch 转场会降级为普通的 Swipe 转场。

### 5.3 统一缩放计算

Stretch 转场使用统一缩放算法，保持内容宽高比不变形。

```kotlin
// 源码：StretchNavTransition.kt 第 174-191 行
graphicsLayer {
    // 源矩形和目标矩形
    val startW = topRect.width
    val startH = topRect.height
    val endW = size.width
    val endH = size.height
    
    // 当前尺寸插值
    val t = 1f - topProgress  // 进度（0 → 1）
    val curW = startW + (endW - startW) * t
    val curH = startH + (endH - startH) * t
    
    // 统一缩放：取宽高比例的最大值
    val uniformScale = maxOf(curW / endW, curH / endH)
    scaleX = uniformScale
    scaleY = uniformScale
}
```

**统一缩放原理**：
- 计算当前尺寸相对于目标尺寸的宽度比和高度比
- 取两者的最大值作为统一缩放比例
- 确保内容完全覆盖目标区域，不会出现空白

**示例**：
- 源尺寸：100x200，目标尺寸：400x800
- 进度 50% 时：当前尺寸 = 250x500
- 宽度比 = 250/400 = 0.625，高度比 = 500/800 = 0.625
- 统一缩放 = max(0.625, 0.625) = 0.625

### 5.4 方向性裁剪

Stretch 转场根据方向裁剪可见区域，实现从边缘展开的效果。

```kotlin
// 源码：StretchNavTransition.kt 第 206-232 行
// 计算裁剪区域
val clipW = curW / uniformScale  // 裁剪宽度
val clipH = curH / uniformScale  // 裁剪高度
var clipLeft = (endW - clipW) / 2f  // 默认居中
var clipTop = (endH - clipH) / 2f

// 根据方向调整裁剪和平移
when (direction) {
    NavDirection.Up -> {
        translationX = curCx - endCx
        translationY = targetTop - currentTop
        clipTop = 0f  // 从顶部裁剪
    }
    NavDirection.Down -> {
        translationX = curCx - endCx
        translationY = targetBottom - currentBottom
        clipTop = endH - clipH  // 从底部裁剪
    }
    NavDirection.Left -> {
        translationX = targetLeft - currentLeft
        translationY = curCy - endCy
        clipLeft = 0f  // 从左侧裁剪
    }
    NavDirection.Right -> {
        translationX = targetRight - currentRight
        translationY = curCy - endCy
        clipLeft = endW - clipW  // 从右侧裁剪
    }
}

// 应用裁剪
shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Rounded(
            RoundRect(
                left = clipLeft, top = clipTop,
                right = clipLeft + clipW, bottom = clipTop + clipH,
                cornerRadius = CornerRadius(shapeCornerPx)
            )
        )
    }
}
clip = true
```

**方向性裁剪逻辑**：
- **StretchUp**：`clipTop = 0`（从顶部开始显示，底部被裁剪）
- **StretchDown**：`clipTop = endH - clipH`（从底部开始显示，顶部被裁剪）
- **StretchLeft**：`clipLeft = 0`（从左侧开始显示，右侧被裁剪）
- **StretchRight**：`clipLeft = endW - clipW`（从右侧开始显示，左侧被裁剪）

**视觉效果**：内容从指定边缘逐渐展开，而不是从中心缩放。

### 5.5 手势拖拽中断

Stretch 转场支持垂直拖拽中断返回（仅支持 Up/Down 方向）。

```kotlin
// 源码：StretchNavTransition.kt 第 80-149 行
override val modifier: Modifier = if (isRoot) Modifier else Modifier.pointerInput(direction) {
    if (direction == NavDirection.Up || direction == NavDirection.Down) {
        val sign = if (direction == NavDirection.Up) 1f else -1f
        
        detectVerticalDragGestures(
            onDragEnd = {
                if (activeDrag) {
                    activeDrag = false
                    
                    // 退出阈值：拖拽超过 30% 屏幕高度
                    if (progressAnim.value > 0.3f) {
                        animationScope.launch { exit() }
                    } else {
                        // 恢复到初始状态
                        animationScope.launch {
                            progressAnim.animateTo(0f, NavAnimationSpecs.Default.stretchEnter)
                        }
                    }
                }
            },
            onVerticalDrag = { change, dragAmount ->
                if (activeDrag) {
                    change.consume()
                    val screenHeight = size.height.toFloat()
                    if (screenHeight > 0f) {
                        val delta = (dragAmount * sign) / screenHeight
                        val newProgress = (progressAnim.value + delta).coerceIn(0f, 1f)
                        animationScope.launch {
                            progressAnim.snapTo(newProgress)
                        }
                    }
                }
            }
        )
    }
}
```

**拖拽逻辑**：
- **StretchUp**：向下拖拽返回（sign = 1）
- **StretchDown**：向上拖拽返回（sign = -1）
- **退出阈值**：`progress > 0.3f`（拖拽超过 30% 屏幕高度）

**注意**：StretchLeft 和 StretchRight 暂不支持手势拖拽。

### 5.6 圆角插值

Stretch 转场的圆角从源圆角平滑过渡到设备圆角。

```kotlin
// 源码：StretchNavTransition.kt 第 234-236 行
val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
val curCorner = safeSourceCorner * (1f - t) + 35.dp.toPx() * t
val shapeCornerPx = curCorner / uniformScale  // 缩放后的圆角
```

**圆角插值公式**：
```
currentCorner = sourceCorner * (1 - progress) + deviceCorner * progress
```

**示例**：
- 源圆角：12dp，设备圆角：35dp
- 进度 0%：圆角 = 12dp
- 进度 50%：圆角 = 12 * 0.5 + 35 * 0.5 = 23.5dp
- 进度 100%：圆角 = 35dp

### 5.7 动画参数

```kotlin
// 源码：NavAnimationSpecs.kt
data class NavAnimationSpecs(
    val stretchEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val stretchExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    )
)
```

**动画时长**：约 300-500ms（取决于初始速度）

### 5.8 完整使用示例

```kotlin
@Composable
fun StretchDemo() {
    val scope = rememberCoroutineScope()
    val navPath = remember {
        NavPath<Screen>(scope).apply {
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }
    
    BackHandler(enabled = navPath.canGoBack) {
        navPath.pop()
    }
    
    NavDisplay(path = navPath) { screen ->
        when (screen) {
            is Screen.Home -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF5F5F5))
                ) {
                    // 底部卡片（共享元素）
                    NavSharedElement(
                        key = "bottom_card",
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(16.dp)
                            .align(Alignment.BottomCenter)
                            .clickable {
                                navPath.push(
                                    item = Screen.Detail(1),
                                    type = NavTransitionType.StretchUp,
                                    sharedKey = "bottom_card"
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("底部卡片", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("点击向上展开", color = Color.Gray)
                            }
                        }
                    }
                }
            }
            is Screen.Detail -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("详情页", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("向下拖拽即可返回", color = Color.Gray)
                    }
                }
            }
        }
    }
}
```

### 5.9 与 Zoom 转场的对比

| 特性 | Zoom 转场 | Stretch 转场 |
|------|----------|-------------|
| **共享元素** | 可选（推荐使用） | **必须** |
| **展开方向** | 从中心向四周 | 从指定边缘单向展开 |
| **手势支持** | 缩放、旋转、平移 | 仅支持拖拽返回 |
| **退出条件** | 缩放 < 0.85 或 偏移 > 30% | 拖拽 > 30% |
| **适用场景** | 图片详情、卡片展开 | 底部抽屉、侧边栏 |

### 5.10 注意事项

1. **必须提供共享元素**：Stretch 转场依赖共享元素的位置信息，如果不提供 `sharedKey`，会降级为 Swipe 转场。

2. **方向选择**：
   - 底部卡片：使用 `StretchUp`
   - 顶部下拉：使用 `StretchDown`
   - 侧边栏：使用 `StretchLeft` 或 `StretchRight`

3. **尺寸差异**：源元素和目标页面的尺寸差异不宜过大（建议 < 10 倍），否则动画会显得不自然。

4. **手势限制**：目前仅 StretchUp 和 StretchDown 支持手势拖拽返回，StretchLeft 和 StretchRight 暂不支持。

5. **性能考虑**：Stretch 转场使用自定义 `Shape` 进行裁剪，性能开销略高于 Swipe 和 Zoom。如果页面内容复杂，建议优化渲染性能。

---

## 第六章：共享元素转场实现

### 6.1 共享元素概述

共享元素转场（Shared Element Transition）是一种视觉连续性技术，让用户感知到源页面的元素"移动"到了目标页面，而不是两个独立的页面切换。NavigationDemo 通过 `NavSharedElement` 组件和 `ZoomNavTransitionState` 状态管理器实现了完整的共享元素系统。

**核心组件**：
- **NavSharedElement**：标记共享元素的 Composable 组件
- **ZoomNavTransitionState**：全局状态管理器，存储共享元素的内容、位置、尺寸、圆角
- **sharedKey**：唯一标识符，连接源元素和目标页面

**支持的转场类型**：
- **Zoom 转场**：可选使用共享元素（推荐）
- **Stretch 转场**：必须使用共享元素

**文件位置**：
- `NavSharedElement.kt`（第 20-69 行）
- `ZoomNavTransitionState.kt`（第 8-24 行）

### 6.2 ZoomNavTransitionState 状态管理

`ZoomNavTransitionState` 是共享元素系统的核心，负责存储和管理所有共享元素的状态。

```kotlin
// 源码：ZoomNavTransitionState.kt 第 8-24 行
class ZoomNavTransitionState {
    // 存储共享元素的内容（Composable）
    val sharedElements = mutableStateMapOf<String, @Composable () -> Unit>()
    
    // 存储需要隐藏的元素 key（转场期间隐藏源元素）
    val hiddenElementKeys = mutableStateListOf<String>()
    
    // 存储共享元素的位置和尺寸
    val sharedElementRects = mutableMapOf<String, Rect>()
    
    // 存储共享元素的圆角半径
    val sharedElementCorners = mutableMapOf<String, Float>()
    
    // 注册共享元素
    fun registerSharedElement(key: String, content: @Composable () -> Unit) {
        sharedElements[key] = content
    }
    
    // 注销共享元素（清理资源）
    fun unregisterSharedElement(key: String) {
        sharedElements.remove(key)
        sharedElementRects.remove(key)
        sharedElementCorners.remove(key)
    }
}
```

**状态管理职责**：
1. **内容存储**：保存共享元素的 Composable 内容，用于在转场期间渲染
2. **位置追踪**：实时追踪共享元素的屏幕坐标和尺寸
3. **圆角记录**：记录源元素的圆角半径，用于圆角插值
4. **隐藏控制**：转场期间隐藏源元素，避免重复显示

### 6.3 NavSharedElement 组件

`NavSharedElement` 是一个包装组件，用于标记需要参与共享元素转场的内容。

```kotlin
// 源码：NavSharedElement.kt 第 20-69 行
@Composable
fun NavSharedElement(
    key: String,                    // 唯一标识符
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 0.dp,        // 圆角半径
    content: @Composable () -> Unit // 共享元素内容
) {
    val sharedState = LocalSharedTransitionState.current
    val isHidden = sharedState.hiddenElementKeys.contains(key)
    val alpha = if (isHidden) 0f else 1f  // 转场期间隐藏
    
    // 注册和注销生命周期
    DisposableEffect(key) {
        sharedState.registerSharedElement(key, content)
        onDispose { 
            sharedState.unregisterSharedElement(key) 
        }
    }
    
    // 记录圆角半径
    val cornerPx = with(LocalDensity.current) { cornerRadius.toPx() }
    LaunchedEffect(cornerPx) {
        sharedState.sharedElementCorners[key] = cornerPx
    }
    
    Box(
        modifier = modifier
            .alpha(alpha)  // 控制可见性
            .clip(RoundedCornerShape(cornerRadius))
            .onGloballyPositioned { coordinates ->
                if (!isHidden) {
                    // 追踪位置和尺寸
                    val position = coordinates.positionInRoot()
                    val size = coordinates.size
                    
                    val rect = Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + size.width.toFloat(),
                        bottom = position.y + size.height.toFloat()
                    )
                    
                    sharedState.sharedElementRects[key] = rect
                }
            }
    ) {
        content()
    }
}
```

**组件职责**：
1. **注册内容**：将 Composable 内容注册到全局状态
2. **追踪位置**：使用 `onGloballyPositioned` 实时追踪屏幕坐标
3. **记录圆角**：保存圆角半径用于插值
4. **控制可见性**：转场期间设置 `alpha = 0` 隐藏源元素

### 6.4 三步使用流程

#### 步骤 1：在源页面标记共享元素

```kotlin
@Composable
fun HomeScreen() {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(20) { index ->
            NavSharedElement(
                key = "image_$index",  // 唯一标识符
                cornerRadius = 12.dp,   // 源元素圆角
                modifier = Modifier
                    .aspectRatio(1f)
                    .clickable {
                        navPath.push(
                            item = Screen.Detail(index),
                            type = NavTransitionType.Zoom,
                            sharedKey = "image_$index"  // 传递相同的 key
                        )
                    }
            ) {
                // 共享元素内容
                AsyncImage(
                    model = "https://example.com/image_$index.jpg",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
```

#### 步骤 2：导航时传递 sharedKey

```kotlin
navPath.push(
    item = Screen.Detail(index),
    type = NavTransitionType.Zoom,  // 或 Stretch
    sharedKey = "image_$index"      // 与 NavSharedElement 的 key 对应
)
```

#### 步骤 3：目标页面自动展开

目标页面无需额外代码，系统会自动处理共享元素的展开动画。

```kotlin
@Composable
fun DetailScreen(id: Int) {
    // 直接渲染目标内容，无需特殊处理
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AsyncImage(
            model = "https://example.com/image_$id.jpg",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}
```

### 6.5 位置和尺寸插值

共享元素转场通过插值计算，实现从源位置到目标位置的平滑过渡。

```kotlin
// 以 Zoom 转场为例（源码：ZoomNavTransition.kt 第 284-348 行）
val topRect = sharedState.sharedElementRects[elementKey]  // 源矩形

if (topRect != null) {
    graphicsLayer {
        // 源矩形信息
        val startW = topRect.width
        val startH = topRect.height
        val startCx = topRect.left + startW / 2f  // 源中心点 X
        val startCy = topRect.top + startH / 2f   // 源中心点 Y
        
        // 目标矩形信息（全屏）
        val endW = screenWidth
        val endH = screenHeight
        val endCx = screenWidth / 2f   // 目标中心点 X
        val endCy = screenHeight / 2f  // 目标中心点 Y
        
        // 进度插值（0 → 1）
        val tProgress = (1f - progressAnim.value).coerceIn(0f, 1f)
        
        // 当前尺寸插值
        val curW = startW + (endW - startW) * tProgress
        val curH = startH + (endH - startH) * tProgress
        
        // 当前中心点插值
        val curCx = startCx + (endCx - startCx) * tProgress
        val curCy = startCy + (endCy - startCy) * tProgress
        
        // 应用变换
        translationX = curCx - endCx
        translationY = curCy - endCy
        scaleX = curW / endW
        scaleY = curH / endH
    }
}
```

**插值公式**：
```
current = start + (end - start) * progress
```

**插值内容**：
- **宽度**：从源宽度到屏幕宽度
- **高度**：从源高度到屏幕高度
- **中心点 X**：从源中心点到屏幕中心点
- **中心点 Y**：从源中心点到屏幕中心点

### 6.6 圆角插值

共享元素的圆角从源圆角平滑过渡到设备圆角（或目标圆角）。

```kotlin
// 源码：ZoomNavTransition.kt 第 370-380 行
val safeSourceCorner = sharedState.sharedElementCorners[elementKey] ?: 0f
val landingRatio = (topProgress / 0.05f).coerceIn(0f, 1f)
val currentMaxCorner = maxOf(expandedCornerAnim.value, landingRatio) * maxCornerPx

// 飞行阶段圆角插值
val flightCorner = safeSourceCorner * (1f - tP) + currentMaxCorner * tP

// 拖拽阶段圆角插值
val dragCorner = currentMaxCorner * maxOf(
    abs(1f - scaleAnim.value) / 0.05f,
    Offset(offsetXAnim.value, offsetYAnim.value).getDistance() / 50f
).coerceIn(0f, 1f)

// 最终圆角
val finalCorner = maxOf(flightCorner, dragCorner)
```

**圆角插值策略**：
1. **飞行阶段**（进入/退出动画）：线性插值从源圆角到设备圆角
2. **拖拽阶段**（手势交互）：根据缩放和偏移动态调整圆角
3. **取最大值**：确保圆角始终足够大，避免视觉突变

### 6.7 隐藏控制

转场期间，源元素需要隐藏，避免与转场动画中的元素重复显示。

```kotlin
// 源码：NavSharedElement.kt 第 28-29 行
val isHidden = sharedState.hiddenElementKeys.contains(key)
val alpha = if (isHidden) 0f else 1f

// 转场开始时添加到隐藏列表
sharedState.hiddenElementKeys.add(sharedKey)

// 转场结束时从隐藏列表移除
sharedState.hiddenElementKeys.remove(sharedKey)
```

**隐藏时机**：
- **进入动画开始**：添加到 `hiddenElementKeys`
- **进入动画结束**：从 `hiddenElementKeys` 移除
- **退出动画开始**：添加到 `hiddenElementKeys`
- **退出动画结束**：从 `hiddenElementKeys` 移除

### 6.8 完整使用示例

```kotlin
@Composable
fun SharedElementDemo() {
    val scope = rememberCoroutineScope()
    val navPath = remember {
        NavPath<Screen>(scope).apply {
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }
    
    BackHandler(enabled = navPath.canGoBack) {
        navPath.pop()
    }
    
    // 提供共享状态
    CompositionLocalProvider(
        LocalSharedTransitionState provides navPath.sharedTransitionState
    ) {
        NavDisplay(path = navPath) { screen ->
            when (screen) {
                is Screen.Home -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(10) { index ->
                            val color = Color(
                                red = (index * 50) % 255,
                                green = (index * 100) % 255,
                                blue = (index * 150) % 255
                            )
                            
                            // 标记共享元素
                            NavSharedElement(
                                key = "card_$index",
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clickable {
                                        navPath.push(
                                            item = Screen.Detail(index),
                                            type = NavTransitionType.Zoom,
                                            sharedKey = "card_$index"
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#$index",
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                is Screen.Detail -> {
                    val color = Color(
                        red = (screen.id * 50) % 255,
                        green = (screen.id * 100) % 255,
                        blue = (screen.id * 150) % 255
                    )
                    
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "详情 #${screen.id}",
                            color = Color.White,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
```

### 6.9 最佳实践

1. **唯一的 key**：确保每个共享元素的 `key` 在整个应用中唯一，建议使用 `"prefix_$id"` 格式。

2. **视觉一致性**：源元素和目标页面的视觉内容应保持一致（颜色、图片、文字），否则转场会显得不连贯。

3. **尺寸差异**：源元素和目标页面的尺寸差异不宜过大（建议 < 10 倍），否则动画会显得不自然。

4. **圆角设置**：合理设置源元素的圆角半径，系统会自动插值到设备圆角。

5. **性能优化**：避免在共享元素内使用复杂的动画或重度计算，以免影响转场性能。

### 6.10 注意事项

1. **CompositionLocal 提供**：必须通过 `CompositionLocalProvider` 提供 `LocalSharedTransitionState`，否则会抛出异常。

2. **生命周期管理**：`NavSharedElement` 使用 `DisposableEffect` 自动管理注册和注销，无需手动清理。

3. **位置追踪延迟**：`onGloballyPositioned` 在布局完成后才会触发，首次导航可能存在轻微延迟。

4. **多个共享元素**：目前每次导航只支持一个共享元素（由 `sharedKey` 指定），不支持多个元素同时转场。

5. **Stretch 转场限制**：Stretch 转场必须提供 `sharedKey`，否则会降级为 Swipe 转场。

---

## 第七章：预测性返回集成

### 7.1 预测性返回概述

预测性返回（Predictive Back）是 Android 13+ 引入的新特性，允许用户在执行返回手势时实时预览返回后的页面状态。NavigationDemo 内置了完整的预测性返回支持，无需额外代码即可自动启用。

**核心特性**：
- **跟随手势**：页面变换实时跟随手指移动
- **缩放效果**：当前页面缩小 10%（1.0 → 0.9）
- **水平平移**：根据滑动边缘平移 3% 屏幕宽度
- **垂直偏移**：根据触摸点位置垂直偏移（最大 48dp）
- **背景模糊**：背景页面应用 25px 模糊效果
- **手势取消**：松手后平滑恢复到初始状态
- **手势完成**：滑动超过阈值后触发 pop()

**系统要求**：Android 13 (API 33) 及以上

**文件位置**：`NavDisplay.kt`（第 101-180 行）

### 7.2 动画效果详解

预测性返回的动画效果由三部分组成：缩放、平移、垂直偏移。

```kotlin
// 源码：NavDisplay.kt 第 117-136 行
PredictiveBackHandler(enabled = path.canGoBack) { progressFlow ->
    progressFlow.collect { event ->
        val progress = event.progress  // 手势进度 (0.0 - 1.0)
        
        // 1. 缩放效果：从 1.0 缩小到 0.9
        val scale = 1f - (progress * 0.1f)
        
        // 2. 水平平移：根据滑动边缘决定方向
        val screenWidth = NavBackAnimation.screenWidthPx
        val maxOffset = screenWidth * 0.03f  // 3% 屏幕宽度
        val edgeSign = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val translateX = progress * maxOffset * edgeSign
        
        // 3. 垂直偏移：根据触摸点位置
        val screenHeight = NavBackAnimation.screenHeightPx
        val centerOffset = event.touchY - (screenHeight / 2f)
        val translateY = NavBackAnimation.translateYEasing.transform(progress) * 
                         (centerOffset / (screenHeight / 2f)) * 
                         NavBackAnimation.maxTranslationY * density.density
        
        // 应用变换到当前页面
        currentState.backTransformation.snapTo(scale, translateX, translateY, 1f, 0f, 1f)
        
        // 背景页面模糊效果
        prevState?.backTransformation?.snapTo(1f, 0f, 0f, 1f, progress * 25f, 0f)
    }
}
```

**动画参数**：
- **缩放范围**：1.0 → 0.9（缩小 10%）
- **水平平移**：0 → 3% 屏幕宽度
- **垂直偏移**：0 → 48dp（根据触摸点位置）
- **背景模糊**：0 → 25px

### 7.3 手势边缘检测

预测性返回支持从左右两侧边缘触发，根据滑动边缘决定平移方向。

```kotlin
// 滑动边缘判断
val edgeSign = if (event.swipeEdge == BackEventCompat.EDGE_LEFT) {
    1f  // 从左边缘滑动，向右平移
} else {
    -1f  // 从右边缘滑动，向左平移
}

val translateX = progress * maxOffset * edgeSign
```

**边缘类型**：
- `EDGE_LEFT`：从左边缘向右滑动（edgeSign = 1）
- `EDGE_RIGHT`：从右边缘向左滑动（edgeSign = -1）

### 7.4 垂直偏移计算

垂直偏移根据触摸点的垂直位置动态调整，触摸点越靠近屏幕边缘，偏移越大。

```kotlin
// 计算触摸点相对于屏幕中心的偏移
val centerOffset = event.touchY - (screenHeight / 2f)

// 归一化到 [-1, 1] 范围
val normalizedOffset = centerOffset / (screenHeight / 2f)

// 应用缓动曲线和最大偏移量
val translateY = NavBackAnimation.translateYEasing.transform(progress) * 
                 normalizedOffset * 
                 NavBackAnimation.maxTranslationY * density.density
```

**偏移规则**：
- 触摸点在屏幕顶部：向上偏移（最大 48dp）
- 触摸点在屏幕中心：无偏移
- 触摸点在屏幕底部：向下偏移（最大 48dp）

### 7.5 手势取消恢复

当用户松手但未达到返回阈值时，页面会平滑恢复到初始状态。

```kotlin
// 源码：NavDisplay.kt 第 162-178 行
} catch (e: Exception) {
    // 手势取消（用户松手）
    abortJob.job = scope.launch {
        coroutineScope {
            // 并行恢复当前页面和背景页面
            launch { 
                currentState.backTransformation.resetSmoothly() 
            }
            launch { 
                prevState?.backTransformation?.resetSmoothly() 
            }
        }
        
        // 重置状态
        currentState.backTransformation.reset()
        prevState?.backTransformation?.reset()
        transition.isPredictiveBacking = false
    }
}
```

**恢复动画**：
- **时长**：550ms
- **缓动**：LinearEasing
- **并行执行**：当前页面和背景页面同时恢复

### 7.6 手势完成触发返回

当用户完成返回手势时，系统会触发 `onBackCompleted` 回调，执行实际的 pop() 操作。

```kotlin
// 源码：NavDisplay.kt 第 138-160 行
// 手势完成
scope.launch {
    coroutineScope {
        // 并行执行恢复和退出动画
        launch { 
            prevState?.backTransformation?.resetSmoothly() 
        }
        launch { 
            currentState.backTransformation.resetSmoothly() 
        }
        launch { 
            transition.exit()  // 触发退出动画
        }
    }
    
    // 清理状态
    currentState.backTransformation.reset()
    prevState?.backTransformation?.reset()
    transition.isPredictiveBacking = false
}
```

**执行流程**：
1. 并行执行背景页面恢复、当前页面恢复、退出动画
2. 等待所有动画完成
3. 清理预测性返回状态
4. 触发 `onPop()` 回调，从导航栈移除当前页面

### 7.7 自动启用

预测性返回在 NavigationDemo 中自动启用，无需额外配置。

```kotlin
// 源码：NavDisplay.kt 第 101 行
PredictiveBackHandler(enabled = path.canGoBack && canHandlePredictiveBack) { progressFlow ->
    // 自动处理预测性返回
}
```

**启用条件**：
1. `path.canGoBack == true`（导航栈中有多个页面）
2. `canHandlePredictiveBack == true`（系统支持预测性返回）
3. 系统版本 >= Android 13 (API 33)

### 7.8 与转场动画的协同

预测性返回与三种转场动画无缝协同，手势完成后会触发对应的退出动画。

```kotlin
// Swipe 转场
if (isPredictiveBacking) {
    expandedCornerAnim.snapTo(1f)  // 立即显示圆角
}
progressAnim.animateTo(1f, NavAnimationSpecs.Default.swipeExit)

// Zoom 转场
if (isPredictiveBacking) {
    // 从当前手势状态继续退出动画
    scaleAnim.animateTo(targetScale, NavAnimationSpecs.Default.zoomExit)
}

// Stretch 转场
if (isPredictiveBacking) {
    // 从当前进度继续退出动画
    progressAnim.animateTo(1f, NavAnimationSpecs.Default.stretchExit)
}
```

### 7.9 注意事项

1. **系统版本限制**：预测性返回仅在 Android 13+ 上可用，低版本系统会自动降级为普通返回。

2. **手势冲突**：如果页面内有横向滚动组件，可能与预测性返回手势冲突。建议在滚动组件上使用 `Modifier.pointerInput` 消费事件。

3. **性能考虑**：预测性返回会实时更新页面变换，如果页面内容复杂，可能影响手势流畅度。建议优化页面渲染性能。

4. **禁用方法**：目前 NavigationDemo 不支持禁用预测性返回，如需禁用，需要修改 `NavDisplay.kt` 源码。

---

## 第八章：生命周期管理

### 8.1 生命周期概述

NavigationDemo 提供了完整的页面生命周期管理，每个页面都有独立的 `LifecycleOwner`，支持四种生命周期状态。

**生命周期状态**：
- `CREATED`：页面已创建但不可见（在导航栈中但未渲染）
- `STARTED`：页面可见但不活跃（背景页面，转场期间可见）
- `RESUMED`：页面完全活跃（顶层页面，用户可交互）
- `DESTROYED`：页面已销毁（从导航栈移除）

**文件位置**：`NavDisplay.kt`（第 37-44 行，第 202-217 行）

### 8.2 NavItemLifecycleOwner

每个页面都有独立的 `LifecycleOwner`，用于管理生命周期状态。

```kotlin
// 源码：NavDisplay.kt 第 37-44 行
private class NavItemLifecycleOwner : LifecycleOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    
    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
    
    fun updateState(state: Lifecycle.State) {
        lifecycleRegistry.currentState = state
    }
}
```

### 8.3 可见性规则

NavigationDemo 仅渲染导航栈顶部的两个页面，以优化性能。

```kotlin
// 源码：NavDisplay.kt 第 192-196 行
val totalStates = path.states.size

for (index in 0 until totalStates) {
    val state = path.states[index]
    val isTop = index == totalStates - 1        // 是否是顶层页面
    val isVisible = index >= totalStates - 2    // 是否可见（顶部两个）
    
    if (isVisible) {
        // 渲染页面
    }
}
```

**可见性判断**：
- 顶层页面（index == totalStates - 1）：完全可见
- 次顶层页面（index == totalStates - 2）：背景可见
- 其他页面：不渲染（保留状态）

### 8.4 生命周期状态转换

页面的生命周期状态根据位置和转场状态动态调整。

```kotlin
// 源码：NavDisplay.kt 第 202-217 行
val targetState = when {
    isTop -> Lifecycle.State.RESUMED      // 顶层页面：完全活跃
    isVisible -> Lifecycle.State.STARTED  // 可见页面：已启动
    else -> Lifecycle.State.CREATED       // 隐藏页面：已创建
}

// 转场期间限制为 STARTED
val isSettled = transition.appearance == NavItemAppearance.Entered
val finalState = if (!isSettled && targetState == Lifecycle.State.RESUMED) {
    Lifecycle.State.STARTED  // 转场中不允许 RESUMED
} else {
    targetState
}

itemLifecycleOwner.updateState(finalState)
```

**状态转换规则**：
1. **顶层页面 + 转场完成** → RESUMED
2. **顶层页面 + 转场中** → STARTED
3. **次顶层页面** → STARTED
4. **其他页面** → CREATED

### 8.5 在页面中监听生命周期

可以在 Composable 中监听生命周期事件，执行相应的操作。

```kotlin
@Composable
fun MyScreen() {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    Log.d("MyScreen", "页面已创建")
                }
                Lifecycle.Event.ON_START -> {
                    Log.d("MyScreen", "页面可见")
                }
                Lifecycle.Event.ON_RESUME -> {
                    Log.d("MyScreen", "页面完全活跃")
                    // 启动动画、播放视频等
                }
                Lifecycle.Event.ON_PAUSE -> {
                    Log.d("MyScreen", "页面进入后台")
                    // 暂停动画、暂停视频等
                }
                Lifecycle.Event.ON_STOP -> {
                    Log.d("MyScreen", "页面不可见")
                }
                Lifecycle.Event.ON_DESTROY -> {
                    Log.d("MyScreen", "页面已销毁")
                    // 清理资源
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { 
            lifecycle.removeObserver(observer) 
        }
    }
}
```

### 8.6 性能优化示例

利用生命周期状态，可以在页面不可见时暂停操作，优化性能。

```kotlin
@Composable
fun VideoPlayerScreen(videoUrl: String) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsState()
    
    // 仅在 RESUMED 状态播放视频
    val shouldPlay = lifecycleState == Lifecycle.State.RESUMED
    
    VideoPlayer(
        url = videoUrl,
        isPlaying = shouldPlay,
        modifier = Modifier.fillMaxSize()
    )
}
```

### 8.7 注意事项

1. **转场期间限制**：转场期间顶层页面最多为 STARTED 状态，避免在动画未完成时执行重度操作。

2. **状态保留**：不可见的页面保持 CREATED 状态，状态会被保留（使用 `movableContentOf`）。

3. **资源清理**：在 `ON_DESTROY` 事件中清理资源，避免内存泄漏。

---

## 第九章：高级特性

### 9.1 设备圆角自动检测

NavigationDemo 支持自动检测设备圆角半径，用于转场动画的圆角插值。

```kotlin
// 源码：NavDisplay.kt 第 51-68 行
@Composable
fun rememberDeviceCornerRadiusPx(): Float {
    val view = LocalView.current
    return remember(view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ 支持获取设备圆角
            val insets = view.rootWindowInsets
            val corner = insets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)
            corner?.radius?.toFloat() ?: 35.dp.toPx()
        } else {
            // 低版本使用默认值
            35.dp.toPx()
        }
    }
}
```

**使用场景**：
- Swipe 转场的动态圆角
- Zoom 转场的圆角插值
- Stretch 转场的圆角插值

**系统要求**：Android 12 (API 31) 及以上

### 9.2 飞行模式（输入拦截）

转场期间，非顶层页面会拦截所有触摸事件，避免误触。

```kotlin
// 源码：NavDisplay.kt 第 296-311 行
val isFlightMode by derivedStateOf {
    transition.appearance != NavItemAppearance.Entered ||
    transition.isPredictiveBacking ||
    backTransformation.isActive ||
    isZoomTransformed || 
    isSwipeTransformed
}

if (isFlightMode) {
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
    )
}
```

**拦截条件**：
- 转场动画进行中（`appearance != Entered`）
- 预测性返回进行中（`isPredictiveBacking == true`）
- 背景变换激活（`backTransformation.isActive == true`）
- Zoom 手势激活（`isZoomTransformed == true`）
- Swipe 手势激活（`isSwipeTransformed == true`）

### 9.3 并发控制

NavPath 使用并发控制机制，防止重复导航。

```kotlin
// 源码：NavPath.kt 第 26-54 行
private var isNavigating = false

fun push(item: T, type: NavTransitionType, sharedKey: String? = null) {
    if (isNavigating) return  // 防止重复导航
    isNavigating = true
    
    try {
        val isRoot = states.isEmpty()
        val key = increment.intValue++
        val transition = createTransition(type, sharedKey, isRoot)
        val state = NavItemState(key, item, transition, sharedKey, type)
        states.add(state)
        
        animationScope.launch {
            try {
                if (isRoot) {
                    transition.appearance = NavItemAppearance.Entered
                } else {
                    transition.enter()
                }
            } finally {
                isNavigating = false
            }
        }
    } catch (e: Exception) {
        isNavigating = false
        throw e
    }
}
```

**并发保护**：
- 使用 `isNavigating` 标志位防止重复调用
- 在动画完成后重置标志位
- 异常情况下也会重置标志位

### 9.4 多窗口模式适配

NavigationDemo 支持多窗口模式，在多窗口模式下禁用圆角效果。

```kotlin
// 源码：NavDisplay.kt
val isInMultiWindowMode = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        (LocalContext.current as? Activity)?.isInMultiWindowMode ?: false
    } else {
        false
    }
}

val roundedModifier = if (transitionEffects.enableCornerClip && isTopScene && !isInMultiWindowMode) {
    val corner = getRoundedCorner()
    Modifier.clip(SmoothRoundedCornerShape(corner))
} else {
    Modifier
}
```

**适配逻辑**：
- 检测是否在多窗口模式（`Activity.isInMultiWindowMode()`）
- 多窗口模式下禁用圆角裁剪
- 避免圆角与窗口边框冲突

### 9.5 状态保存和恢复

NavigationDemo 使用 `movableContentOf` 保留页面状态，避免重组时丢失状态。

```kotlin
// 源码：NavDisplay.kt
val movableContent = remember(state.key) {
    movableContentOf {
        CompositionLocalProvider(
            LocalLifecycleOwner provides itemLifecycleOwner,
            LocalSavedStateRegistryOwner provides itemSavedStateRegistryOwner
        ) {
            contentProvider(state.item)
        }
    }
}
```

**状态保留机制**：
- 使用 `movableContentOf` 包装页面内容
- 页面在导航栈中移动时保留状态
- 支持 `SavedStateHandle` 保存可序列化状态

### 9.6 Z-index 管理

NavigationDemo 自动管理页面的 Z-index，确保正确的层叠顺序。

```kotlin
// 源码：NavDisplay.kt
val myZIndex = state.key.toFloat()
val topZIndex = path.states.lastOrNull()?.key?.toFloat() ?: 0f

Box(
    modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { 
            zIndex = myZIndex 
        }
) {
    // 页面内容
}
```

**Z-index 规则**：
- 使用页面的 `key` 作为 Z-index
- `key` 递增，确保新页面在旧页面上方
- 转场期间保持 Z-index 不变

### 9.7 完整配置示例

```kotlin
@Composable
fun AdvancedNavigationDemo() {
    val scope = rememberCoroutineScope()
    val navPath = remember {
        NavPath<Screen>(scope).apply {
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }
    
    // 检测多窗口模式
    val context = LocalContext.current
    val isInMultiWindowMode = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            (context as? Activity)?.isInMultiWindowMode ?: false
        } else {
            false
        }
    }
    
    // 检测设备圆角
    val deviceCorner = rememberDeviceCornerRadiusPx()
    
    BackHandler(enabled = navPath.canGoBack) {
        navPath.pop()
    }
    
    CompositionLocalProvider(
        LocalSharedTransitionState provides navPath.sharedTransitionState
    ) {
        NavDisplay(path = navPath) { screen ->
            when (screen) {
                is Screen.Home -> HomeScreen()
                is Screen.Detail -> DetailScreen(screen.id)
            }
        }
    }
}
```

---

## 第十章：API 参考

### 10.1 NavPath API

| 方法 | 参数 | 返回值 | 说明 |
|------|------|--------|------|
| `push` | `item: T`<br>`type: NavTransitionType`<br>`sharedKey: String? = null` | `Unit` | 导航到新页面 |
| `pop` | 无 | `Unit` | 返回上一页 |
| `canGoBack` | 无 | `Boolean` | 是否可以返回（只读属性） |

**构造函数**：
```kotlin
NavPath<T : Any>(
    animationScope: CoroutineScope,
    sharedTransitionState: ZoomNavTransitionState = ZoomNavTransitionState()
)
```

### 10.2 NavDisplay API

```kotlin
@Composable
fun <T : Any> NavDisplay(
    path: NavPath<T>,
    modifier: Modifier = Modifier,
    contentProvider: @Composable (T) -> Unit
)
```

**参数说明**：
- `path`：导航路径管理器
- `modifier`：应用到容器的 Modifier
- `contentProvider`：根据导航目标渲染页面的 lambda

### 10.3 NavSharedElement API

```kotlin
@Composable
fun NavSharedElement(
    key: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 0.dp,
    content: @Composable () -> Unit
)
```

**参数说明**：
- `key`：唯一标识符，用于匹配源元素和目标页面
- `modifier`：应用到容器的 Modifier
- `cornerRadius`：圆角半径，用于圆角插值
- `content`：共享元素内容

### 10.4 NavTransitionType 枚举

```kotlin
enum class NavTransitionType {
    SwipeUp,        // 从下向上滑入
    SwipeDown,      // 从上向下滑入
    SwipeLeft,      // 从右向左滑入
    SwipeRight,     // 从左向右滑入
    Zoom,           // 缩放转场
    StretchUp,      // 从底部向上拉伸
    StretchDown,    // 从顶部向下拉伸
    StretchLeft,    // 从右侧向左拉伸
    StretchRight    // 从左侧向右拉伸
}
```

### 10.5 NavAnimationSpecs 配置

```kotlin
data class NavAnimationSpecs(
    val swipeEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val swipeExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val zoomEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val zoomExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val stretchEnter: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    ),
    val stretchExit: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 300f
    )
)
```

**修改全局配置**：
```kotlin
NavAnimationSpecs.Default = NavAnimationSpecs(
    swipeEnter = spring(stiffness = 400f),
    // ... 其他参数
)
```

---

## 第十一章：最佳实践

### 11.1 转场类型选择指南

```kotlin
// ✅ 推荐：标准页面导航使用 SwipeRight
navPath.push(Screen.Settings, NavTransitionType.SwipeRight)

// ✅ 推荐：图片/卡片详情使用 Zoom + 共享元素
navPath.push(Screen.ImageDetail(id), NavTransitionType.Zoom, "image_$id")

// ✅ 推荐：底部卡片展开使用 StretchUp + 共享元素
navPath.push(Screen.BottomSheet, NavTransitionType.StretchUp, "sheet")

// ❌ 避免：Stretch 不提供 sharedKey（会降级为 Swipe）
navPath.push(Screen.Detail, NavTransitionType.StretchUp)

// ❌ 避免：使用 SwipeLeft 和 SwipeDown（不符合用户习惯）
navPath.push(Screen.Detail, NavTransitionType.SwipeLeft)
```

### 11.2 性能优化

```kotlin
@Composable
fun DetailScreen(id: Int) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var heavyData by remember { mutableStateOf<Data?>(null) }
    
    // 等待转场完成后加载数据
    LaunchedEffect(lifecycle) {
        snapshotFlow { lifecycle.currentState }
            .filter { it == Lifecycle.State.RESUMED }
            .collect {
                heavyData = loadHeavyData(id)
            }
    }
    
    // 转场期间显示占位符
    if (heavyData == null) {
        LoadingPlaceholder()
    } else {
        HeavyContent(heavyData)
    }
}
```

### 11.3 共享元素最佳实践

```kotlin
// ✅ 推荐：保持源和目标视觉一致
NavSharedElement(key = "image_$id", cornerRadius = 12.dp) {
    AsyncImage(model = imageUrl, ...)  // 源页面
}
// 目标页面也显示相同的图片

// ✅ 推荐：合理的尺寸差异（< 10 倍）
NavSharedElement(key = "card", ...) {
    Box(Modifier.size(100.dp))  // 源尺寸 100dp
}
// 目标页面全屏（假设 400dp），差异 4 倍

// ❌ 避免：过大的尺寸差异
NavSharedElement(key = "icon", ...) {
    Icon(Modifier.size(24.dp))  // 源尺寸 24dp
}
// 目标页面全屏（400dp），差异 16.7 倍，动画不自然

// ✅ 推荐：设置合理的圆角
NavSharedElement(key = "card", cornerRadius = 16.dp) {
    // 圆角会插值到设备圆角（通常 35dp）
}
```

### 11.4 常见陷阱和解决方案

**陷阱 1：重复导航**
```kotlin
// ❌ 错误：快速点击导致重复导航
Button(onClick = {
    navPath.push(Screen.Detail(1), NavTransitionType.SwipeRight)
}) { Text("导航") }

// ✅ 正确：使用防抖或禁用按钮
var isNavigating by remember { mutableStateOf(false) }
Button(
    onClick = {
        if (!isNavigating) {
            isNavigating = true
            navPath.push(Screen.Detail(1), NavTransitionType.SwipeRight)
        }
    },
    enabled = !isNavigating
) { Text("导航") }
```

**陷阱 2：共享元素 key 不匹配**
```kotlin
// ❌ 错误：key 不一致
NavSharedElement(key = "image_$id", ...) { ... }
navPath.push(..., sharedKey = "img_$id")  // key 不匹配

// ✅ 正确：使用相同的 key
val sharedKey = "image_$id"
NavSharedElement(key = sharedKey, ...) { ... }
navPath.push(..., sharedKey = sharedKey)
```

**陷阱 3：手势冲突**
```kotlin
// ❌ 错误：横向滚动与边缘手势冲突
HorizontalPager(...) { ... }

// ✅ 正确：在滚动组件上消费事件
HorizontalPager(
    modifier = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                // 滚动组件优先处理事件
            }
        }
    }
) { ... }
```

---

## 第十二章：常见问题

### 12.1 故障排查表

| 问题 | 可能原因 | 解决方案 |
|------|----------|----------|
| 共享元素不显示 | key 不匹配 | 确保源和目标 key 完全一致 |
| 转场卡顿 | 页面内容过于复杂 | 使用 `remember` 和 `derivedStateOf` 优化重组 |
| 手势不响应 | 被其他组件拦截 | 检查 `pointerInput` 顺序和优先级 |
| 预测性返回失效 | 系统版本过低 | 需要 Android 13+ (API 33+) |
| Stretch 转场无效果 | 未提供 sharedKey | Stretch 必须配合共享元素使用 |
| 圆角不显示 | 设备不支持 | Android 12+ 才支持获取设备圆角 |
| 页面状态丢失 | 未使用 SavedStateHandle | 使用 `rememberSaveable` 保存状态 |

### 12.2 Q&A

**Q: 如何禁用手势返回？**

A: 目前 NavigationDemo 不支持禁用手势返回。如需禁用，需要修改对应转场类的 `modifier` 实现，移除 `pointerInput` 手势检测。

**Q: 如何自定义动画参数？**

A: 修改全局配置：
```kotlin
NavAnimationSpecs.Default = NavAnimationSpecs(
    swipeEnter = spring(stiffness = 400f, dampingRatio = 0.8f),
    // ... 其他参数
)
```

**Q: 如何支持多个共享元素？**

A: 目前每次导航只支持一个共享元素。如需支持多个，需要扩展 `ZoomNavTransitionState` 和转场实现。

**Q: 如何在转场期间显示加载状态？**

A: 监听生命周期状态，在 RESUMED 之前显示占位符：
```kotlin
val lifecycleState by lifecycle.currentStateFlow.collectAsState()
if (lifecycleState == Lifecycle.State.RESUMED) {
    ActualContent()
} else {
    LoadingPlaceholder()
}
```

**Q: 如何处理深度链接？**

A: NavigationDemo 不直接支持深度链接。建议在 Activity 的 `onCreate` 中解析 Intent，然后依次 push 到目标页面。

---

## 第十三章：迁移指南

### 13.1 从 Navigation Compose 迁移对比

| 特性 | Navigation Compose | NavigationDemo |
|------|-------------------|----------------|
| **路由定义** | `NavHost + composable` | `NavPath + NavDisplay` |
| **导航操作** | `navController.navigate()` | `navPath.push()` |
| **返回操作** | `navController.popBackStack()` | `navPath.pop()` |
| **动画配置** | `enterTransition/exitTransition` | `NavTransitionType` |
| **共享元素** | `SharedTransitionLayout` | `NavSharedElement` |
| **手势返回** | 需要自定义 | 内置支持 |
| **预测性返回** | 需要手动集成 | 自动启用 |
| **类型安全** | 字符串路由 + 参数解析 | sealed class |

### 13.2 迁移步骤

#### 步骤 1：替换 NavHost 为 NavDisplay

**迁移前（Navigation Compose）**：
```kotlin
NavHost(navController = navController, startDestination = "home") {
    composable("home") { HomeScreen() }
    composable("detail/{id}") { backStackEntry ->
        val id = backStackEntry.arguments?.getString("id")?.toInt() ?: 0
        DetailScreen(id)
    }
}
```

**迁移后（NavigationDemo）**：
```kotlin
val scope = rememberCoroutineScope()
val navPath = remember {
    NavPath<Screen>(scope).apply {
        push(Screen.Home, NavTransitionType.SwipeRight)
    }
}

NavDisplay(path = navPath) { screen ->
    when (screen) {
        is Screen.Home -> HomeScreen()
        is Screen.Detail -> DetailScreen(screen.id)
    }
}
```

#### 步骤 2：将 route 字符串改为类型安全的 sealed class

**迁移前**：
```kotlin
navController.navigate("detail/$id")
```

**迁移后**：
```kotlin
sealed class Screen {
    data object Home : Screen()
    data class Detail(val id: Int) : Screen()
}

navPath.push(Screen.Detail(id), NavTransitionType.SwipeRight)
```

#### 步骤 3：使用 NavTransitionType 替代 enterTransition/exitTransition

**迁移前**：
```kotlin
composable(
    "detail",
    enterTransition = { slideInHorizontally() },
    exitTransition = { slideOutHorizontally() }
) { DetailScreen() }
```

**迁移后**：
```kotlin
navPath.push(Screen.Detail, NavTransitionType.SwipeRight)
// 转场类型在 push 时指定，无需在页面定义时配置
```

#### 步骤 4：使用 NavSharedElement 替代 SharedTransitionScope

**迁移前**：
```kotlin
SharedTransitionLayout {
    AnimatedContent(...) { targetState ->
        Box(
            modifier = Modifier.sharedElement(
                rememberSharedContentState(key = "image"),
                animatedVisibilityScope = this
            )
        ) { ... }
    }
}
```

**迁移后**：
```kotlin
NavSharedElement(key = "image", cornerRadius = 12.dp) {
    // 共享元素内容
}
```

### 13.3 关键差异说明

1. **路由参数**：NavigationDemo 使用 sealed class 携带参数，无需序列化和反序列化。

2. **动画配置**：NavigationDemo 的转场类型在导航时指定，而不是在页面定义时配置。

3. **共享元素**：NavigationDemo 的共享元素更简单，无需 `AnimatedVisibilityScope`。

4. **返回栈管理**：NavigationDemo 的返回栈是简单的 List，而 Navigation Compose 使用复杂的 BackStack。

---

## 附录 A：动画参数速查表

| 转场类型 | 动画时长 | 弹簧参数 | 特殊效果 |
|---------|---------|---------|---------|
| **Swipe** | ~300-500ms | stiffness=300f<br>damping=NoBouncy | 视差 25%<br>阴影 25dp<br>圆角动态 |
| **Zoom** | ~300-500ms | stiffness=300f<br>damping=NoBouncy | 背景模糊 25px<br>遮罩 0.4-0.6<br>多维手势 |
| **Stretch** | ~300-500ms | stiffness=300f<br>damping=NoBouncy | 方向性裁剪<br>统一缩放<br>阴影 25dp |
| **预测性返回** | 跟随手势 | - | 缩放 10%<br>平移 3%<br>Y 偏移 48dp |

**手势阈值**：
- Swipe 退出：进度 > 15% 或 速度 > 0.5f
- Zoom 退出：缩放 < 0.85 或 偏移 > 30% 短边
- Stretch 退出：拖拽 > 30%

---

## 附录 B：完整示例项目

NavigationDemo 提供了一个完整的示例项目，展示了所有功能的使用方法。

**文件位置**：`NavigationDemo/app/src/main/kotlin/com/navigation/demo/MainActivity.kt`

**示例包含**：
- 三种转场类型的切换演示（Swipe / Zoom / Stretch）
- 共享元素转场的使用示例
- 多级导航的处理（Home → Detail → DeepPage）
- 手势交互的完整展示
- 预测性返回的自动支持
- 生命周期管理的演示

**运行示例**：
1. 克隆 NavigationDemo 项目
2. 使用 Android Studio 打开
3. 运行 app 模块
4. 在首页切换不同的转场类型
5. 点击卡片体验转场动画

---

## 关键文件索引

| 文件 | 路径 | 关键行号 | 说明 |
|------|------|---------|------|
| **NavPath.kt** | `pulsus/navigation/path/` | 20-158 | 导航栈管理核心逻辑 |
| **NavDisplay.kt** | `pulsus/navigation/ui/` | 71-346 | UI 渲染和预测性返回 |
| **SwipeNavTransition.kt** | `pulsus/navigation/transition/swipe/` | 28-296 | 滑动转场完整实现 |
| **ZoomNavTransition.kt** | `pulsus/navigation/transition/zoom/` | 32-594 | 缩放转场完整实现 |
| **StretchNavTransition.kt** | `pulsus/navigation/transition/stretch/` | 36-422 | 拉伸转场完整实现 |
| **NavSharedElement.kt** | `pulsus/navigation/ui/` | 20-69 | 共享元素注册和追踪 |
| **ZoomNavTransitionState.kt** | `pulsus/navigation/transition/zoom/` | 8-24 | 共享元素状态管理 |
| **NavTransitionType.kt** | `pulsus/navigation/transition/` | - | 转场类型枚举定义 |
| **NavAnimationSpecs.kt** | `pulsus/navigation/transition/` | - | 动画参数配置 |
| **MainActivity.kt** | `com/navigation/demo/` | 1-674 | 完整使用示例 |

---

## 总结

NavigationDemo 是一个功能完整、性能优秀的 Compose 导航动画系统，提供了三种高质量的转场类型、完整的共享元素支持、自动的预测性返回集成，以及灵活的生命周期管理。

**核心优势**：
- **类型安全**：使用 sealed class 定义导航目标，编译时检查
- **声明式 API**：简洁的 push/pop 操作，易于理解和使用
- **丰富的转场**：Swipe、Zoom、Stretch 三种转场类型，满足不同场景
- **手势交互**：内置边缘手势、多点触控、拖拽中断等交互
- **预测性返回**：自动支持 Android 13+ 的预测性返回手势
- **共享元素**：简单易用的共享元素系统，无需复杂配置
- **性能优化**：仅渲染可见页面，使用 graphicsLayer 优化动画性能

**适用场景**：
- 图片浏览应用（使用 Zoom 转场 + 共享元素）
- 卡片展开应用（使用 Zoom 或 Stretch 转场）
- 标准导航应用（使用 Swipe 转场）
- 需要高质量转场动画的现代 Android 应用

**文档版本**：基于 NavigationDemo 当前实现（2026年5月）

**参考资源**：
- 完整示例：`NavigationDemo/app/src/main/kotlin/com/navigation/demo/MainActivity.kt`
- 核心实现：`NavigationDemo/navigation/src/main/kotlin/pulsus/navigation/`
- MIUIX 转场动画：`docs/transition-animations/README.md`

---

**文档结束**
