package com.xz.wallflip.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape

// 拖拽状态机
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
        val itemSize: IntSize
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
    floatingActionButton: @Composable () -> Unit = {}
) {
    val rules by viewModel.rules.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isInSelectionMode by viewModel.isInSelectionMode.collectAsState()
    val density = LocalDensity.current
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberTopBarBlurBackdrop()
    val configuration = LocalConfiguration.current
    val gridColumns = if (configuration.screenWidthDp >= 600) 3 else 2
    val gridHorizontalSpacingPx = with(density) { 8.dp.toPx() }
    val gridState = rememberLazyGridState()
    val topBarColor = Color.Transparent
    val scope = rememberCoroutineScope()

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
    val dragAutoScrollEdgePx = with(density) { 108.dp.toPx() }
    val dragAutoScrollMaxSpeedPx = with(density) { 1800.dp.toPx() }
    val dragShadowShape = RoundedCornerShape(16.dp)

    // 新的状态管理（重构后）
    var dragState by remember { mutableStateOf<DragState>(DragState.Idle) }
    var visualOrderOverride by remember { mutableStateOf<List<Long>?>(null) }
    var gridRootOffset by remember { mutableStateOf(Offset.Zero) }
    val ruleBoundsById = remember { mutableStateMapOf<Long, Rect>() }
    val settleOffsetX = remember { Animatable(0f) }
    val settleOffsetY = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    // 选择模式状态
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectionDragTouchPosition by remember { mutableStateOf<Offset?>(null) }
    var selectionAnchorIndex by remember { mutableStateOf<Int?>(null) }
    var selectionCurrentIndex by remember { mutableStateOf<Int?>(null) }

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

    // 新的拖拽逻辑（重构后）
    fun startDrag(touchOffset: Offset) {
        if (dragState != DragState.Idle) return

        val itemInfo = findTouchedGridItem(
            layoutInfo = gridState.layoutInfo,
            itemBoundsById = ruleBoundsById,
            touchOffset = touchOffset
        ) ?: return

        val ruleId = itemInfo.key as? Long ?: return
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
            itemSize = itemInfo.size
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
            currentTargetIndex = newTargetIndex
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

        if (commitReorder && dragging.startIndex != dragging.currentTargetIndex) {
            // ✅ 因为列表已实时重排，目标卡片所在的网格已经是最终物理坑位，直接拿它作终点
            val targetBounds = ruleBoundsById[dragging.ruleId] ?: dragging.itemBounds
            
            val startOffsetFromTarget = IntOffset(
                x = (currentAbsX - targetBounds.left).roundToInt(),
                y = (currentAbsY - targetBounds.top).roundToInt()
            )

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
                    val finalRules = rules.moveItem(dragging.startIndex, dragging.currentTargetIndex)
                    viewModel.reorderRules(finalRules)
                    dragState = DragState.Idle
                }
            }
        } else {
            // 取消拖拽或原地松手：瞬间恢复原顺序即可
            visualOrderOverride = null 
            dragState = DragState.Idle
        }
    }

    fun selectTouchedRule(touchOffset: Offset) {
        val itemInfo = findTouchedGridItem(
            layoutInfo = gridState.layoutInfo,
            itemBoundsById = ruleBoundsById,
            touchOffset = touchOffset
        ) ?: return
        val ruleId = itemInfo.key as? Long ?: return
        viewModel.selectRule(ruleId)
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
                    edgeThresholdPx = dragAutoScrollEdgePx,
                    maxSpeedPxPerSecond = dragAutoScrollMaxSpeedPx,
                    frameDeltaSeconds = frameDeltaSeconds
                )
                if (scrollDelta != 0f) {
                    gridState.dispatchRawDelta(scrollDelta)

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
                            viewModel.selectRuleRange(anchor, currentIdx)
                        }
                    }
                }
            }
        }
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
                    dragStartOffset = IntOffset(
                        x = current.itemBounds.left.roundToInt(),
                        y = current.itemBounds.top.roundToInt()
                    ),
                    dragOffset = current.dragOffset,
                    draggedItemSize = IntSize(
                        width = current.itemBounds.width.roundToInt(),
                        height = current.itemBounds.height.roundToInt()
                    ),
                    edgeThresholdPx = dragAutoScrollEdgePx,
                    maxSpeedPxPerSecond = dragAutoScrollMaxSpeedPx,
                    frameDeltaSeconds = frameDeltaSeconds
                )
                if (scrollDelta != 0f) {
                    val nestedAvailable = Offset(x = 0f, y = -scrollDelta)
                    val preConsumed = scrollBehavior.nestedScrollConnection.onPreScroll(
                        available = nestedAvailable,
                        source = NestedScrollSource.UserInput
                    )
                    val gridAvailable = nestedAvailable - preConsumed
                    val gridDelta = -gridAvailable.y
                    val gridConsumed = if (gridDelta != 0f) {
                        gridState.dispatchRawDelta(gridDelta)
                    } else {
                        0f
                    }
                    val nestedConsumed = Offset(x = 0f, y = -gridConsumed)
                    val nestedRemaining = gridAvailable - nestedConsumed
                    val postConsumed = scrollBehavior.nestedScrollConnection.onPostScroll(
                        consumed = nestedConsumed,
                        available = nestedRemaining,
                        source = NestedScrollSource.UserInput
                    )
                    if (preConsumed.y != 0f || gridConsumed != 0f || postConsumed.y != 0f) {
                        // 核心修复：提取底层发生的真实滚动总偏移，补偿给拖拽状态
                        val totalCompensation = -(preConsumed.y + nestedConsumed.y + postConsumed.y)
                        if (totalCompensation != 0f) {
                            compensateScroll(Offset(x = 0f, y = totalCompensation))
                        }
                    }
                }
            }
        }
        scrollBehavior.nestedScrollConnection.onPostFling(
            consumed = Velocity.Zero,
            available = Velocity.Zero
        )
    }

    val deleteCount = selectedIds.size
    val allSelected = rules.isNotEmpty() && selectedIds.size == rules.size
    val selectAllState = when {
        selectedIds.isEmpty() -> ToggleableState.Off
        allSelected -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                AnimatedContent(
                    targetState = Pair(isInSelectionMode, selectedIds.size),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(durationMillis = 200)) togetherWith
                                fadeOut(animationSpec = tween(durationMillis = 150))
                    },
                    label = "topbar-content"
                ) { (inSelectionMode, count) ->
                    TopAppBar(
                        title = if (inSelectionMode) "已选择 $count 项" else "壁纸切换",
                        largeTitle = if (inSelectionMode) "已选择 $count 项" else "壁纸切换",
                        scrollBehavior = scrollBehavior,
                        color = topBarColor,
                        navigationIcon = {
                            if (inSelectionMode) {
                                IconButton(onClick = { viewModel.exitSelectionMode() }) {
                                    Icon(MiuixIcons.Back, contentDescription = "退出选择")
                                }
                            }
                        },
                        actions = {
                            if (inSelectionMode) {
                                IconButton(onClick = { viewModel.toggleSelectAll() }) {
                                    Icon(MiuixIcons.SelectAll, contentDescription = "全选")
                                }
                                IconButton(onClick = { showDeleteDialog = true }) {
                                    Icon(MiuixIcons.Delete, contentDescription = "删除")
                                }
                            } else {
                                IconButton(onClick = { viewModel.enterSelectionMode() }) {
                                    Icon(MiuixIcons.Edit, contentDescription = "编辑")
                                }
                                IconButton(onClick = {
                                    nav.push(com.xz.wallflip.navigation.Screen.Settings, NavTransitionType.SwipeRight)
                                }) {
                                    Icon(MiuixIcons.More, contentDescription = "设置")
                                }
                            }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = contentPadding.calculateBottomPadding(),
                        )
                    )
            ) {
                if (renderedRules.isEmpty()) {
                    EmptyState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = paddingValues.calculateTopPadding())
                    )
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

                                                selectionAnchorIndex = anchorIdx
                                                selectionCurrentIndex = anchorIdx

                                                if (anchorIdx != null) {
                                                    viewModel.selectRuleRange(anchorIdx, anchorIdx)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            selectionDragTouchPosition = null
                                            selectionAnchorIndex = null
                                            selectionCurrentIndex = null
                                        },
                                        onDragCancel = {
                                            selectionDragTouchPosition = null
                                            selectionAnchorIndex = null
                                            selectionCurrentIndex = null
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
                                                    viewModel.selectRuleRange(anchor, currentIdx)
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
                            top = paddingValues.calculateTopPadding() + 16.dp,
                            end = 12.dp,
                            bottom = 88.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                            // ✅ 核心：正在拖或飞的那个本体隐藏，视觉由 Overlay 接管
                                            alpha = 0f
                                        } else {
                                            alpha = 1f
                                            // ✅ 核心 3：删掉所有的 translationX/Y！
                                            // 再也不需要手动偏移，animateItem 会处理一切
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
                                    selected = rule.id in selectedIds,
                                    inSelectionMode = isInSelectionMode,
                                    onLongPress = null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 🚀 新的顶层 Overlay 渲染（解决回收导致消失的问题） 🚀
                    val overlayState = dragState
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

                            val liftedShadowElevation by animateFloatAsState(
                                targetValue = when (overlayState) {
                                    is DragState.Dragging -> dragShadowElevationPx
                                    is DragState.Settling -> calculateSettleShadowElevation(
                                        startOffset = overlayState.startOffset,
                                        currentOffsetX = settleOffsetX.value,
                                        currentOffsetY = settleOffsetY.value,
                                        maxElevationPx = dragShadowElevationPx,
                                        maxDistancePx = settleShadowMaxDistancePx
                                    )
                                    else -> 0f
                                },
                                animationSpec = dragShadowSpec,
                                label = "overlay-shadow"
                            )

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
                                    selected = liftedRule.id in selectedIds,
                                    inSelectionMode = isInSelectionMode,
                                    onLongPress = null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (showDeleteDialog) {
                        OverlayDialog(
                            show = showDeleteDialog,
                            title = "删除规则",
                            summary = "确定要删除 ${deleteCount} 条规则吗？此操作不可撤销。",
                            onDismissRequest = {
                                showDeleteDialog = false
                            },
                            content = {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(
                                        text = "取消",
                                        onClick = {
                                            showDeleteDialog = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(20.dp))
                                    TextButton(
                                        text = "删除",
                                        onClick = {
                                            showDeleteDialog = false
                                            viewModel.deleteSelected()
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.textButtonColorsPrimary()
                                    )
                                }
                            }
                        )
                    }
                }

                if (!isInSelectionMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(3f),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        floatingActionButton()
                    }
                }
            }
        }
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
        .filter { it.index >= 0 && it.size.width > 0 && it.size.height > 0 }
        .map { item ->
            val bounds = Rect(
                left = item.offset.x.toFloat(),
                top = item.offset.y.toFloat(),
                right = (item.offset.x + item.size.width).toFloat(),
                bottom = (item.offset.y + item.size.height).toFloat()
            )
            IndexedGridBounds(index = item.index, bounds = bounds)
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
    edgeThresholdPx: Float,
    maxSpeedPxPerSecond: Float,
    frameDeltaSeconds: Float
): Float {
    if (frameDeltaSeconds <= 0f) return 0f

    val visibleTop = layoutInfo.viewportStartOffset.coerceAtLeast(0).toFloat()
    val visibleBottom = layoutInfo.viewportEndOffset.toFloat()
    if (visibleBottom <= visibleTop) return 0f

    val topProximity = ((edgeThresholdPx - (touchPosition.y - visibleTop)) / edgeThresholdPx)
        .coerceIn(0f, 1f)
    val bottomProximity = ((edgeThresholdPx - (visibleBottom - touchPosition.y)) / edgeThresholdPx)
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
    dragStartOffset: IntOffset,
    dragOffset: Offset,
    draggedItemSize: IntSize,
    edgeThresholdPx: Float,
    maxSpeedPxPerSecond: Float,
    frameDeltaSeconds: Float
): Float {
    if (draggedItemSize == IntSize.Zero || frameDeltaSeconds <= 0f) return 0f

    val visibleTop = layoutInfo.viewportStartOffset.coerceAtLeast(0).toFloat()
    val visibleBottom = layoutInfo.viewportEndOffset.toFloat()
    if (visibleBottom <= visibleTop) return 0f

    val draggedTop = dragStartOffset.y + dragOffset.y
    val draggedBottom = draggedTop + draggedItemSize.height
    val topProximity = ((edgeThresholdPx - (draggedTop - visibleTop)) / edgeThresholdPx)
        .coerceIn(0f, 1f)
    val bottomProximity = ((edgeThresholdPx - (visibleBottom - draggedBottom)) / edgeThresholdPx)
        .coerceIn(0f, 1f)
    val velocity = when {
        bottomProximity > topProximity ->
            bottomProximity * bottomProximity * maxSpeedPxPerSecond
        topProximity > 0f ->
            -topProximity * topProximity * maxSpeedPxPerSecond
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
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}

@Composable
fun RuleCard(
    rule: WallpaperRule,
    onToggleEnabled: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    inSelectionMode: Boolean = false,
    onLongPress: (() -> Unit)? = null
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
                        source = rule.dayWallpaper,
                        modifier = Modifier.weight(1f)
                    )
                    TiledWallpaperThumbnail(
                        source = rule.nightWallpaper,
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
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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

                    Box(modifier = Modifier.size(width = 48.dp, height = 32.dp), contentAlignment = Alignment.CenterEnd) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !inSelectionMode,
                            enter = fadeIn(animationSpec = tween(animationDuration)) +
                                    scaleIn(initialScale = 0.8f, animationSpec = tween(animationDuration)),
                            exit = fadeOut(animationSpec = tween(animationDuration)) +
                                    scaleOut(targetScale = 0.8f, animationSpec = tween(animationDuration))
                        ) {
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onToggleEnabled() }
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
            showBackground = true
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
        MiuixTheme.colorScheme.onSurfaceVariantSummary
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
        is TriggerCondition.FixedTime -> "${trigger.time} 定时"
        is TriggerCondition.DayNightMode -> {
            val sunriseOffset = formatOffset(trigger.sunriseOffsetMinutes)
            val sunsetOffset = formatOffset(trigger.sunsetOffsetMinutes)
            if (sunriseOffset.isEmpty() && sunsetOffset.isEmpty()) {
                "日出/日落自动"
            } else {
                "日出$sunriseOffset · 日落$sunsetOffset"
            }
        }
        TriggerCondition.SystemThemeMode -> "跟随系统"
    }
}

private fun formatOffset(minutes: Int): String {
    return when {
        minutes > 0 -> "+${minutes}分"
        minutes < 0 -> "${minutes}分"
        else -> ""
    }
}