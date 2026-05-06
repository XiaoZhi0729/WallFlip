# About 页高级混色模糊材质实现说明

本文说明 `AboutPage` 中 MIUIX 风格高级混色模糊材质的实现方式，重点覆盖背景背板、动态着色、`textureBlur` 材质层、混色 token、参数面板和复用注意事项。

相关源码：

- `app/src/main/java/com/xz/wallflip/ui/about/AboutPage.kt`
- `app/src/main/java/com/xz/wallflip/ui/about/blend/ColorBlendToken.kt`
- `app/src/main/java/com/xz/wallflip/ui/about/effect/BgEffectBackground.kt`
- `app/src/main/java/com/xz/wallflip/ui/about/effect/BgEffectPainter.kt`

## 1. 整体结构

About 页的玻璃质感不是由单个半透明背景实现的，而是一条分层材质管线：

```text
RuntimeShader 动态背景
        |
Modifier.layerBackdrop(backdrop) 记录可被采样的背景层
        |
Card / Text 使用 Modifier.textureBlur(backdrop)
        |
BlurColors 执行混色、亮度、对比度、饱和度调整
        |
SmoothRoundedCornerShape 裁剪成 MIUIX 平滑圆角材质块
```

关键点是：卡片本身不直接画一层固定颜色，而是从同一棵 Compose 层级里的 `LayerBackdrop` 采样后再做模糊、混色和纹理处理。因此卡片下面的动态背景会真实参与最终材质计算。

## 2. 背板采样链路

About 页先创建一个共享背板：

```kotlin
val backdrop = rememberLayerBackdrop()
```

随后把这个背板交给背景层：

```kotlin
BgEffectBackground(
    dynamicBackground = dynamicBackground.value,
    isOs3Effect = isOs3Effect,
    modifier = Modifier.fillMaxSize(),
    bgModifier = Modifier.layerBackdrop(backdrop),
    effectBackground = effectBackground.value,
    alpha = { 1f - scrollProgress },
) {
    // 前景内容：Logo、LazyColumn、Card、ScrollBar
}
```

`layerBackdrop(backdrop)` 的作用是把背景绘制结果登记为可采样内容。后面的卡片和标题文字都拿同一个 `backdrop` 调用 `textureBlur`。这样可以保证：

- 背景和卡片处在同一个 Compose 层级树内。
- 多个材质块复用同一份背板引用。
- 卡片透明区域不是空的，而是能采样到真实背景。
- 滚动时背景和前景可以保持一致的视觉关系。

## 3. 动态背景层

背景由 `BgEffectBackground` 和 `BgEffectPainter` 实现。它不是普通渐变，而是基于 RuntimeShader 的动态色场。

`BgEffectBackground` 的核心行为：

- 通过 `isRuntimeShaderSupported()` 判断设备是否支持 shader 背景。
- 用 `Canvas` 先绘制 `MiuixTheme.colorScheme.background` 作为底色。
- 根据 `OS2 / OS3` 选择不同 shader 片段。
- 使用 `Animatable` 在多组预设颜色之间插值。
- 每帧更新 shader uniform，例如分辨率、时间、颜色、点位和范围。

简化后的结构如下：

```kotlin
val painter = remember(isOs3Effect) { BgEffectPainter(isOs3Effect) }
val animTime = rememberFrameTimeSeconds(dynamicBackground)
val preset = BgEffectConfig.get(deviceType, isDark, isOs3Effect)

Canvas(Modifier.fillMaxSize().then(bgModifier)) {
    drawRect(surface)

    if (effectBackground) {
        painter.updateResolution(size.width, size.height)
        painter.updatePresetIfNeeded(drawHeight, size.height, size.width, isDark)
        painter.updateColors(currentColors)
        painter.updateAnimTime(animTime())

        drawRect(painter.brush, alpha = alpha())
    }
}
```

`alpha = { 1f - scrollProgress }` 让背景特效随顶部区域收起而淡出。滚动到顶部内容之外时，`SmallTopAppBar` 逐步变成普通背景色，动态材质不会和顶部栏冲突。

## 4. 卡片材质层

About 页中的两个选项卡片都使用相同的材质写法：

