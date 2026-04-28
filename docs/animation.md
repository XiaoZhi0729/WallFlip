# 动画规范 · 

> **每次编写任何动画代码之前，必须完整阅读本文档。**

---

## 设计哲学

Gleep 的动画有三个核心感受目标：

| 目标 | 含义 | 反面（禁止） |
|------|------|-------------|
| **生命感** | 动作像有机体，不像机器 | 匀速、机械重复 |
| **灵动** | 轻盈、快速响应，不拖沓 | 缓慢、沉重、过渡太长 |
| **呼吸感** | 有节奏的涨缩，有松有紧 | 固定幅度、线性循环 |

**核心原则：动画是情绪，不是装饰。** 每个动画都要问：它传递了什么感受？能去掉吗？

---

## Easing 选用指南

```
FastOutSlowInEasing   → 大多数情况的首选。快起步、缓落地，自然且有重量感。
                        用于：元素进入、呼吸涨起、内容展开

LinearOutSlowInEasing → 元素从静止开始加速。用于：从零开始的进入动画

FastOutLinearInEasing → 快速离开。用于：元素消失、收起

LinearEasing          → 匀速。仅用于：旋转 spinner（需要视觉上"匀速"的场景）

spring()              → 弹性。用于：用户直接交互产生的响应（点击展开、尺寸变化）
                        参数参考：DampingRatioMediumBouncy + StiffnessLow
```

**不要对 spring 过度使用**——弹性是"被触碰"的感觉，自动循环动画用 tween。

---

## 时长参考

| 场景 | 时长 |
|------|------|
| 微交互（颜色、透明度切换）| 150–250 ms |
| 元素进入 / 退出 | 280–420 ms |
| 展开 / 收起内容 | spring（无固定时长） |
| 呼吸循环（单程） | 1500–2200 ms |
| Spinner 旋转（一圈） | 800–1000 ms |

超过 500 ms 的非循环动画几乎永远是错的。

---

## 呼吸动画（Breathing / Skeleton Loading）

### 核心技巧：**用不同 period 制造永不同步的错落**

同一个起点出发、相同 period 的动画会永远保持同步，看起来像机器。
把多个元素的 period 设为互质的数值，它们会持续漂移，产生有机的错落感。

```
period 选取示例：1700 / 2100 / 1550
最小公倍数 = 巨大的数 → 用户使用期间永远不重新同步
```

### 参数规范

```kotlin
// alpha 振幅：低点 ≤ 0.15f，高点 ≥ 0.80f
// 振幅不足会导致效果不明显（过去的教训：0.32↔0.70 太弱）
val aLow  = 0.10f  // 呼气最低点
val aHigh = 0.85f  // 吸气最高点

// scale 振幅：保持克制，0.975↔1.000 足够
// scale 变化过大会让元素看起来在"跳动"而不是"呼吸"
val sLow  = 0.975f
val sHigh = 1.000f

// alpha 与 scale 同相位：高 alpha 对应大 scale（"吸气时鼓起"）
```

### 相位错开的两种方式

**方式 A：初始值错相位（推荐）**
```kotlin
// chip 0：从低谷出发（正在呼气）
val a0 by t0.animateFloat(0.10f, 0.82f, ...)

// chip 1：从高峰出发（正在吸气，反向）
val a1 by t1.animateFloat(0.78f, 0.10f, ...)

// chip 2：从中间出发
val a2 by t2.animateFloat(0.18f, 0.88f, ...)
```

**方式 B：只靠不同 period（次选，初始同步）**
```kotlin
val a0 by t0.animateFloat(0.10f, 0.85f, infiniteRepeatable(tween(1700, ...), RepeatMode.Reverse))
val a1 by t1.animateFloat(0.10f, 0.85f, infiniteRepeatable(tween(2100, ...), RepeatMode.Reverse))
val a2 by t2.animateFloat(0.10f, 0.85f, infiniteRepeatable(tween(1550, ...), RepeatMode.Reverse))
// 启动时三条同步，之后逐渐漂移——可接受
```

### 完整骨架模板

