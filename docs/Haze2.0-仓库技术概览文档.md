# Haze 2.0 仓库技术概览文档

> 本文档内容全部来源于 [GitHub 仓库](https://github.com/chrisbanes/haze) 与 [官方文档站](https://chrisbanes.github.io/haze/latest/)，未做自行编造。

---

## 1. 基本信息

| 项目 | 内容 |
|------|------|
| **仓库地址** | `https://github.com/chrisbanes/haze` |
| **官方文档** | `https://chrisbanes.github.io/haze` |
| **作者** | Chris Banes（Google 前工程师，Accompanist / Tivi 等知名库作者） |
| **许可证** | Apache License 2.0 |
| **当前版本** | 2.0.0-alpha03（截至 2026-06-08） |
| **语言** | Kotlin（基于 Compose Multiplatform） |
| **平台** | Android、Desktop (JVM)、iOS、Wasm、JS/Canvas |
| **发布仓库** | Maven Central |

---

## 2. 仓库结构

```
haze/
├── haze/                  # 核心模块：VisualEffect 接口、HazeState、hazeSource/hazeEffect modifier
├── haze-blur/             # 模糊特效模块：BlurVisualEffect、HazeProgressive、HazeBlurStyle
├── haze-materials/        # 预制模糊样式：HazeMaterials、CupertinoMaterials、FluentMaterials
├── haze-utils/            # 跨平台渲染工具（平台相关底层能力）
├── haze-screenshot-tests/ # 截图测试
├── sample/                # 示例应用（主流用例参考）
├── build.gradle.kts
└── settings.gradle.kts
```

### 2.1 模块依赖关系

```
haze (core)
├── haze-blur (blur effect)
│   └── haze-materials (blur styles)
└── haze-utils (platform utilities)
```

---

## 3. 架构核心：VisualEffect 可插拔视觉特效系统

Haze 2.0 的最大架构变化是将模糊从核心模块中剥离为独立的 effect 实现。核心模块只提供**特效无关的基础设施**：坐标计算、图层管理、滚动感知定位、噪点纹理、渐进式渲染。

### 3.1 VisualEffect 接口

```kotlin
interface VisualEffect {
    fun attach(context: VisualEffectContext)
    fun update(context: VisualEffectContext)
    fun detach(context: VisualEffectContext)
    fun DrawScope.draw(context: VisualEffectContext)
}
```

| 方法 | 说明 |
|------|------|
| `attach` | effect 首次挂载时调用，初始化平台相关资源 |
| `update` | 每次需从 CompositionLocal 或其他来源更新状态时调用 |
| `detach` | effect 被移除时调用，清理资源 |
| `draw` | 在 DrawScope 接收器中渲染特效 |

### 3.2 VisualEffectContext

提供给 VisualEffect 实现的上下文，包含几何信息、配置和平台能力：

```kotlin
interface VisualEffectContext {
    val position: Offset               // effect 节点在屏幕上的位置
    val size: Size                     // effect 区域尺寸
    val layerSize: Size                // 图形层尺寸（可能与 size 不同）
    val layerOffset: Offset            // 图形层相对于节点位置的偏移
    val rootBounds: Rect               // 根布局在屏幕坐标系中的边界
    val inputScale: HazeInputScale     // 输入缩放配置
    val windowId: Any?                 // 所在窗口标识
    val areas: List<HazeArea>          // 此 effect 应处理的源区域列表
    val state: HazeState?              // 关联的 HazeState（前景模糊时为 null）
    val coroutineScope: CoroutineScope // 与节点生命周期绑定的协程作用域

    fun requireDensity(): Density
    fun <T> currentValueOf(local: CompositionLocal<T>): T
    fun requireGraphicsContext(): GraphicsContext
    fun invalidateDraw()
}
```

---

## 4. 模块详解

### 4.1 haze（核心模块）

**Maven 坐标**：`dev.chrisbanes.haze:haze:<version>`

提供的内容：

| 组件 | 类型 | 说明 |
|------|------|------|
| `VisualEffect` | interface | 所有视觉特效的基础接口 |
| `VisualEffectContext` | interface | effect 运行时上下文 |
| `HazeState` | class | 连接 hazeSource 和 hazeEffect 的状态持有者 |
| `HazeEffectScope` | interface | hazeEffect lambda 块的接收器作用域 |
| `Modifier.hazeSource()` | Modifier | 标记一个 Composable 作为模糊源 |
| `Modifier.hazeEffect()` | Modifier | 对 Composable 施加视觉特效 |
| `HazeArea` | interface | 描述一个源区域 |
| `HazeInputScale` | sealed interface | 输入缩放控制（None / Auto / Fixed） |
| `HazePositionStrategy` | enum | 位置计算策略（Auto / Screen） |

**留意**：通常不需要单独依赖核心模块，因为 `haze-blur` 会传递依赖它。

### 4.2 haze-blur（模糊模块）

**Maven 坐标**：`dev.chrisbanes.haze:haze-blur:<version>`

**包名**：`dev.chrisbanes.haze.blur`

提供的内容：

| 组件 | 类型 | 说明 |
|------|------|------|
| `BlurVisualEffect` | class | VisualEffect 的模糊实现 |
| `blurEffect {}` | extension function | HazeEffectScope 上的 DSL 语法糖，创建并配置 BlurVisualEffect |
| `HazeBlurStyle` | class（@Immutable） | 模糊样式类（v1 中叫 HazeStyle），构造参数: backgroundColor, colorEffects, blurRadius, noiseFactor, fallbackColorEffect |
| `HazeColorEffect` | sealed interface | 颜色特效（v1 中叫 HazeTint），如 `tint()` |
| `HazeProgressive` | sealed interface | 渐进模糊：LinearGradient / RadialGradient / Brush |
| `LocalHazeBlurStyle` | CompositionLocal | 默认模糊样式的 CompositionLocal（v1 中叫 LocalHazeStyle） |
| `HazeBlurDefaults` | object | 存储 BlurVisualEffect 各属性的默认值 |

### 4.3 haze-materials（预制样式模块）

**Maven 坐标**：`dev.chrisbanes.haze:haze-materials:<version>`

**包名**：`dev.chrisbanes.haze.blur.materials`

提供的内容：

| 组件 | 说明 |
|------|------|
| `HazeMaterials` | Material Design 风格模糊样式（thin / regular / thick 等），灵感来自 SwiftUI Material API |
| `CupertinoMaterials` | Apple 平台风格（iOS 18 / macOS），数值取自 Apple 发布的 Figma 文件 |
| `FluentMaterials` | Windows 平台风格（WinUI 3），数值取自 Microsoft 发布的 Figma 文件 |

2.0.0-alpha01 版本起 `@ExperimentalHazeMaterialsApi` 注解已移除，API 已稳定。

### 4.4 haze-utils（工具模块）

**Maven 坐标**：`dev.chrisbanes.haze:haze-utils:<version>`

为平台相关渲染提供共享工具类，一般不需要直接依赖，由 `haze-blur` 传递引入。

---

## 5. 平台渲染机制

Haze 在每个平台上使用最高效的底层渲染路径：

| 平台 | 渲染机制 |
|------|----------|
| Android 13+ | `RenderEffect.createBlurEffect()` |
| Android 12 | `RenderNode` + Shader 模糊 |
| Android 11 及以下 | RenderScript 模糊 |
| Desktop (JVM) | Skia Shader |
| iOS | Skia Shader |
| Web (JS/Canvas) | Canvas filters |
| WASM | 自定义 Shader 实现 |

---

## 6. 样式解析优先级

当多处提供了样式值时，Haze 按以下顺序解析：

1. `blurEffect {}` 代码块中直接设置的值
2. `blurEffect {}` 中 `style` 属性设置的值
3. `LocalHazeBlurStyle` CompositionLocal 中设置的值
4. 库内部的默认值

---

## 7. 关键 API 参考入口

| 资源 | URL |
|------|-----|
| 核心模块 API | `https://chrisbanes.github.io/haze/latest/api/haze/index.html` |
| 模糊模块 API | `https://chrisbanes.github.io/haze/latest/api/haze-blur/index.html` |
| 预制样式 API | `https://chrisbanes.github.io/haze/latest/api/haze-materials/index.html` |
| 工具模块 API | `https://chrisbanes.github.io/haze/latest/api/haze-utils/index.html` |
| 迁移指南 | `https://chrisbanes.github.io/haze/latest/migrating-2.0/` |
| 示例代码目录 | `https://github.com/chrisbanes/haze/tree/main/sample` |
| Tivi 应用参考 | `https://github.com/chrisbanes/tivi` |

---

## 8. 版本历史关键节点

| 版本 | 关键变化 |
|------|----------|
| 2.0.0-alpha03 | 最新 alpha 版本（2026-06-08）；持续迭代中 |
| 2.0.0-alpha02 | alpha 迭代（2026-05-08） |
| 2.0.0-alpha01 | 可插拔 VisualEffect 架构；Blur 抽取为 haze-blur 模块；HazePositionStrategy；性能优化（消除每帧分配）；移除 @ExperimentalHazeMaterialsApi |
| 1.7.2 | v1 最新稳定版（Latest Release），单模块架构 |
| 1.0 | 首个稳定版，基于 RenderNode / SkiaShader 的跨平台模糊 |

---

## 9. 技术致谢

- Android 实现受 Chet Haase 和 Nader Jawad 的 [RenderNode for Bigger, Better Blurs](https://medium.com/androiddevelopers/rendernode-for-bigger-better-blurs-ced9f108c7e2) 启发
- Skia 实现受 Kirill Grouchnikov 的 [Shader based render effects in Compose Desktop with Skia](https://www.pushing-pixels.org/2022/04/09/shader-based-render-effects-in-compose-desktop-with-skia.html) 启发