```kotlin
Card(
    modifier = Modifier
        .padding(horizontal = 12.dp)
        .textureBlur(
            backdrop = backdrop,
            shape = SmoothRoundedCornerShape(16.dp),
            blurRadius = blurRadius,
            noiseCoefficient = noiseCoefficient,
            colors = BlurColors(
                blendColors = currentConfigValue,
                brightness = brightness,
                contrast = contrast,
                saturation = saturation,
            ),
            enabled = blurEnable,
        ),
    colors = CardDefaults.defaultColors(
        if (blurEnable) Color.Transparent else colorScheme.surfaceContainer,
        Color.Transparent,
    ),
) {
    ArrowPreference(...)
}
```

这里的职责分工很明确：

- `Card` 负责 MIUIX 列表容器语义、内部布局和交互承载。
- `textureBlur` 负责真正的玻璃材质。
- `SmoothRoundedCornerShape(16.dp)` 负责 MIUIX 连续平滑圆角。
- `CardDefaults.defaultColors(Color.Transparent, Color.Transparent)` 避免卡片自身底色盖住模糊采样结果。
- `blurEnable == false` 时回退到 `surfaceContainer`，保证不支持模糊或用户关闭模糊时界面仍可读。

默认状态下：

- `blurRadius = 60f`
- `noiseCoefficient = BlurDefaults.NoiseCoefficient`
- `brightness = 0f`
- `contrast = 1f`
- `saturation = 1f`
- `blurEnable = isRenderEffectSupported()`

这个半径比普通列表卡片更大，适合 About 页这种展示型界面。它会把动态背景的细节充分揉开，再通过混色把材质稳定到可读范围。

## 5. 高级混色实现

高级感主要来自 `BlurColors.blendColors`。它不是一层简单的 `Color.White.copy(alpha = 0.3f)`，而是一组按顺序应用的 `BlendColorEntry`。

About 页构建了一个可切换的混色表：

```kotlin
val surface = colorScheme.background.copy(alpha = 0.6f)
val blendConfigs = remember(isInDark) {
    mapOf(
        "Default" to if (isInDark) {
            ColorBlendToken.Overlay_Thin_Light
        } else {
            ColorBlendToken.Pured_Regular_Light
        },
        "None" to emptyList(),
        "SrcOver" to listOf(BlendColorEntry(surface, BlurBlendMode.SrcOver)),
        "Screen" to listOf(BlendColorEntry(surface, BlurBlendMode.Screen)),
        "Multiply" to listOf(BlendColorEntry(surface, BlurBlendMode.Multiply)),
        "Overlay" to listOf(BlendColorEntry(surface, BlurBlendMode.Overlay)),
        "Soft Light" to listOf(BlendColorEntry(surface, BlurBlendMode.SoftLight)),
        "Linear Light" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLight)),
        "Linear Light Grey" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLightWithGreyscale)),
        "Linear Light Lab" to listOf(BlendColorEntry(surface, BlurBlendMode.LinearLightLab)),
        "Lab Lighten" to listOf(BlendColorEntry(surface, BlurBlendMode.LabLightenWithGreyscale)),
        "Lab Darken" to listOf(BlendColorEntry(surface, BlurBlendMode.LabDarkenWithGreyscale)),
        "MI Difference" to listOf(BlendColorEntry(surface, BlurBlendMode.MiDifference)),
        "MI Color Dodge" to listOf(BlendColorEntry(surface, BlurBlendMode.MiColorDodge)),
        "MI Color Burn" to listOf(BlendColorEntry(surface, BlurBlendMode.MiColorBurn)),
        "Plus Lighter" to listOf(BlendColorEntry(surface, BlurBlendMode.PlusLighter)),
        "Plus Darker" to listOf(BlendColorEntry(surface, BlurBlendMode.PlusDarker)),
    )
}
```

`currentConfigValue` 会传入每张卡片的 `BlurColors`：

```kotlin
val currentConfigValue = configEntries
    .getOrNull(blendModeIndex)
    ?.value
    ?: emptyList()
```

混色模式可以分成三类：

