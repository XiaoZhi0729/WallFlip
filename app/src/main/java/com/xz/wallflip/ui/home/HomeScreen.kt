package com.xz.wallflip.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.xz.wallflip.R
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.components.KyantProgressiveBlurTopBar
import com.xz.wallflip.ui.components.rememberKyantTopBarBackdrop
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.ui.components.WallFlipDialog
import com.xz.wallflip.ui.components.rememberDialogState
import com.xz.wallflip.ui.components.DialogItemData
import com.xz.wallflip.ui.components.showDialog
import com.xz.wallflip.ui.components.liquid.FloatingLiquidBackButton
import com.xz.wallflip.ui.components.liquid.LiquidButton
import androidx.compose.foundation.layout.statusBarsPadding
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshotFlow
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.painterResource
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import com.xz.wallflip.domain.livewallpaper.LiveWallpaperHelper
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberKyantLayerBackdrop

import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

// 拖拽状态机
private const val LIVE_WALLPAPER_GUIDE_KEY = "live_wallpaper_guide"

private sealed interface DragState {
    data object Idle : DragState

    data class Dragging(
        val ruleId: Long,
        val startIndex: Int,
        val currentTargetIndex: Int,
        val dragOffset: Offset,
        val scrollOffset: Offset,
        val itemBounds: Rect,
        val initialSlotOffset: IntOffset, // 记录拖拽开始时的视口偏移系坐标，用于完美的碰撞检测
        val itemSize: IntSize,
        val touchPosition: Offset // 跟踪手指触摸位置，用于精确的滚动触发
    ) : DragState {
        val currentTopLeftStatic: Offset
            get() = Offset(
                x = itemBounds.left + dragOffset.x + scrollOffset.x,
                y = itemBounds.top + dragOffset.y + scrollOffset.y
            )
    }

    data class Settling(
        val ruleId: Long,
        val startIndex: Int,
        val targetIndex: Int,
        val startOffset: IntOffset,
        val targetDisplacement: IntOffset,
        val itemSize: IntSize,
        val initialTargetSlot: IntOffset, // 落地时的初始槽位坐标，作为动态追踪失效时的兜底
        val visualDelta: IntOffset, // 映射内部坐标到外部视觉坐标的差值
        val isCommitting: Boolean = false
    ) : DragState
}