```kotlin
@Composable
private fun BreathingXxxSkeleton(BgChip: Color) {
    // 各自独立，永不同步
    val t0 = rememberInfiniteTransition(label = "breath0")
    val t1 = rememberInfiniteTransition(label = "breath1")
    val t2 = rememberInfiniteTransition(label = "breath2")

    val a0 by t0.animateFloat(0.10f, 0.82f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), "a0")
    val a1 by t1.animateFloat(0.78f, 0.10f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), "a1")
    val a2 by t2.animateFloat(0.18f, 0.88f, infiniteRepeatable(tween(1550, easing = FastOutSlowInEasing), RepeatMode.Reverse), "a2")

    val s0 by t0.animateFloat(0.975f, 1.000f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), "s0")
    val s1 by t1.animateFloat(1.000f, 0.975f, infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse), "s1")
    val s2 by t2.animateFloat(0.982f, 1.000f, infiniteRepeatable(tween(1550, easing = FastOutSlowInEasing), RepeatMode.Reverse), "s2")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 宽度各异，模拟真实内容长短（增加真实感）
        listOf(
            Triple(a0, s0, 0.76f),
            Triple(a1, s1, 0.91f),
            Triple(a2, s2, 0.62f)
        ).forEach { (alpha, scale, widthFraction) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .height(46.dp)
                    .scale(scale)
                    .alpha(alpha)
                    .clip(ContinuousRoundedRectangle(16.dp))
                    .background(BgChip)
            )
        }
    }
}
```

**必要 imports：**
```kotlin
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue          // ← 缺这个会导致 State<Float> 委托失败
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
```

---

## 内容切换（AnimatedContent）

骨架 → 真实内容、加载中 → 结果，使用 `AnimatedContent` + fade：

```kotlin
AnimatedContent(
    targetState = isLoading,
    transitionSpec = {
        fadeIn(tween(380)) togetherWith fadeOut(tween(180))
    },
    label = "xxxContent"
) { loading ->
    if (loading) XxxSkeleton(...)
    else RealContent(...)
}
```

- 进入比退出**慢**（380 vs 180）：旧内容先快速消失，新内容缓缓出现，避免闪烁
- 不要用 `slideIn` 配合 `fadeOut`，方向感会冲突

**必要 imports：**
```kotlin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
```

---

## 展开 / 收起（AnimatedVisibility）

内容展开固定用 spring，传递"被撑开"的物理感：

```kotlin
AnimatedVisibility(
    visible = isExpanded,
    enter = expandVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    ) + fadeIn(tween(200)),
    exit = shrinkVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    ) + fadeOut(tween(150))
)
```

---

## Spinner（旋转加载图标）

图标旋转用 `LinearEasing`，转速 900 ms/圈。
**始终在 Composable 顶层声明 InfiniteTransition**，不要放在 `if` 块里：

```kotlin
// ✅ 正确：顶层声明，条件性应用
val spinTransition = rememberInfiniteTransition(label = "spin")
val spinAngle by spinTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
    label = "spinAngle"
)
Icon(
    modifier = Modifier
        .rotate(if (isLoading) spinAngle else 0f)
        .alpha(if (isLoading) 0.45f else 1f)
        .clickable(enabled = !isLoading) { onClick() }
)

// ❌ 错误：放在 if 块里会导致 Composable 调用顺序不稳定
if (isLoading) {
    val spinAngle by ...  // 不允许
}
```

**必要 imports：**
```kotlin
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.draw.rotate
```

---

## 列表项进入动画（animateItemPlacement / animateItem）

列表增删时使用 `animateItem()`（LazyColumn）或 `animateContentSize()`（普通 Column）：

```kotlin
// LazyColumn 中
LazyColumn {
    items(list, key = { it.id }) { item ->
        ItemCard(modifier = Modifier.animateItem())
    }
}

// 普通 Column 中尺寸变化
Box(
    modifier = Modifier.animateContentSize(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )
)
```

---

## 禁止事项

```
✗ 不要用 LinearEasing 做非 spinner 的动画
✗ 不要让多个相同 period 的呼吸骨架同步运行（看起来像呼吸机）
✗ 不要用 alpha 0.3↔0.7 这样的窄振幅做骨架——效果不明显（教训）
✗ 不要在 if/else 块内调用 rememberInfiniteTransition 或 animateFloat
✗ 不要忘记 import androidx.compose.runtime.getValue（会导致 State<Float> 委托失败）
✗ 不要对自动触发的循环动画用 spring（spring 是给用户触摸的）
✗ 不要超过 3 层同时运动的动画元素（认知过载）
```

---

## 调试 Checklist

做完动画后对照检查：

- [ ] alpha 振幅足够（低点 ≤ 0.20，高点 ≥ 0.80），肉眼能明显看到深浅
- [ ] 多个骨架元素 period 互不相同
- [ ] `rememberInfiniteTransition` 在 Composable 顶层声明（不在条件分支里）
- [ ] 有 `import androidx.compose.runtime.getValue`
- [ ] Easing 选择匹配场景（循环用 tween，交互用 spring，spinner 用 Linear）
- [ ] 动画时长在参考范围内（非循环 < 500ms）
- [ ] AnimatedContent 进入比退出慢