| 类型 | 示例 | 作用 |
| --- | --- | --- |
| 标准 GPU blend | `SrcOver`, `Screen`, `Multiply`, `Overlay`, `SoftLight` | 提供常见明暗、叠加、柔光效果 |
| 亮度增强/压暗 | `PlusLighter`, `PlusDarker`, `ColorDodge`, `ColorBurn` | 强化玻璃的高光、阴影和对比 |
| MIUI / Lab 扩展 | `LinearLightLab`, `LabLightenWithGreyscale`, `MiColorDodge` | 在更接近感知亮度的空间里稳定颜色表现 |

`ColorBlendToken.kt` 进一步把常用组合整理成材质 token，例如：

```kotlin
val Pured_Regular_Light = listOf(
    BlendColorEntry(Color(0x340034F9), BlurBlendMode.Overlay),
    BlendColorEntry(Color(0xB3FFFFFF), BlurBlendMode.HardLight),
)

val Overlay_Thin_Light = listOf(
    BlendColorEntry(Color(0x4DA9A9A9), BlurBlendMode.Luminosity),
    BlendColorEntry(Color(0x1A9C9C9C), BlurBlendMode.PlusDarker),
)
```

这类 token 的意义是把“材质调色”从具体 UI 中抽离出来。卡片只关心 `blendColors = currentConfigValue`，而具体色彩叠加策略由 token 决定。

## 6. 纹理和色彩控制

`textureBlur` 的质感由四组参数共同决定：

```kotlin
blurRadius        // 背景模糊半径
noiseCoefficient  // 噪点/纹理强度
brightness        // 亮度校正
contrast          // 对比度校正
saturation        // 饱和度校正
```

这些参数不是装饰项，而是分别解决不同问题：

- `blurRadius` 决定背景细节被抹平的程度。About 页默认 `60f`，适合大面积展示卡片。
- `noiseCoefficient` 让材质避免过于数码化的纯平滑渐变。
- `brightness` 用于修正明暗背景下的可读性。
- `contrast` 用于控制玻璃和背景之间的边界感。
- `saturation` 用于保留或削弱背景颜色对卡片的影响。

当背景是动态 shader 时，建议不要只靠透明白色叠层来提高可读性。更稳的做法是：

```kotlin
colors = BlurColors(
    blendColors = materialToken,
    brightness = 0f,
    contrast = 1f,
    saturation = 1f,
)
```

先用 token 建立材质倾向，再根据实际背景微调亮度、对比度和饱和度。

## 7. 材质参数面板

About 页隐藏了一个材质实验面板。点击顶部透明 spacer 后：

```kotlin
.pointerInput(Unit) {
    detectTapGestures {
        showTextureSet = true
    }
}
```

底部 `OverlayBottomSheet` 暴露以下控制项：

- 特效变体：`OS2 / OS3`
- 是否启用特效背景
- 是否启用动态背景
- 是否启用模糊
- 模糊半径
- 噪点
- 亮度
- 对比度
- 饱和度
- 混合模式

混合模式通过 `blendModeIndex` 在 `blendConfigs` 中循环：

```kotlin
TextButton(
    text = "上一个",
    onClick = {
        blendModeIndex = (blendModeIndex - 1 + blendConfigs.size) % blendConfigs.size
    },
)

TextButton(
    text = "下一个",
    onClick = {
        blendModeIndex = (blendModeIndex + 1) % blendConfigs.size
    },
)
```

这个面板让 About 页同时承担了展示界面和材质调试界面的角色。后续如果要沉淀稳定 token，可以先在这里调参，再把结果写回 `ColorBlendToken`。

## 8. Logo 文字的遮罩模糊

页面标题 `WallFlip` 也使用了同一套背板模糊，但它不是卡片，而是文字形状内的材质：

```kotlin
Text(
    modifier = Modifier
        .textureBlur(
            backdrop = backdrop,
            shape = SmoothRoundedCornerShape(16.dp),
            blurRadius = 150f,
            noiseCoefficient = noiseCoefficient,
            colors = BlurColors(
                blendColors = logoBlend,
            ),
            contentBlendMode = ComposeBlendMode.DstIn,
            enabled = blurEnable,
        ),
    text = "WallFlip",
)
```

`contentBlendMode = DstIn` 让文字内容成为遮罩。最终效果不是在文字后面放一块玻璃，而是把玻璃材质限制在文字轮廓内。`blurRadius = 150f` 则进一步把背景揉成更抽象的标题材质。

