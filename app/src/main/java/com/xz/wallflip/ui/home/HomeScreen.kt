package com.xz.wallflip.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.navigation.FabBounds
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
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

// ↓ onNavigateToEditor 第二个参数传入 FAB 坐标（FAB 点击时传入 FabBounds，卡片点击传 null）
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToEditor: (ruleId: Long?, fabBounds: FabBounds?) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val rules by viewModel.rules.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val isInSelectionMode by viewModel.isInSelectionMode.collectAsState()
    val density = LocalDensity.current
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberTopBarBlurBackdrop()
    val configuration = LocalConfiguration.current
    val gridColumns = if (configuration.screenWidthDp >= 600) 3 else 2
    val estimatedItemHeightPx = with(density) { 180.dp.toPx() }
    val gridHorizontalSpacingPx = with(density) { 8.dp.toPx() }
    val gridVerticalSpacingPx = with(density) { 8.dp.toPx() }
    val gridItemWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() - 24.dp.toPx() - gridHorizontalSpacingPx * (gridColumns - 1) } / gridColumns
    val gridState = rememberLazyGridState()
    val topBarColor = Color.Transparent

    val topBarAnimationDuration = 300

    var fabBounds by remember { mutableStateOf<FabBounds?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var rulePendingDeletion by remember { mutableStateOf<WallpaperRule?>(null) }
    var draggingRuleId by remember { mutableStateOf<Long?>(null) }
    var draggingOffsetX by remember { mutableStateOf(0f) }
    var draggingOffsetY by remember { mutableStateOf(0f) }
    var draggedFarEnough by remember { mutableStateOf(false) }
    var targetIndex by remember { mutableStateOf<Int?>(null) }
    var returningRuleId by remember { mutableStateOf<Long?>(null) }

    val deleteCount = rulePendingDeletion?.let { 1 } ?: selectedIds.size
    val allSelected = rules.isNotEmpty() && selectedIds.size == rules.size
    val selectAllState = when {
        selectedIds.isEmpty() -> ToggleableState.Off
        allSelected -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                androidx.compose.animation.AnimatedVisibility(
                visible = !isInSelectionMode,
                enter = fadeIn(animationSpec = tween(topBarAnimationDuration)) +
                            scaleIn(initialScale = 0.9f, animationSpec = tween(topBarAnimationDuration)),
                exit = fadeOut(animationSpec = tween(topBarAnimationDuration)) +
                           scaleOut(targetScale = 0.9f, animationSpec = tween(topBarAnimationDuration))
                ) {
                    TopAppBar(
                        title = "壁纸切换",
                        largeTitle = "壁纸切换",
                        color = topBarColor,
                        scrollBehavior = scrollBehavior,
                        actions = {
                            IconButton(onClick = { viewModel.enterSelectionMode() }) {
                                Icon(MiuixIcons.Edit, contentDescription = "编辑")
                            }
                            IconButton(onClick = onNavigateToSettings) {
                                Icon(MiuixIcons.More, contentDescription = "设置")
                            }
                        }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isInSelectionMode,
                    enter = fadeIn(animationSpec = tween(topBarAnimationDuration)) +
                            scaleIn(initialScale = 0.9f, animationSpec = tween(topBarAnimationDuration)),
                    exit = fadeOut(animationSpec = tween(topBarAnimationDuration)) +
                           scaleOut(targetScale = 0.9f, animationSpec = tween(topBarAnimationDuration))
                ) {
                    TopAppBar(
                        title = "已选择 ${selectedIds.size} 项",
                        color = topBarColor,
                        navigationIcon = {
                            IconButton(onClick = { viewModel.exitSelectionMode() }) {
                                Icon(MiuixIcons.Back, contentDescription = "退出选择")
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.toggleSelectAll() }) {
                                Icon(MiuixIcons.SelectAll, contentDescription = "全选")
                            }
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(MiuixIcons.Delete, contentDescription = "删除")
                            }
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (!isInSelectionMode) {
                FloatingActionButton(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val w = coords.size.width.toFloat()
                        val h = coords.size.height.toFloat()
                        fabBounds = FabBounds(
                            centerX = pos.x + w / 2f,
                            centerY = pos.y + h / 2f,
                            width = w,
                            height = h
                        )
                    },
                    onClick = { onNavigateToEditor(null, fabBounds) }
                ) {
                    Icon(MiuixIcons.Add, contentDescription = "添加规则")
                }
            }
        }
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        val scaffoldTopPadding = paddingValues.calculateTopPadding()
        var settledTopPadding by remember { mutableStateOf(scaffoldTopPadding) }
        LaunchedEffect(scaffoldTopPadding) {
            if (scaffoldTopPadding.value > settledTopPadding.value) {
                settledTopPadding = scaffoldTopPadding
            }
        }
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
                if (rules.isEmpty()) {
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
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            top = settledTopPadding + 16.dp,
                            end = 12.dp,
                            bottom = 88.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(rules, key = { _, rule -> rule.id }) { index, rule ->
                            val scope = rememberCoroutineScope()
                            val offsetXAnim = remember { Animatable(0f) }
                            val offsetYAnim = remember { Animatable(0f) }

                            LaunchedEffect(draggingRuleId, targetIndex, index, returningRuleId) {
                                if (draggingRuleId != null && draggingRuleId != rule.id && returningRuleId != rule.id && targetIndex != null) {
                                    val draggedIndex = rules.indexOfFirst { it.id == draggingRuleId }
                                    if (draggedIndex != -1) {
                                        val shouldShift = when {
                                            draggedIndex < targetIndex!! && index in (draggedIndex + 1)..targetIndex!! -> true
                                            draggedIndex > targetIndex!! && index in targetIndex!! until draggedIndex -> true
                                            else -> false
                                        }

                                        if (shouldShift) {
                                            val shiftDirection = if (draggedIndex < targetIndex!!) -1 else 1
                                            val shiftCol = shiftDirection % gridColumns
                                            val shiftRow = shiftDirection / gridColumns

                                            offsetXAnim.animateTo(
                                                shiftCol * (gridItemWidthPx + gridHorizontalSpacingPx),
                                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f)
                                            )
                                            offsetYAnim.animateTo(
                                                shiftRow * (estimatedItemHeightPx + gridVerticalSpacingPx),
                                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f)
                                            )
                                        } else {
                                            offsetXAnim.animateTo(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f))
                                            offsetYAnim.animateTo(0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f))
                                        }
                                    }
                                } else if (returningRuleId != rule.id) {
                                    offsetXAnim.snapTo(0f)
                                    offsetYAnim.snapTo(0f)
                                }
                            }

                            SwipeToDeleteRuleCard(
                                enabled = !isInSelectionMode,
                                onDelete = {
                                    rulePendingDeletion = rule
                                    showDeleteDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset {
                                        if (draggingRuleId == rule.id) {
                                            IntOffset(draggingOffsetX.roundToInt(), draggingOffsetY.roundToInt())
                                        } else {
                                            IntOffset(offsetXAnim.value.roundToInt(), offsetYAnim.value.roundToInt())
                                        }
                                    }
                                    .zIndex(if (draggingRuleId == rule.id) 1f else 0f)
                                    .pointerInput(isInSelectionMode, rules, index) {
                                        if (!isInSelectionMode) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggingRuleId = rule.id
                                                    draggingOffsetX = 0f
                                                    draggingOffsetY = 0f
                                                    draggedFarEnough = false
                                                    targetIndex = index
                                                },
                                                onDragEnd = {
                                                    val columnShift = (draggingOffsetX / (gridItemWidthPx + gridHorizontalSpacingPx)).roundToInt()
                                                    val rowShift = (draggingOffsetY / (estimatedItemHeightPx + gridVerticalSpacingPx)).roundToInt()
                                                    val toIndex = (index + rowShift * gridColumns + columnShift).coerceIn(0, rules.lastIndex)

                                                    if (draggedFarEnough && toIndex != index) {
                                                        val finalOffsetX = draggingOffsetX
                                                        val finalOffsetY = draggingOffsetY
                                                        val draggedRuleId = rule.id

                                                        val reorderedRules = rules.toMutableList()
                                                        val movedRule = reorderedRules.removeAt(index)
                                                        reorderedRules.add(toIndex, movedRule)
                                                        viewModel.reorderRules(reorderedRules)

                                                        returningRuleId = draggedRuleId
                                                        draggingRuleId = null
                                                        draggingOffsetX = 0f
                                                        draggingOffsetY = 0f
                                                        draggedFarEnough = false
                                                        targetIndex = null

                                                        scope.launch {
                                                            offsetXAnim.snapTo(finalOffsetX)
                                                            offsetYAnim.snapTo(finalOffsetY)
                                                            offsetXAnim.animateTo(0f, tween(200))
                                                            offsetYAnim.animateTo(0f, tween(200))
                                                            returningRuleId = null
                                                        }
                                                    } else {
                                                        draggingRuleId = null
                                                        draggingOffsetX = 0f
                                                        draggingOffsetY = 0f
                                                        draggedFarEnough = false
                                                        targetIndex = null
                                                    }
                                                },
                                                onDragCancel = {
                                                    draggingRuleId = null
                                                    draggingOffsetX = 0f
                                                    draggingOffsetY = 0f
                                                    draggedFarEnough = false
                                                    targetIndex = null
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    draggingOffsetX += dragAmount.x
                                                    draggingOffsetY += dragAmount.y

                                                    val columnShift = (draggingOffsetX / (gridItemWidthPx + gridHorizontalSpacingPx)).roundToInt()
                                                    val rowShift = (draggingOffsetY / (estimatedItemHeightPx + gridVerticalSpacingPx)).roundToInt()
                                                    val newTargetIndex = (index + rowShift * gridColumns + columnShift).coerceIn(0, rules.lastIndex)
                                                    targetIndex = newTargetIndex

                                                    if (abs(draggingOffsetX) > gridItemWidthPx * 0.25f ||
                                                        abs(draggingOffsetY) > estimatedItemHeightPx * 0.25f
                                                    ) {
                                                        draggedFarEnough = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                            ) {
                                RuleCard(
                                    rule = rule,
                                    onToggleEnabled = { viewModel.toggleRuleEnabled(rule) },
                                    onClick = if (isInSelectionMode) {
                                        { viewModel.toggleSelection(rule.id) }
                                    } else {
                                        { onNavigateToEditor(rule.id, null) }
                                    },
                                    selected = rule.id in selectedIds,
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
                                rulePendingDeletion = null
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
                                            rulePendingDeletion = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(20.dp))
                                    TextButton(
                                        text = "删除",
                                        onClick = {
                                            showDeleteDialog = false
                                            rulePendingDeletion?.let { viewModel.deleteRule(it) } ?: viewModel.deleteSelected()
                                            rulePendingDeletion = null
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.textButtonColorsPrimary()
                                    )
                                }
                            }
                        )
                    }
                }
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
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}

@Composable
private fun SwipeToDeleteRuleCard(
    enabled: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val actionWidthPx = with(density) { 72.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    val snapSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)

    LaunchedEffect(enabled) {
        if (!enabled) {
            offsetX.snapTo(0f)
        }
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(MiuixTheme.colorScheme.errorContainer, miuixShape(16.dp))
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(72.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = MiuixIcons.Delete,
                    contentDescription = "删除规则",
                    tint = MiuixTheme.colorScheme.error
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .then(
                    if (enabled) {
                        Modifier.pointerInput(actionWidthPx) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        val target = if (offsetX.value <= -actionWidthPx * 0.45f) {
                                            -actionWidthPx
                                        } else {
                                            0f
                                        }
                                        offsetX.animateTo(target, snapSpec)
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { offsetX.animateTo(0f, snapSpec) }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offsetX.snapTo((offsetX.value + dragAmount).coerceIn(-actionWidthPx, 0f))
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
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
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Text(
                        text = getTriggerDescription(rule.trigger),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(enabled = rule.enabled)

                    Box(modifier = Modifier.size(width = 48.dp, height = 32.dp), contentAlignment = Alignment.Center) {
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