@Composable
fun HomeScreen(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    viewModel: HomeViewModel,
    repository: com.xz.wallflip.data.repository.RuleRepository,
    scheduler: com.xz.wallflip.domain.scheduler.WallpaperScheduler,
    floatingActionButton: @Composable () -> Unit = {},
    playWelcomeEntryAnimation: Boolean = false,
) {
    val rules by viewModel.rules.collectAsState()
    val isLoaded by viewModel.isLoaded.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isInSelectionMode by viewModel.isInSelectionMode.collectAsState()
    val density = LocalDensity.current
    val scrollBehavior = MiuixScrollBehavior()
    val topBarHazeState = rememberKyantTopBarBackdrop()
    val backButtonBackdrop = rememberKyantLayerBackdrop()
    val screenBackdrop = rememberKyantLayerBackdrop()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val gridColumns = when {
        configuration.screenWidthDp >= 600 -> if (isLandscape) 4 else 3
        else -> 2
    }
    val gridHorizontalSpacingPx = with(density) { 8.dp.toPx() }
    val gridState = rememberLazyGridState()
    val topBarColor = Color.Transparent
    val scope = rememberCoroutineScope()

    val welcomeEntryProgress = remember {
        Animatable(if (playWelcomeEntryAnimation) 0f else 1f)
    }
    LaunchedEffect(playWelcomeEntryAnimation) {
        if (playWelcomeEntryAnimation) {
            welcomeEntryProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
            )
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveWallpaperStatus()
                viewModel.refreshDeveloperMode()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val topBarAnimationDuration = 300
    val cardPlacementSpec = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 360f
    )
    val dragShiftSpec = spring<IntOffset>(
        dampingRatio = 0.74f,
        stiffness = 520f
    )
    val draggedSettleSpec = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = 520f
    )
    val dragShadowSpec = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 560f
    )
    val dragShadowElevationPx = with(density) { 16.dp.toPx() }
    val settleShadowMaxDistancePx = with(density) { 360.dp.toPx() }
    val dragAutoScrollTopEdgePx = with(density) { 250.dp.toPx() } // 顶部触发区
    val dragAutoScrollBottomEdgePx = with(density) { 100.dp.toPx() } // 底部触发区
    val dragAutoScrollMaxSpeedPx = with(density) { 1500.dp.toPx() } // 2400 → 1500：降低最大滚动速度
    val dragShadowShape = RoundedCornerShape(16.dp)

    // 新的状态管理（重构后）
    var dragState by remember { mutableStateOf<DragState>(DragState.Idle) }
    var visualOrderOverride by remember { mutableStateOf<List<Long>?>(null) }
    var gridRootOffset by remember { mutableStateOf(Offset.Zero) }
    val ruleBoundsById = remember { mutableStateMapOf<Long, Rect>() }
    // 各规则卡片内开关的 bounds（grid 坐标系），用于在开关区域内禁止触发长按拖拽移动
    val toggleBoundsById = remember { mutableStateMapOf<Long, Rect>() }
    val settleOffsetX = remember { Animatable(0f) }
    val settleOffsetY = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    val context = LocalContext.current

    var updateInfo by remember { mutableStateOf<com.xz.wallflip.update.UpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        if (!com.xz.wallflip.data.preferences.AppPreferences(context).checkUpdateOnStartup) return@LaunchedEffect
        val result = com.xz.wallflip.update.UpdateChecker.check(com.xz.wallflip.BuildConfig.VERSION_CODE)
        if (result is com.xz.wallflip.update.CheckResult.HasUpdate) {
            updateInfo = result.info
        }
        com.xz.wallflip.data.preferences.AppPreferences(context).hasUpdateAvailable =
            result is com.xz.wallflip.update.CheckResult.HasUpdate
    }

    // 选择模式状态
    val deleteDialog = rememberDialogState()
    var deleteDialogCount by remember { mutableIntStateOf(0) }
    var selectionDragTouchPosition by remember { mutableStateOf<Offset?>(null) }
    var selectionAnchorIndex by remember { mutableStateOf<Int?>(null) }
    var selectionCurrentIndex by remember { mutableStateOf<Int?>(null) }
    var selectionBaseSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectionDragShouldSelect by remember { mutableStateOf(true) }

    val renderedRules by remember {
        derivedStateOf {
            val override = visualOrderOverride
            val currentRules = rules

            override?.let { order ->
                val rulesById = currentRules.associateBy { it.id }
                val orderedIds = order.toSet()
                order.mapNotNull { rulesById[it] } + currentRules.filter { it.id !in orderedIds }
            } ?: currentRules
        }
    }
    val ruleIndexById by remember {
        derivedStateOf {
            renderedRules.mapIndexed { index, rule -> rule.id to index }.toMap()
        }
    }
    val currentRenderedRules by rememberUpdatedState(renderedRules)
    val currentSelectedIds by rememberUpdatedState(selectedIds)

    // 新的拖拽逻辑（重构后）
    fun startDrag(touchOffset: Offset) {
        if (dragState != DragState.Idle) return

        val itemInfo = findTouchedGridItem(
            layoutInfo = gridState.layoutInfo,
            itemBoundsById = ruleBoundsById,
            touchOffset = touchOffset
        ) ?: return

        val ruleId = itemInfo.key as? Long ?: return
        // 触摸点落在该卡片的开关区域内时，不启动拖拽移动（长按开关只切换状态，不移动卡片）
        if (toggleBoundsById[ruleId]?.containsPoint(touchOffset) == true) return
        val itemBounds = ruleBoundsById[ruleId] ?: return
        val currentIndex = currentRenderedRules.indexOfFirst { it.id == ruleId }
        if (currentIndex == -1) return

        settleJob?.cancel()
        dragState = DragState.Dragging(
            ruleId = ruleId,
            startIndex = currentIndex,
            currentTargetIndex = currentIndex,
            dragOffset = Offset.Zero,
            scrollOffset = Offset.Zero,
            itemBounds = itemBounds,
            initialSlotOffset = itemInfo.offset,
            itemSize = itemInfo.size,
            touchPosition = touchOffset // 存储初始触摸位置
        )
    }

    fun updateDrag(dragAmount: Offset) {
        val current = dragState as? DragState.Dragging ?: return
        val newDragOffset = current.dragOffset + dragAmount

        // 🚨 核心修复：使用视口相对坐标进行碰撞检测（手指的视口坐标是固定的物理坐标，无需补偿列表滚动） 🚨
        val staticCenter = Offset(
            x = current.initialSlotOffset.x + newDragOffset.x + current.itemSize.width / 2f,
            y = current.initialSlotOffset.y + newDragOffset.y + current.itemSize.height / 2f
        )

        val newTargetIndex = findDragTargetIndex(
            layoutInfo = gridState.layoutInfo,
            dragCenter = staticCenter,
            fallbackIndex = current.currentTargetIndex
        )?.coerceIn(0, currentRenderedRules.lastIndex) ?: current.currentTargetIndex

        // ✅ 核心：一旦拖拽跨越了格子，立刻让底层列表真实换位，触发 animateItem 避让
        if (newTargetIndex != current.currentTargetIndex) {
            visualOrderOverride = rules.moveItem(current.startIndex, newTargetIndex).map { it.id }
        }

        dragState = current.copy(
            dragOffset = newDragOffset,
            currentTargetIndex = newTargetIndex,
            touchPosition = current.touchPosition + dragAmount // 同步更新手指位置，供边缘自动滚动检测
        )
    }

    fun compensateScroll(scrollAmount: Offset) {
        val current = dragState as? DragState.Dragging ?: return
        val newScrollOffset = current.scrollOffset + scrollAmount

        // 🚨 核心修复：碰撞检测仅需关注手指相对于视口的物理位置，不叠加滚动补偿 🚨
        val staticCenter = Offset(
            x = current.initialSlotOffset.x + current.dragOffset.x + current.itemSize.width / 2f,
            y = current.initialSlotOffset.y + current.dragOffset.y + current.itemSize.height / 2f
        )

        val newTargetIndex = findDragTargetIndex(
            layoutInfo = gridState.layoutInfo,
            dragCenter = staticCenter,
            fallbackIndex = current.currentTargetIndex
        )?.coerceIn(0, currentRenderedRules.lastIndex) ?: current.currentTargetIndex

        // ✅ 实时更新顺序
        if (newTargetIndex != current.currentTargetIndex) {
            visualOrderOverride = rules.moveItem(current.startIndex, newTargetIndex).map { it.id }
        }

        dragState = current.copy(
            scrollOffset = newScrollOffset,
            currentTargetIndex = newTargetIndex
        )
    }

    fun finishDrag(commitReorder: Boolean) {
        val dragging = dragState as? DragState.Dragging ?: return
        
        // 1. 获取悬浮层当前的绝对坐标
        val currentAbsX = dragging.itemBounds.left + dragging.dragOffset.x
        val currentAbsY = dragging.itemBounds.top + dragging.dragOffset.y

        // ✅ 因为列表已实时重排，目标卡片所在的网格已经是最终物理坑位，直接拿它作终点
        val targetBounds = ruleBoundsById[dragging.ruleId] ?: dragging.itemBounds

        val startOffsetFromTarget = IntOffset(
            x = (currentAbsX - targetBounds.left).roundToInt(),
            y = (currentAbsY - targetBounds.top).roundToInt()
        )

        if (commitReorder && (dragging.startIndex != dragging.currentTargetIndex || startOffsetFromTarget.x != 0 || startOffsetFromTarget.y != 0)) {
            dragState = DragState.Settling(
                ruleId = dragging.ruleId,
                startIndex = dragging.startIndex,
                targetIndex = dragging.currentTargetIndex,
                startOffset = startOffsetFromTarget,
                targetDisplacement = IntOffset.Zero,
                itemSize = dragging.itemSize,
                initialTargetSlot = IntOffset.Zero, // 已废弃
                visualDelta = IntOffset.Zero        // 已废弃
            )

            settleJob?.cancel()
            settleJob = scope.launch {
                settleOffsetX.snapTo(startOffsetFromTarget.x.toFloat())
                settleOffsetY.snapTo(startOffsetFromTarget.y.toFloat())

                coroutineScope {
                    launch { settleOffsetX.animateTo(0f, draggedSettleSpec) }
                    launch { settleOffsetY.animateTo(0f, draggedSettleSpec) }
                }

                if (dragState is DragState.Settling) {
                    // ✅ 动画飞完直接落库，无需再改 visualOrderOverride
                    if (dragging.startIndex != dragging.currentTargetIndex) {
                        val finalRules = rules.moveItem(dragging.startIndex, dragging.currentTargetIndex)
                        viewModel.reorderRules(finalRules)
                    }
                    dragState = DragState.Idle
                }
            }
        } else {
            // 取消拖拽或原地松手：瞬间恢复原顺序即可
            visualOrderOverride = null 
            dragState = DragState.Idle
        }
    }

    fun applySelectionRange(currentIndex: Int) {
        val anchor = selectionAnchorIndex ?: return
        viewModel.applyRuleRangeSelection(
            startIndex = anchor,
            endIndex = currentIndex,
            baseSelectedIds = selectionBaseSelectedIds,
            selected = selectionDragShouldSelect
        )
    }

    fun clearSelectionDragState() {
        selectionDragTouchPosition = null
        selectionAnchorIndex = null
        selectionCurrentIndex = null
        selectionBaseSelectedIds = emptySet()
        selectionDragShouldSelect = true
    }

    LaunchedEffect(rules) {
        val override = visualOrderOverride ?: return@LaunchedEffect
        val ruleOrder = rules.map { it.id }
        // 只要 rules 的顺序与 override 一致，就清除 override
        if (override == ruleOrder) {
            visualOrderOverride = null
        }
    }

    LaunchedEffect(selectionDragTouchPosition) {
        if (selectionDragTouchPosition == null) return@LaunchedEffect

        var previousFrameNanos = 0L
        while (selectionDragTouchPosition != null) {
            withFrameNanos { frameNanos ->
                val touchPosition = selectionDragTouchPosition ?: return@withFrameNanos
                val frameDeltaSeconds = if (previousFrameNanos == 0L) {
                    0f
                } else {
                    (frameNanos - previousFrameNanos) / 1_000_000_000f
                }
                previousFrameNanos = frameNanos
                val scrollDelta = calculateSelectionAutoScrollDelta(
                    layoutInfo = gridState.layoutInfo,
                    touchPosition = touchPosition,
                    topEdgeThresholdPx = dragAutoScrollTopEdgePx,
                    bottomEdgeThresholdPx = dragAutoScrollBottomEdgePx,
                    maxSpeedPxPerSecond = dragAutoScrollMaxSpeedPx,
                    frameDeltaSeconds = frameDeltaSeconds
                )
                if (scrollDelta != 0f) {
                    // 直接作用到 grid，绕过 TopAppBar 折叠层，保证上/下方向滚动速度对称
                    val gridConsumed = gridState.dispatchRawDelta(scrollDelta)
                    // 标题折叠/展开语义与正常滑动一致：折叠急性、展开惰性（仅到顶有剩余量时）
                    if (scrollDelta > 0f) {
                        scrollBehavior.state.heightOffset -= scrollDelta
                    } else {
                        scrollBehavior.state.heightOffset -= (scrollDelta - gridConsumed)
                    }

                    val itemInfo = findTouchedGridItem(
                        layoutInfo = gridState.layoutInfo,
                        itemBoundsById = ruleBoundsById,
                        touchOffset = touchPosition
                    )
                    val ruleId = itemInfo?.key as? Long
                    val currentIdx = ruleId?.let { ruleIndexById[it] }

                    if (currentIdx != null && currentIdx != selectionCurrentIndex) {
                        selectionCurrentIndex = currentIdx
                        applySelectionRange(currentIdx)
                    }
                }
            }
        }
        // 自动滚动结束，标题吸附到全展开/全折叠，与正常滑动一致
        scrollBehavior.settleTitle()
    }

    LaunchedEffect(dragState is DragState.Dragging) {
        if (dragState !is DragState.Dragging) return@LaunchedEffect

        var previousFrameNanos = 0L
        while (dragState is DragState.Dragging) {
            withFrameNanos { frameNanos ->
                val frameDeltaSeconds = if (previousFrameNanos == 0L) {
                    0f
                } else {
                    (frameNanos - previousFrameNanos) / 1_000_000_000f
                }
                previousFrameNanos = frameNanos

                val current = dragState as? DragState.Dragging ?: return@withFrameNanos

                val scrollDelta = calculateAutoScrollDelta(
                    layoutInfo = gridState.layoutInfo,
                    touchPosition = current.touchPosition, // 改为使用存储的手指位置
                    draggedItemSize = IntSize(
                        width = current.itemBounds.width.roundToInt(),
                        height = current.itemBounds.height.roundToInt()
                    ),
                    topEdgeThresholdPx = dragAutoScrollTopEdgePx,
                    bottomEdgeThresholdPx = dragAutoScrollBottomEdgePx,
                    maxSpeedPxPerSecond = dragAutoScrollMaxSpeedPx,
                    frameDeltaSeconds = frameDeltaSeconds
                )
                if (scrollDelta != 0f) {
                    // 直接作用到 grid，绕过 TopAppBar 折叠层，避免上/下方向滚动量被不对称消费
                    val gridConsumed = gridState.dispatchRawDelta(scrollDelta)
                    // 标题折叠/展开语义与正常滑动一致：折叠急性、展开惰性（仅到顶有剩余量时）
                    if (scrollDelta > 0f) {
                        // 向下滚动：标题立即折叠
                        scrollBehavior.state.heightOffset -= scrollDelta
                    } else {
                        // 向上滚动：仅当列表已到顶（grid 消费不掉的剩余量）才展开标题
                        val leftover = scrollDelta - gridConsumed
                        scrollBehavior.state.heightOffset -= leftover
                    }
                    if (gridConsumed != 0f) {
                        // 把 grid 真实滚动的偏移补偿给拖拽状态
                        compensateScroll(Offset(x = 0f, y = gridConsumed))
                    }
                }
            }
        }
        // 自动滚动结束，标题吸附到全展开/全折叠，与正常滑动一致
        scrollBehavior.settleTitle()
    }

    val deleteCount = selectedIds.size
    val allSelected = rules.isNotEmpty() && selectedIds.size == rules.size
    val selectAllState = when {
        selectedIds.isEmpty() -> ToggleableState.Off
        allSelected -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }

    val showLiveWallpaperGuide by viewModel.showLiveWallpaperGuide.collectAsState()

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().kyantLayerBackdrop(screenBackdrop)) {
    Scaffold(
        topBar = {
            val chromeProgress = ((welcomeEntryProgress.value - 0.30f) / 0.70f).coerceIn(0f, 1f)
            KyantProgressiveBlurTopBar(
                backdrop = topBarHazeState,
                exportedBackdrop = backButtonBackdrop,
                reserveBelow = 0.dp,
                modifier = Modifier.graphicsLayer {
                    alpha = chromeProgress
                    translationY = -12.dp.toPx() * (1f - chromeProgress)
                },
            ) {
                AnimatedContent(
                    targetState = Pair(isInSelectionMode, selectedIds.size),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(durationMillis = 200)) togetherWith
                                fadeOut(animationSpec = tween(durationMillis = 150))
                    },
                    label = "topbar-content"
                ) { (inSelectionMode, count) ->
                    TopAppBar(
                        title = if (inSelectionMode) {
                            if (count == 0) "请选择规则" else "已选择 $count 项"
                        } else {
                            "WallFlip"
                        },
                        largeTitle = if (inSelectionMode) {
                            if (count == 0) "请选择规则" else "已选择 $count 项"
                        } else {
                            "WallFlip"
                        },
                        scrollBehavior = scrollBehavior,
                        color = topBarColor,
                        navigationIcon = {
                            if (inSelectionMode) {
                                Spacer(Modifier.size(50.dp))
                            }
                        },
                        actions = {
                            Spacer(Modifier.size(50.dp).padding(end = 4.dp))
                            Spacer(Modifier.size(50.dp).padding(end = 4.dp))
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            end = paddingValues.calculateEndPadding(layoutDirection),
            bottom = paddingValues.calculateBottomPadding(),
        )
        val kyantBackdrop = rememberKyantLayerBackdrop()
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .kyantLayerBackdrop(kyantBackdrop)
            )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .kyantLayerBackdrop(topBarHazeState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = 0.dp, // 取消底部的硬性 Padding，允许内容沉底
                        )
                    )
            ) {
                val openLiveWallpaperChooser = {
                    LiveWallpaperHelper.openLiveWallpaperChooser(context)
                }

                if (!isLoaded && renderedRules.isEmpty()) {
                    // 数据尚未加载完毕，不显示任何内容（避免闪现空状态）
                } else if (renderedRules.isEmpty()) {
                    val contentProgress = ((welcomeEntryProgress.value - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = contentProgress
                                val s = 0.92f + 0.08f * contentProgress
                                scaleX = s; scaleY = s
                                translationY = 20.dp.toPx() * (1f - contentProgress)
                            }
                            .padding(
                                start = 12.dp,
                                top = paddingValues.calculateTopPadding() + 4.dp,
                                end = 12.dp,
                                bottom = 88.dp + paddingValues.calculateBottomPadding()
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val heightProgress by animateFloatAsState(
                            targetValue = if (showLiveWallpaperGuide) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
                            label = "guide_card_height"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    val animatedHeight = (placeable.height * heightProgress)
                                        .roundToInt()
                                        .coerceAtLeast(0)
                                    layout(placeable.width, animatedHeight) {
                                        placeable.placeRelative(0, 0)
                                    }
                                }
                        ) {
                            NavSharedElement(
                                key = LIVE_WALLPAPER_GUIDE_KEY,
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = heightProgress
                                    },
                            ) {
                                LiveWallpaperGuideCard(
                                    onDismiss = viewModel::dismissLiveWallpaperGuide,
                                    onOpenChooser = openLiveWallpaperChooser,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        EmptyState(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { coordinates ->
                                gridRootOffset = coordinates.positionInRoot()
                            }
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .pointerInput(isInSelectionMode) {
                                if (isInSelectionMode) {
                                    var touchPosition = Offset.Zero
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { touchOffset ->
                                            touchPosition = touchOffset
                                            selectionDragTouchPosition = touchPosition

                                            val itemInfo = findTouchedGridItem(
                                                layoutInfo = gridState.layoutInfo,
                                                itemBoundsById = ruleBoundsById,
                                                touchOffset = touchPosition
                                            )
                                            if (itemInfo != null) {
                                                val ruleId = itemInfo.key as? Long
                                                val anchorIdx = ruleId?.let { ruleIndexById[it] }

                                                selectionBaseSelectedIds = currentSelectedIds
                                                selectionDragShouldSelect = ruleId !in currentSelectedIds
                                                selectionAnchorIndex = anchorIdx
                                                selectionCurrentIndex = anchorIdx

                                                if (anchorIdx != null) {
                                                    applySelectionRange(anchorIdx)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            clearSelectionDragState()
                                        },
                                        onDragCancel = {
                                            clearSelectionDragState()
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            touchPosition += dragAmount
                                            selectionDragTouchPosition = touchPosition

                                            val anchor = selectionAnchorIndex
                                            if (anchor != null) {
                                                val itemInfo = findTouchedGridItem(
                                                    layoutInfo = gridState.layoutInfo,
                                                    itemBoundsById = ruleBoundsById,
                                                    touchOffset = touchPosition
                                                )
                                                val ruleId = itemInfo?.key as? Long
                                                val currentIdx = ruleId?.let { ruleIndexById[it] }

                                                if (currentIdx != null && currentIdx != selectionCurrentIndex) {
                                                    selectionCurrentIndex = currentIdx
                                                    applySelectionRange(currentIdx)
                                                }
                                            }
                                        }
                                    )
                                } else {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { touchOffset ->
                                            startDrag(touchOffset)
                                        },
                                        onDragEnd = {
                                            if (dragState is DragState.Dragging) {
                                                finishDrag(commitReorder = true)
                                            }
                                        },
                                        onDragCancel = {
                                            if (dragState is DragState.Dragging) {
                                                finishDrag(commitReorder = false)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (dragState is DragState.Dragging) {
                                                change.consume()
                                                updateDrag(dragAmount)
                                            }
                                        }
                                    )
                                }
                            },
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            top = paddingValues.calculateTopPadding() + 4.dp,
                            end = 12.dp,
                            bottom = 88.dp + paddingValues.calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(
                                key = "guide_card",
                                span = { androidx.compose.foundation.lazy.grid.GridItemSpan(gridColumns) }
                            ) {
                                val heightProgress by animateFloatAsState(
                                    targetValue = if (showLiveWallpaperGuide) 1f else 0f,
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
                                    label = "guide_card_height"
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .layout { measurable, constraints ->
                                            val placeable = measurable.measure(constraints)
                                            val animatedHeight = (placeable.height * heightProgress)
                                                .roundToInt()
                                                .coerceAtLeast(0)
                                            layout(placeable.width, animatedHeight) {
                                                placeable.placeRelative(0, 0)
                                            }
                                        }
                                ) {
                                    NavSharedElement(
                                        key = LIVE_WALLPAPER_GUIDE_KEY,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                alpha = heightProgress
                                            },
                                    ) {
                                        LiveWallpaperGuideCard(
                                            onDismiss = viewModel::dismissLiveWallpaperGuide,
                                            onOpenChooser = openLiveWallpaperChooser,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp)
                                        )
                                    }
                                }
                            }

                        itemsIndexed(renderedRules, key = { _, rule -> rule.id }) { index, rule ->
                            val isDragging = (dragState as? DragState.Dragging)?.ruleId == rule.id
                            val isSettling = (dragState as? DragState.Settling)?.ruleId == rule.id

                            // 计算被挤开的偏移
                            val displacedOffset = when (val state = dragState) {
                                is DragState.Dragging -> calculateDisplacedItemOffset(
                                    index = index,
                                    dragStartIndex = state.startIndex,
                                    dragTargetIndex = state.currentTargetIndex,
                                    layoutInfo = gridState.layoutInfo,
                                    gridColumns = gridColumns,
                                    horizontalSpacingPx = gridHorizontalSpacingPx
                                )
                                is DragState.Settling -> {
                                    // 🚨 关键修复：在 Settling 期间，被挤开的卡片保持 Dragging 时的偏移
                                    // 不要重新计算，避免因为 visualOrderOverride 更新导致偏移变化触发动画
                                    if (state.isCommitting) {
                                        // Committing 阶段：数据已更新，瞬间清零（不要动画）
                                        IntOffset.Zero
                                    } else {
                                        // 动画期间：保持 Dragging 时的偏移
                                        calculateDisplacedItemOffset(
                                            index = index,
                                            dragStartIndex = state.startIndex,
                                            dragTargetIndex = state.targetIndex,
                                            layoutInfo = gridState.layoutInfo,
                                            gridColumns = gridColumns,
                                            horizontalSpacingPx = gridHorizontalSpacingPx
                                        )
                                    }
                                }
                                else -> IntOffset.Zero
                            }

                            val animatedDisplacedOffset by animateIntOffsetAsState(
                                targetValue = displacedOffset,
                                animationSpec = if (dragState is DragState.Settling && (dragState as DragState.Settling).isCommitting) {
                                    // Committing 时瞬间清零，不要动画
                                    snap()
                                } else {
                                    dragShiftSpec
                                },
                                label = "displaced-${rule.id}"
                            )

                            // 阴影高度
                            val shadowElevation by animateFloatAsState(
                                targetValue = when {
                                    isDragging -> dragShadowElevationPx
                                    isSettling -> {
                                        val settling = dragState as DragState.Settling
                                        calculateSettleShadowElevation(
                                            startOffset = settling.startOffset,
                                            currentOffsetX = settleOffsetX.value,
                                            currentOffsetY = settleOffsetY.value,
                                            maxElevationPx = dragShadowElevationPx,
                                            maxDistancePx = settleShadowMaxDistancePx
                                        )
                                    }
                                    else -> 0f
                                },
                                animationSpec = dragShadowSpec,
                                label = "shadow-${rule.id}"
                            )

                            NavSharedElement(
                                key = "rule_card_${rule.id}",
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = tween(durationMillis = 120),
                                        placementSpec = cardPlacementSpec, // ✅ 核心 2：永远开启系统级避让动画
                                        fadeOutSpec = tween(durationMillis = 120)
                                    )
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        // 在所有状态下都更新 bounds，确保数据始终是最新的
                                        val position = coordinates.positionInRoot()
                                        val left = position.x - gridRootOffset.x
                                        val top = position.y - gridRootOffset.y
                                        val bounds = Rect(
                                            left = left,
                                            top = top,
                                            right = left + coordinates.size.width,
                                            bottom = top + coordinates.size.height
                                        )
                                        if (ruleBoundsById[rule.id] != bounds) {
                                            ruleBoundsById[rule.id] = bounds
                                        }
                                    }
                                    .graphicsLayer {
                                        val currentState = dragState
                                        if ((currentState is DragState.Dragging && currentState.ruleId == rule.id) ||
                                            (currentState is DragState.Settling && currentState.ruleId == rule.id)) {
                                            alpha = 0f
                                        } else {
                                            val delay = (index * 0.035f).coerceAtMost(0.18f)
                                            val local = ((welcomeEntryProgress.value - delay) / (1f - delay)).coerceIn(0f, 1f)
                                            alpha = local
                                            val s = 0.86f + 0.14f * local
                                            scaleX = s; scaleY = s
                                            val bounds = ruleBoundsById[rule.id]
                                            if (bounds != null) {
                                                val gridCenterX = gridRootOffset.x + (size.width / 2f)
                                                val gridCenterY = gridRootOffset.y + (size.height / 2f)
                                                val cardCenterX = bounds.left + bounds.width / 2f
                                                val cardCenterY = bounds.top + bounds.height / 2f
                                                translationX = (gridCenterX - cardCenterX) * (1f - local) * 0.18f
                                                translationY = (gridCenterY - cardCenterY) * (1f - local) * 0.18f
                                            }
                                        }
                                    }
                                    .zIndex(when {
                                        isDragging || isSettling -> 1f
                                        else -> 0f
                                    })
                            ) {
                                RuleCard(
                                    rule = rule,
                                    onToggleEnabled = { viewModel.toggleRuleEnabled(rule) },
                                    onClick = if (isInSelectionMode) {
                                        { viewModel.toggleSelection(rule.id) }
                                    } else {
                                        {
                                            nav.push(
                                                item = com.xz.wallflip.navigation.Screen.RuleEditor(rule.id, sharedKey = "rule_card_${rule.id}"),
                                                type = NavTransitionType.Zoom,
                                                sharedKey = "rule_card_${rule.id}"
                                            )
                                        }
                                    },
                                    backdrop = kyantBackdrop,
                                    selected = rule.id in selectedIds,
                                    inSelectionMode = isInSelectionMode,
                                    onLongPress = null,
                                    onToggleBoundsInRoot = { rect ->
                                        if (rect == null) {
                                            toggleBoundsById.remove(rule.id)
                                        } else {
                                            // 转换到 grid 坐标系（与 ruleBoundsById / startDrag 的 touchOffset 一致）
                                            toggleBoundsById[rule.id] = Rect(
                                                left = rect.left - gridRootOffset.x,
                                                top = rect.top - gridRootOffset.y,
                                                right = rect.right - gridRootOffset.x,
                                                bottom = rect.bottom - gridRootOffset.y
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 🚀 新的顶层 Overlay 渲染（解决回收导致消失的问题） 🚀
                    val overlayState = dragState

                    val liftedShadowElevationTarget = when (val state = overlayState) {
                        is DragState.Dragging -> dragShadowElevationPx
                        is DragState.Settling -> calculateSettleShadowElevation(
                            startOffset = state.startOffset,
                            currentOffsetX = settleOffsetX.value,
                            currentOffsetY = settleOffsetY.value,
                            maxElevationPx = dragShadowElevationPx,
                            maxDistancePx = settleShadowMaxDistancePx
                        )
                        else -> 0f
                    }
                    val liftedShadowElevation by animateFloatAsState(
                        targetValue = liftedShadowElevationTarget,
                        animationSpec = dragShadowSpec,
                        label = "overlay-shadow"
                    )

                    if (overlayState is DragState.Dragging || overlayState is DragState.Settling) {
                        val ruleId = when (overlayState) {
                            is DragState.Dragging -> overlayState.ruleId
                            is DragState.Settling -> overlayState.ruleId
                            else -> null
                        }
                        val liftedRule = ruleId?.let { id -> renderedRules.firstOrNull { it.id == id } }

                        if (liftedRule != null) {
                            val liftedItemSize = when (overlayState) {
                                is DragState.Dragging -> IntSize(overlayState.itemBounds.width.roundToInt(), overlayState.itemBounds.height.roundToInt())
                                is DragState.Settling -> overlayState.itemSize
                                else -> IntSize.Zero
                            }

                            val liftedCardOffset = when (overlayState) {
                                is DragState.Dragging -> {
                                    // 拖拽逻辑：直接使用相对于根布局的实时位置（由初始位置 + 拖动位移决定）
                                    // 注意：这里不需要加 scrollOffset，因为 Overlay 本身就在根布局坐标系下，
                                    // 随手而动即可，列表滚动的补偿仅用于碰撞检测。
                                    IntOffset(
                                        x = (overlayState.itemBounds.left + overlayState.dragOffset.x).roundToInt(),
                                        y = (overlayState.itemBounds.top + overlayState.dragOffset.y).roundToInt()
                                    )
                                }
                                is DragState.Settling -> {
                                    // 直接使用目标卡片的实时位置，不依赖 visualDelta
                                    val targetRule = renderedRules.getOrNull(overlayState.targetIndex)
                                    val targetBounds = targetRule?.let { ruleBoundsById[it.id] }

                                    if (targetBounds != null) {
                                        // 使用目标卡片的实时边界 + 动画偏移
                                        IntOffset(
                                            x = (targetBounds.left + settleOffsetX.value).roundToInt(),
                                            y = (targetBounds.top + settleOffsetY.value).roundToInt()
                                        )
                                    } else {
                                        // 兜底：使用估算位置
                                        val rawTargetSlotPos = gridSlotOffsetForIndex(
                                            layoutInfo = gridState.layoutInfo,
                                            targetIndex = overlayState.targetIndex,
                                            gridColumns = gridColumns,
                                            horizontalSpacingPx = gridHorizontalSpacingPx
                                        ) ?: overlayState.initialTargetSlot

                                        IntOffset(
                                            x = (rawTargetSlotPos.x + overlayState.visualDelta.x + settleOffsetX.value).roundToInt(),
                                            y = (rawTargetSlotPos.y + overlayState.visualDelta.y + settleOffsetY.value).roundToInt()
                                        )
                                    }
                                }
                                else -> IntOffset.Zero
                            }

                            Box(
                                modifier = Modifier
                                    .offset { liftedCardOffset }
                                    .size(
                                        width = with(density) { liftedItemSize.width.toDp() },
                                        height = with(density) { liftedItemSize.height.toDp() }
                                    )
                                    .zIndex(2f)
                                    .graphicsLayer {
                                        shadowElevation = liftedShadowElevation
                                        shape = dragShadowShape
                                        clip = true
                                    }
                            ) {
                                RuleCard(
                                    rule = liftedRule,
                                    onToggleEnabled = {},
                                    onClick = {},
                                    backdrop = kyantBackdrop,
                                    selected = liftedRule.id in selectedIds,
                                    inSelectionMode = isInSelectionMode,
                                    onLongPress = null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                }

                updateInfo?.let { info ->
                    com.xz.wallflip.update.UpdateDialog(
                        info = info,
                        backdrop = screenBackdrop,
                        onDismiss = { updateInfo = null },
                        onStartDownload = {
                            com.xz.wallflip.update.pendingUpdateForNavigation = info
                            updateInfo = null
                            nav.push(
                                item = com.xz.wallflip.navigation.Screen.Changelog,
                                type = NavTransitionType.SwipeRight,
                            )
                        }
                    )
                }

                if (!isInSelectionMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = paddingValues.calculateBottomPadding())
                            .zIndex(3f),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        val fabProgress = ((welcomeEntryProgress.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier.graphicsLayer {
                                alpha = fabProgress
                                val s = 0.88f + 0.12f * fabProgress
                                scaleX = s; scaleY = s
                                translationY = 16.dp.toPx() * (1f - fabProgress)
                            }
                        ) {
                            floatingActionButton()
                        }
                    }
                }
            }
        }
        }
    }
        LiquidButtonPresence(visible = isInSelectionMode) { alpha, blurRadius ->
            FloatingLiquidBackButton(
                onClick = { viewModel.exitSelectionMode() },
                backdrop = backButtonBackdrop,
                iconRes = R.drawable.cresto_ic_xmark_bold,
                iconSize = androidx.compose.ui.unit.DpSize(width = 32.dp, height = 32.dp),
                iconOffsetX = 0.dp,
                contentAlpha = alpha,
                contentBlurRadius = blurRadius,
            )
        }

        // 右侧浮层液态玻璃按钮（悬浮在 TopAppBar 之上，不受 clipToBounds 裁切）
        val deleteEnabled = selectedIds.isNotEmpty()
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 12.dp, top = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val chromeProgress = ((welcomeEntryProgress.value - 0.30f) / 0.70f).coerceIn(0f, 1f)
            LiquidButton(
                onClick = if (isInSelectionMode) {
                    { viewModel.toggleSelectAll() }
                } else {
                    { viewModel.enterSelectionMode() }
                },
                backdrop = backButtonBackdrop,
                modifier = Modifier
                    .size(50.dp)
                    .graphicsLayer { alpha = chromeProgress },
                minWidth = 50.dp,
                minHeight = 50.dp,
                contentPadding = PaddingValues(0.dp),
                shadow = {
                    com.kyant.backdrop.shadow.Shadow(
                        radius = 20.dp,
                        offset = androidx.compose.ui.unit.DpOffset(0.dp, 2.dp),
                        color = Color.Black.copy(alpha = 0.14f),
                    )
                },
            ) {
                LiquidButtonIconTransition(state = isInSelectionMode) { inSelection ->
                    Icon(
                        imageVector = if (inSelection) MiuixIcons.SelectAll else MiuixIcons.Edit,
                        contentDescription = if (inSelection) "全选" else "编辑",
                        tint = MiuixTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            LiquidButton(
                onClick = if (isInSelectionMode) {
                    {
                        if (deleteEnabled) {
                            deleteDialogCount = selectedIds.size
                            deleteDialog.showDialog(
                                title = "删除 ${selectedIds.size} 项规则？",
                                message = "所选规则将从此设备上删除，包括规则的触发设定与壁纸效果。删除后不可恢复",
                                items = listOf(
                                    DialogItemData("取消", isPrimary = false) { },
                                    DialogItemData("删除", isDestructive = true) {
                                        viewModel.deleteSelected()
                                    }
                                )
                            )
                        }
                    }
                } else {
                    { nav.push(com.xz.wallflip.navigation.Screen.Settings, NavTransitionType.SwipeRight) }
                },
                backdrop = backButtonBackdrop,
                modifier = Modifier
                    .size(50.dp)
                    .graphicsLayer { alpha = chromeProgress },
                minWidth = 50.dp,
                minHeight = 50.dp,
                contentPadding = PaddingValues(0.dp),
                isInteractive = !isInSelectionMode || deleteEnabled,
                shadow = {
                    com.kyant.backdrop.shadow.Shadow(
                        radius = 20.dp,
                        offset = androidx.compose.ui.unit.DpOffset(0.dp, 2.dp),
                        color = Color.Black.copy(alpha = 0.14f),
                    )
                },
            ) {
                LiquidButtonIconTransition(state = isInSelectionMode) { inSelection ->
                    if (inSelection) {
                        Icon(
                            imageVector = MiuixIcons.Delete,
                            contentDescription = "删除",
                            tint = if (!deleteEnabled) {
                                MiuixTheme.colorScheme.disabledOnSurface
                            } else {
                                MiuixTheme.colorScheme.onBackground
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.cresto_ic_gear),
                            contentDescription = "设置",
                            colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onBackground),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
        } // screenBackdrop Box
        WallFlipDialog(dialogState = deleteDialog, backdrop = screenBackdrop)
    }
}

private fun List<WallpaperRule>.moveItem(fromIndex: Int, toIndex: Int): List<WallpaperRule> {
    if (fromIndex == toIndex || fromIndex !in indices) return this

    val reordered = toMutableList()
    val moved = reordered.removeAt(fromIndex)
    reordered.add(toIndex.coerceIn(0, reordered.size), moved)
    return reordered
}

private fun gridSlotOffsetForIndex(
    layoutInfo: LazyGridLayoutInfo,
    targetIndex: Int,
    gridColumns: Int,
    horizontalSpacingPx: Float
): IntOffset? {
    // 如果目标在可见区域，直接使用 Grid 视口坐标（与 ruleBoundsById 相同坐标系）
    layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }?.let { item ->
        return IntOffset(item.offset.x, item.offset.y)
    }

    // 否则估算位置（仍在 Grid 视口坐标系内）
    val anchor = layoutInfo.visibleItemsInfo
        .firstOrNull { it.index >= 0 && it.size.width > 0 && it.size.height > 0 }
        ?: return null

    return estimateGridSlotVisualOffset(
        currentOffset = anchor.offset,
        currentSize = anchor.size,
        currentIndex = anchor.index,
        targetIndex = targetIndex,
        gridColumns = gridColumns,
        horizontalSpacingPx = horizontalSpacingPx,
        mainAxisSpacingPx = layoutInfo.mainAxisItemSpacing
    )
}

private fun calculateDisplacedItemOffset(
    index: Int,
    dragStartIndex: Int,
    dragTargetIndex: Int?,
    layoutInfo: LazyGridLayoutInfo,
    gridColumns: Int,
    horizontalSpacingPx: Float
): IntOffset {
    val targetIndex = dragTargetIndex ?: return IntOffset.Zero
    if (dragStartIndex == -1 || targetIndex == dragStartIndex) return IntOffset.Zero

    val slotIndex = when {
        dragStartIndex < targetIndex && index in (dragStartIndex + 1)..targetIndex -> index - 1
        dragStartIndex > targetIndex && index in targetIndex until dragStartIndex -> index + 1
        else -> return IntOffset.Zero
    }

    val currentInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        ?: return IntOffset.Zero

    // 优先使用可见项的实际位置
    val slotOffset = layoutInfo.visibleItemsInfo.firstOrNull { it.index == slotIndex }?.offset
        ?: run {
            // 估算时添加边界检查
            val estimated = estimateGridSlotOffset(
                currentInfo = currentInfo,
                currentIndex = index,
                targetIndex = slotIndex,
                gridColumns = gridColumns,
                horizontalSpacingPx = horizontalSpacingPx,
                mainAxisSpacingPx = layoutInfo.mainAxisItemSpacing
            )

            // 验证估算结果的合理性
            val maxOffset = layoutInfo.viewportEndOffset + currentInfo.size.height
            val minOffset = layoutInfo.viewportStartOffset - currentInfo.size.height

            if (estimated.y < minOffset || estimated.y > maxOffset) {
                // 估算结果超出合理范围，返回零偏移（不移动）
                return IntOffset.Zero
            }

            estimated
        }

    return IntOffset(
        x = slotOffset.x - currentInfo.offset.x,
        y = slotOffset.y - currentInfo.offset.y
    )
}

private fun estimateGridSlotOffset(
    currentInfo: LazyGridItemInfo,
    currentIndex: Int,
    targetIndex: Int,
    gridColumns: Int,
    horizontalSpacingPx: Float,
    mainAxisSpacingPx: Int
): IntOffset {
    val currentColumn = if (currentInfo.column != LazyGridItemInfo.UnknownColumn) {
        currentInfo.column
    } else {
        currentIndex % gridColumns
    }
    val currentRow = if (currentInfo.row != LazyGridItemInfo.UnknownRow) {
        currentInfo.row
    } else {
        currentIndex / gridColumns
    }
    val targetColumn = targetIndex % gridColumns
    val targetRow = targetIndex / gridColumns

    return IntOffset(
        x = currentInfo.offset.x +
                ((targetColumn - currentColumn) * (currentInfo.size.width + horizontalSpacingPx)).roundToInt(),
        y = currentInfo.offset.y +
                (targetRow - currentRow) * (currentInfo.size.height + mainAxisSpacingPx)
    )
}

private fun estimateGridSlotVisualOffset(
    currentOffset: IntOffset,
    currentSize: IntSize,
    currentIndex: Int,
    targetIndex: Int,
    gridColumns: Int,
    horizontalSpacingPx: Float,
    mainAxisSpacingPx: Int
): IntOffset {
    val currentColumn = currentIndex % gridColumns
    val currentRow = currentIndex / gridColumns
    val targetColumn = targetIndex % gridColumns
    val targetRow = targetIndex / gridColumns

    return IntOffset(
        x = currentOffset.x +
                ((targetColumn - currentColumn) * (currentSize.width + horizontalSpacingPx)).roundToInt(),
        y = currentOffset.y +
                (targetRow - currentRow) * (currentSize.height + mainAxisSpacingPx)
    )
}

private data class IndexedGridBounds(
    val index: Int,
    val bounds: Rect
)

private fun calculateSettleShadowElevation(
    startOffset: IntOffset,
    currentOffsetX: Float,
    currentOffsetY: Float,
    maxElevationPx: Float,
    maxDistancePx: Float
): Float {
    val startDistance = startOffset.distance()
    if (startDistance <= 1f || maxDistancePx <= 0f) return 0f

    val currentDistance = distance(currentOffsetX, currentOffsetY)
    val remaining = (currentDistance / startDistance).coerceIn(0f, 1f)
    val pathStrength = (startDistance / maxDistancePx).coerceIn(0.24f, 1f)

    return maxElevationPx * pathStrength * remaining * remaining
}

private fun findDragTargetIndex(
    layoutInfo: LazyGridLayoutInfo,
    dragCenter: Offset,
    fallbackIndex: Int
): Int? {
    val visibleItems = layoutInfo.visibleItemsInfo
        // 只取规则卡片（Long key），跳过 guide_card（String key）；grid index 减 1 对齐 rules index
        .filter { it.key is Long && it.size.width > 0 && it.size.height > 0 }
        .map { item ->
            val bounds = Rect(
                left = item.offset.x.toFloat(),
                top = item.offset.y.toFloat(),
                right = (item.offset.x + item.size.width).toFloat(),
                bottom = (item.offset.y + item.size.height).toFloat()
            )
            IndexedGridBounds(index = item.index - 1, bounds = bounds)
        }

    if (visibleItems.isEmpty()) return fallbackIndex.takeIf { it >= 0 }

    // 优先查找包含拖拽中心的卡片
    visibleItems.firstOrNull { it.bounds.containsPoint(dragCenter) }?.let { return it.index }

    // 否则返回最近的卡片
    return visibleItems.minByOrNull { item ->
        val center = item.bounds.center
        val dx = dragCenter.x - center.x
        val dy = dragCenter.y - center.y
        dx * dx + dy * dy
    }?.index ?: fallbackIndex.takeIf { it >= 0 }
}

private fun findTouchedGridItem(
    layoutInfo: LazyGridLayoutInfo,
    itemBoundsById: Map<Long, Rect>,
    touchOffset: Offset
): LazyGridItemInfo? {
    return layoutInfo.visibleItemsInfo.firstOrNull { item ->
        val ruleId = item.key as? Long ?: return@firstOrNull false
        val bounds = itemBoundsById[ruleId] ?: return@firstOrNull false
        bounds.containsPoint(touchOffset)
    }
}

private fun calculateSelectionAutoScrollDelta(
    layoutInfo: LazyGridLayoutInfo,
    touchPosition: Offset,
    topEdgeThresholdPx: Float,
    bottomEdgeThresholdPx: Float,
    maxSpeedPxPerSecond: Float,
    frameDeltaSeconds: Float
): Float {
    if (frameDeltaSeconds <= 0f) return 0f

    val visibleTop = layoutInfo.viewportStartOffset.coerceAtLeast(0).toFloat()
    val visibleBottom = layoutInfo.viewportEndOffset.toFloat()
    if (visibleBottom <= visibleTop) return 0f

    val topProximity = ((topEdgeThresholdPx - (touchPosition.y - visibleTop)) / topEdgeThresholdPx)
        .coerceIn(0f, 1f)
    val bottomProximity = ((bottomEdgeThresholdPx - (visibleBottom - touchPosition.y)) / bottomEdgeThresholdPx)
        .coerceIn(0f, 1f)
    val velocity = when {
        bottomProximity > topProximity -> bottomProximity * bottomProximity * maxSpeedPxPerSecond
        topProximity > 0f -> -topProximity * topProximity * maxSpeedPxPerSecond
        else -> 0f
    }

    return velocity * frameDeltaSeconds
}

private fun calculateAutoScrollDelta(
    layoutInfo: LazyGridLayoutInfo,
    touchPosition: Offset, // 改为使用手指位置
    draggedItemSize: IntSize,
    topEdgeThresholdPx: Float,
    bottomEdgeThresholdPx: Float,
    maxSpeedPxPerSecond: Float,
    frameDeltaSeconds: Float
): Float {
    if (draggedItemSize == IntSize.Zero || frameDeltaSeconds <= 0f) return 0f

    val visibleTop = layoutInfo.viewportStartOffset.coerceAtLeast(0).toFloat()
    val visibleBottom = layoutInfo.viewportEndOffset.toFloat()
    if (visibleBottom <= visibleTop) return 0f

    // 使用手指触摸位置而不是卡片位置
    val fingerY = touchPosition.y
    val topProximity = ((topEdgeThresholdPx - (fingerY - visibleTop)) / topEdgeThresholdPx)
        .coerceIn(0f, 1f)
    val bottomProximity = ((bottomEdgeThresholdPx - (visibleBottom - fingerY)) / bottomEdgeThresholdPx)
        .coerceIn(0f, 1f)
    val velocity = when {
        bottomProximity > topProximity ->
            bottomProximity * bottomProximity * bottomProximity * maxSpeedPxPerSecond // 三次曲线
        topProximity > 0f ->
            -topProximity * topProximity * topProximity * maxSpeedPxPerSecond // 三次曲线
        else -> 0f
    }

    return velocity * frameDeltaSeconds
}

private fun Rect.containsPoint(point: Offset): Boolean {
    return point.x >= left &&
            point.x < right &&
            point.y >= top &&
            point.y < bottom
}

private fun IntOffset.distance(): Float {
    return distance(x.toFloat(), y.toFloat())
}

private fun distance(x: Float, y: Float): Float {
    return sqrt(x * x + y * y)
}

/**
 * 自动滚动结束后，把 TopAppBar 标题吸附到「全展开」或「全折叠」，避免停在中间态。
 * 复刻 MIUIX 内部 settleAppBar 的 snap 逻辑（collapsedFraction < 0.5 → 展开，否则折叠）。
 */
private suspend fun ScrollBehavior.settleTitle() {
    val spec = snapAnimationSpec ?: return
    if (state.heightOffset < 0f && state.heightOffset > state.heightOffsetLimit) {
        val target = if (state.collapsedFraction < 0.5f) 0f else state.heightOffsetLimit
        androidx.compose.animation.core.AnimationState(initialValue = state.heightOffset)
            .animateTo(target, animationSpec = spec) {
                state.heightOffset = value
            }
    }
}

@Composable
private fun LiveWallpaperGuideCard(
    onDismiss: () -> Unit,
    onOpenChooser: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        insideMargin = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "激活动态壁纸",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "需要将 WallFlip 设置为系统动态壁纸才能实现自动切换功能。",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions
            )
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    text = "暂不设置",
                    onClick = onDismiss
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    text = "立即前往",
                    onClick = onOpenChooser,
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = MiuixIcons.Photos,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.4f)
            )
            Text(
                text = "还没有换壁纸规则",
                color = MiuixTheme.colorScheme.onBackground,
                style = MiuixTheme.textStyles.title3
            )
            Text(
                text = "点击右下角按钮添加第一条规则",
                color = MiuixTheme.colorScheme.onSurfaceVariantActions
            )
        }
    }
}

@Composable
fun RuleCard(
    rule: WallpaperRule,
    onToggleEnabled: () -> Unit,
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    inSelectionMode: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    onToggleBoundsInRoot: (Rect?) -> Unit = {}
) {
    val animationDuration = 300

    Card(
        modifier = modifier,
        onClick = onClick,
        onLongPress = onLongPress,
        insideMargin = PaddingValues(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TiledWallpaperThumbnail(
                        source = rule.dayLockWallpaper,
                        modifier = Modifier.weight(1f)
                    )
                    TiledWallpaperThumbnail(
                        source = rule.nightLockWallpaper ?: rule.dayLockWallpaper,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rule.name,
                        style = MiuixTheme.textStyles.main,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = getTriggerDescription(rule.trigger),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(enabled = rule.enabled)

                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 32.dp)
                            .onGloballyPositioned { coordinates ->
                                val pos = coordinates.positionInRoot()
                                onToggleBoundsInRoot(
                                    Rect(
                                        left = pos.x,
                                        top = pos.y,
                                        right = pos.x + coordinates.size.width,
                                        bottom = pos.y + coordinates.size.height
                                    )
                                )
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !inSelectionMode,
                            enter = fadeIn(animationSpec = tween(animationDuration)) +
                                    scaleIn(initialScale = 0.8f, animationSpec = tween(animationDuration)),
                            exit = fadeOut(animationSpec = tween(animationDuration)) +
                                    scaleOut(targetScale = 0.8f, animationSpec = tween(animationDuration))
                        ) {
                            com.xz.wallflip.ui.components.liquid.LiquidToggle(
                                selected = { rule.enabled },
                                onSelect = { onToggleEnabled() },
                                backdrop = backdrop,
                                allowToggleOff = false,
                                modifier = Modifier.pointerInput(Unit) {
                                    // 拦截开关区域内的 down 和按住期间的 move（Main pass）：
                                    // LiquidToggle 自身（子节点）在 Main pass 先处理手势（横向滑动切换），
                                    // 此 wrapper 随后消费 down + move，使父 Card 的 onClick 取消、
                                    // 且纵向 move 不会被 LazyVerticalGrid 当成列表滚动。
                                    // 关键：绝不消费 up——开关自身的点按/拖动切换依赖 up 完成。
                                    awaitEachGesture {
                                        awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Main
                                        ).consume()
                                        do {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Main)
                                            event.changes.forEach { change ->
                                                if (change.pressed) change.consume()
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = inSelectionMode,
                            enter = fadeIn(animationSpec = tween(animationDuration)) +
                                    scaleIn(initialScale = 0.8f, animationSpec = tween(animationDuration)),
                            exit = fadeOut(animationSpec = tween(animationDuration)) +
                                    scaleOut(targetScale = 0.8f, animationSpec = tween(animationDuration))
                        ) {
                            Checkbox(
                                state = if (selected) ToggleableState.On else ToggleableState.Off,
                                onClick = null,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TiledWallpaperThumbnail(
    source: WallpaperSource?,
    modifier: Modifier = Modifier
) {
    val frameShape = miuixShape(12.dp)
    val spacing = 8.dp
    Box(
        modifier = modifier
            .border(
                width = 4.dp,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.18f),
                shape = frameShape
            )
            .padding(spacing)
    ) {
        WallpaperThumbnail(
            source = source,
            size = null,
            showBorder = false,
            showBackground = true,
            cacheTier = com.xz.wallflip.ui.components.ThumbnailCacheTier.THUMB,
        )
    }
}

@Composable
fun StatusPill(enabled: Boolean) {
    val backgroundColor = if (enabled) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.08f)
    }
    val textColor = if (enabled) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantActions
    }

    Box(
        modifier = Modifier
            .background(
                color = backgroundColor,
                shape = miuixShape(12.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (enabled) "已启用" else "已禁用",
            style = MiuixTheme.textStyles.body2,
            color = textColor
        )
    }
}

private fun getTriggerDescription(trigger: TriggerCondition): String {
    return when (trigger) {
        is TriggerCondition.FixedTime -> "${trigger.startTime} - ${trigger.endTime} 定时"
        TriggerCondition.SystemThemeMode -> "跟随系统"
        is TriggerCondition.SunriseSunset -> {
            val (lat, lng) = if (trigger.latitude != null && trigger.longitude != null) {
                trigger.latitude to trigger.longitude
            } else {
                com.xz.wallflip.domain.sunrisesunset.SunriseSunsetCalculator.getTimezoneCenterLocation(java.time.ZoneId.systemDefault())
            }
            val result = com.xz.wallflip.domain.sunrisesunset.SunriseSunsetCalculator.calculate(
                date = java.time.LocalDate.now(),
                latitude = lat,
                longitude = lng,
                zoneId = java.time.ZoneId.systemDefault()
            )
            val sr = result.sunrise?.plusMinutes(trigger.sunriseOffsetMinutes.toLong())
            val ss = result.sunset?.plusMinutes(trigger.sunsetOffsetMinutes.toLong())
            when {
                sr != null && ss != null -> "日出 $sr · 日落 $ss"
                result.sunset == null -> "极昼"
                else -> "极夜"
            }
        }
    }
}

/**
 * 液态玻璃按钮图标切换动画：缩小+模糊 → 切换内容 → 弹性放大+去模糊，整体约 0.5s。
 */
@Composable
private fun LiquidButtonIconTransition(
    state: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Boolean) -> Unit,
) {
    var displayedState by remember { mutableStateOf(state) }
    val progress = remember { Animatable(0f) }
    val targetBlurRadius = with(LocalDensity.current) { 8.dp.toPx() }

    LaunchedEffect(state) {
        if (displayedState == state && progress.value == 0f) return@LaunchedEffect
        progress.snapTo(0f)
        // 并行：progress >= 0.5 时切换图标，无缝衔接
        launch {
            snapshotFlow { progress.value }.first { it >= 0.5f }
            displayedState = state
        }
        progress.animateTo(1f, tween(500))
        progress.snapTo(0f)
    }

    val blurVal = (sin(progress.value * Math.PI).toFloat() * targetBlurRadius).coerceAtLeast(0f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.graphicsLayer {
            renderEffect = if (blurVal > 0.1f) {
                BlurEffect(blurVal, blurVal, TileMode.Decal)
            } else null
        }
    ) {
        content(displayedState)
    }
}

/**
 * 液态玻璃按钮出现/消失动画：可见时模糊淡入，隐藏时模糊淡出。
 * 把 alpha/blur 值通过参数暴露给 content，不用外层 graphicsLayer 包裹，避免截断阴影。
 */
@Composable
private fun LiquidButtonPresence(
    visible: Boolean,
    content: @Composable (alpha: Float, blurRadius: Float) -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val targetBlurRadius = with(LocalDensity.current) { 10.dp.toPx() }

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            progress.animateTo(1f, tween(350))
        } else {
            progress.animateTo(0f, tween(250))
            mounted = false
        }
    }

    if (mounted) {
        val blurVal = ((1f - progress.value) * targetBlurRadius).coerceAtLeast(0f)
        content(progress.value, blurVal)
    }
}