## 9. 降级策略

当前实现有两层能力判断：

```kotlin
var blurEnable by remember { mutableStateOf(isRenderEffectSupported()) }
val dynamicBackground = remember { mutableStateOf(isRuntimeShaderSupported()) }
val effectBackground = remember { mutableStateOf(isRuntimeShaderSupported()) }
```

含义如下：

- `isRenderEffectSupported()` 控制 `textureBlur` 是否启用。
- `isRuntimeShaderSupported()` 控制动态 shader 背景是否启用。
- 模糊不可用时，卡片回退到 `colorScheme.surfaceContainer`。
- shader 不可用时，`BgEffectBackground` 直接渲染普通内容容器。

这种降级方式可以避免低能力设备出现透明卡片、空背景或内容对比度不足的问题。

## 10. 复用模板

如果要在其它页面复用 About 页这类高级混色模糊卡片，可以按下面的最小模板落地：

```kotlin
@Composable
fun AdvancedBlurCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val blurEnabled = isRenderEffectSupported()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop),
    ) {
        Card(
            modifier = modifier.textureBlur(
                backdrop = backdrop,
                shape = SmoothRoundedCornerShape(16.dp),
                blurRadius = 32f,
                noiseCoefficient = BlurDefaults.NoiseCoefficient,
                colors = BlurColors(
                    blendColors = ColorBlendToken.Pured_Regular_Light,
                    brightness = 0f,
                    contrast = 1f,
                    saturation = 1.15f,
                ),
                enabled = blurEnabled,
            ),
            colors = CardDefaults.defaultColors(
                if (blurEnabled) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
                Color.Transparent,
            ),
        ) {
            content()
        }
    }
}
```

实际项目中不要每个卡片内部都新建 `rememberLayerBackdrop()`。推荐在页面根部创建一个 `backdrop`，背景层用 `layerBackdrop(backdrop)`，页面内所有玻璃元素共享它。

## 11. 调参建议

常用参数范围：

| 场景 | `blurRadius` | `noiseCoefficient` | `saturation` | 说明 |
| --- | ---: | ---: | ---: | --- |
| 列表卡片 | `16f - 32f` | 默认值 | `1.0f - 1.3f` | 信息密度较高，避免过度模糊 |
| About 展示卡片 | `48f - 80f` | 默认值或略高 | `1.0f - 1.5f` | 背景更抽象，材质更明显 |
| 弹层底板 | `30f - 60f` | 略高 | `1.0f - 1.2f` | 保证弹层和背景有清晰层级 |
| 标题遮罩 | `100f+` | 默认值 | 由 token 决定 | 适合 Logo、品牌字、装饰标题 |

调参顺序建议：

1. 先选 `blurRadius`，确定背景细节保留程度。
2. 再选 `blendColors` token，确定材质色彩倾向。
3. 再微调 `contrast` 和 `brightness`，保证文字可读。
4. 最后调整 `saturation` 和 `noiseCoefficient`，控制风格强度。

## 12. 注意事项

- `layerBackdrop(backdrop)` 和 `textureBlur(backdrop)` 必须在同一个 Compose 层级树内，不能跨 Window。
- 卡片颜色要保持透明，否则会遮住 `textureBlur` 的采样结果。
- 动态背景越复杂，卡片的混色 token 越应该稳定，不要同时大幅提高饱和度和对比度。
- 多个玻璃元素应复用同一个 `LayerBackdrop`，减少重复采样和不一致的视觉结果。
- About 页默认 `blurRadius = 60f`，不一定适合普通列表。高信息密度页面应降低到 `16f - 32f`。
- 低能力设备必须保留非透明 fallback，当前使用 `surfaceContainer` 是合理的兜底。

## 13. 总结

About 页的高级混色模糊材质来自三件事的组合：

1. 背景是真实可采样的动态 shader 色场。
2. 卡片通过 `textureBlur` 对同一个 `LayerBackdrop` 做模糊、噪点和裁剪。
3. `BlurColors` 使用多段 `BlendColorEntry` token 做混色，而不是简单半透明蒙层。

这套结构让卡片既保留背景环境色，又能通过 MIUIX 风格的混色 token 稳定可读性和层级感。
