package com.xz.wallflip.ui.editor

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun RuleEditorScreen(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    viewModel: RuleEditorViewModel
) {
    val name by viewModel.name.collectAsState()
    val triggerType by viewModel.triggerType.collectAsState()
    val fixedStartTime by viewModel.fixedStartTime.collectAsState()
    val fixedEndTime by viewModel.fixedEndTime.collectAsState()
    val dayLockWallpaper by viewModel.dayLockWallpaper.collectAsState()
    val dayDesktopWallpaper by viewModel.dayDesktopWallpaper.collectAsState()
    val nightLockWallpaper by viewModel.nightLockWallpaper.collectAsState()
    val nightDesktopWallpaper by viewModel.nightDesktopWallpaper.collectAsState()
    val saveError by viewModel.saveError.collectAsState()
    val sunriseOffset by viewModel.sunriseOffset.collectAsState()
    val sunsetOffset by viewModel.sunsetOffset.collectAsState()
    val todayPreview by viewModel.todayPreview.collectAsState()
    val lockScreenChangeEnabled by viewModel.lockScreenChangeEnabled.collectAsState()

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600
    val pickerAspectRatio = remember(isLargeScreen, configuration.screenWidthDp, configuration.screenHeightDp) {
        if (isLargeScreen) {
            val width = configuration.screenWidthDp.toFloat()
            val height = configuration.screenHeightDp.toFloat()
            if (width > 0f && height > 0f) width / height else 9f / 16f
        } else {
            9f / 19.5f
        }
    }
    var editingTimeType by rememberSaveable { mutableStateOf<TimeType?>(null) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var unsavedDialogMounted by remember { mutableStateOf(false) }

    val fixedExpanded = triggerType == TriggerType.FIXED_TIME
    val fixedBlur by animateFloatAsState(
        targetValue = if (fixedExpanded) 0f else 20f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "fixedBlur"
    )

    val sunriseExpanded = triggerType == TriggerType.SUNRISE_SUNSET
    val sunriseBlur by animateFloatAsState(
        targetValue = if (sunriseExpanded) 0f else 20f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sunriseBlur"
    )

    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberTopBarBlurBackdrop()

    LaunchedEffect(saveError) {
        saveError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSaveError()
        }
    }

    BackHandler {
        if (viewModel.hasChanges()) {
            unsavedDialogMounted = true
            showUnsavedDialog = true
        } else {
            nav.pop()
        }
    }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                    title = "编辑规则",
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        IconButton(onClick = {
                            if (viewModel.hasChanges()) {
                                unsavedDialogMounted = true
                                showUnsavedDialog = true
                            } else {
                                nav.pop()
                            }
                        }) {
                            Icon(MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.saveRule { nav.pop() } }) {
                            Icon(MiuixIcons.Ok, contentDescription = "保存")
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // ─── 壁纸选择 ───
                item {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        val sharedKeyDayLock = "wallpaper_picker_day_${viewModel.ruleId ?: "new"}_lock"
                        val sharedKeyDayDesktop = "wallpaper_picker_day_${viewModel.ruleId ?: "new"}_desktop"
                        StackedWallpaperPickerCard(
                            lockSource = dayLockWallpaper,
                            desktopSource = dayDesktopWallpaper,
                            label = "浅色模式",
                            aspectRatio = pickerAspectRatio,
                            lockSharedKey = sharedKeyDayLock,
                            desktopSharedKey = sharedKeyDayDesktop,
                            sharedCornerRadius = 12.dp,
                            onClick = { topIsLock ->
                                val initialPage = if (topIsLock) 0 else 1
                                val key = if (topIsLock) sharedKeyDayLock else sharedKeyDayDesktop
                                nav.push(
                                    item = com.xz.wallflip.navigation.Screen.WallpaperDualCropEditor(
                                        ruleId = viewModel.ruleId,
                                        mode = WallpaperMode.DAY,
                                        initialPage = initialPage,
                                        sharedKey = key
                                    ),
                                    type = NavTransitionType.Zoom,
                                    sharedKey = key
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val sharedKeyNightLock = "wallpaper_picker_night_${viewModel.ruleId ?: "new"}_lock"
                        val sharedKeyNightDesktop = "wallpaper_picker_night_${viewModel.ruleId ?: "new"}_desktop"
                        StackedWallpaperPickerCard(
                            lockSource = nightLockWallpaper,
                            desktopSource = nightDesktopWallpaper,
                            label = "深色模式",
                            aspectRatio = pickerAspectRatio,
                            lockSharedKey = sharedKeyNightLock,
                            desktopSharedKey = sharedKeyNightDesktop,
                            sharedCornerRadius = 12.dp,
                            onClick = { topIsLock ->
                                val initialPage = if (topIsLock) 0 else 1
                                val key = if (topIsLock) sharedKeyNightLock else sharedKeyNightDesktop
                                nav.push(
                                    item = com.xz.wallflip.navigation.Screen.WallpaperDualCropEditor(
                                        ruleId = viewModel.ruleId,
                                        mode = WallpaperMode.NIGHT,
                                        initialPage = initialPage,
                                        sharedKey = key
                                    ),
                                    type = NavTransitionType.Zoom,
                                    sharedKey = key
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ─── 规则名称 ───
                item {
                    Spacer(Modifier.height(12.dp))
                    SmallTitle(text = "规则名称")
                }
                item {
                    TextField(
                        value = name,
                        onValueChange = { viewModel.updateName(it) },
                        label = "给规则起个名字",
                        labelColor = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        useLabelAsPlaceholder = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    )
                }

                // ─── 触发条件 ───
                item {
                    SmallTitle(text = "触发条件")
                }
                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        RadioButtonPreference(
                            title = "跟随系统深浅色",
                            summary = "系统切换浅色/深色模式时更换对应壁纸",
                            selected = triggerType == TriggerType.SYSTEM_THEME,
                            onClick = { viewModel.updateTriggerType(TriggerType.SYSTEM_THEME) }
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            RadioButtonPreference(
                                title = "定时切换",
                                summary = "在固定的时间点更换壁纸",
                                selected = triggerType == TriggerType.FIXED_TIME,
                                onClick = { viewModel.updateTriggerType(TriggerType.FIXED_TIME) }
                            )
                            AnimatedVisibility(
                                visible = triggerType == TriggerType.FIXED_TIME,
                                enter = expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeIn(
                                    animationSpec = tween(durationMillis = 280, delayMillis = 50, easing = FastOutSlowInEasing)
                                ),
                                exit = shrinkVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeOut(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            renderEffect = if (fixedBlur > 0f)
                                                BlurEffect(fixedBlur, fixedBlur, TileMode.Decal)
                                            else null
                                        }
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clickable { editingTimeType = TimeType.START }
                                            .padding(vertical = 16.dp)
                                            .padding(end = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "开始时间",
                                            fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(start = 58.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = formatTime(fixedStartTime),
                                                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                            )
                                            Icon(
                                                imageVector = MiuixIcons.ChevronForward,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clickable { editingTimeType = TimeType.END }
                                            .padding(vertical = 16.dp)
                                            .padding(end = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "结束时间",
                                            fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(start = 58.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = formatTime(fixedEndTime),
                                                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                            )
                                            Icon(
                                                imageVector = MiuixIcons.ChevronForward,
                                                contentDescription = null,
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            RadioButtonPreference(
                                title = "日出日落",
                                summary = "根据当地日出日落时间自动更换壁纸",
                                selected = triggerType == TriggerType.SUNRISE_SUNSET,
                                onClick = { viewModel.updateTriggerType(TriggerType.SUNRISE_SUNSET) }
                            )
                            AnimatedVisibility(
                                visible = triggerType == TriggerType.SUNRISE_SUNSET,
                                enter = expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeIn(
                                    animationSpec = tween(durationMillis = 280, delayMillis = 50, easing = FastOutSlowInEasing)
                                ),
                                exit = shrinkVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeOut(
                                    animationSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            renderEffect = if (sunriseBlur > 0f)
                                                BlurEffect(sunriseBlur, sunriseBlur, TileMode.Decal)
                                            else null
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 58.dp, end = 16.dp)
                                            .padding(top = 14.dp, bottom = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "日出偏移",
                                                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (sunriseOffset >= 0) "+$sunriseOffset 分钟" else "$sunriseOffset 分钟",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Slider(
                                            value = sunriseOffset.toFloat(),
                                            onValueChange = { viewModel.updateSunriseOffset(it.roundToInt().coerceIn(-60, 60)) },
                                            valueRange = -60f..60f,
                                            steps = 23,
                                            showKeyPoints = true,
                                            keyPoints = listOf(-60f, -30f, 0f, 30f, 60f),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 58.dp, end = 16.dp)
                                            .padding(top = 14.dp, bottom = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "日落偏移",
                                                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (sunsetOffset >= 0) "+$sunsetOffset 分钟" else "$sunsetOffset 分钟",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Slider(
                                            value = sunsetOffset.toFloat(),
                                            onValueChange = { viewModel.updateSunsetOffset(it.roundToInt().coerceIn(-60, 60)) },
                                            valueRange = -60f..60f,
                                            steps = 23,
                                            showKeyPoints = true,
                                            keyPoints = listOf(-60f, -30f, 0f, 30f, 60f),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "日出日落数据由 Sunrise-sunset.org 提供",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 12.dp, bottom = 24.dp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                item { Spacer(Modifier.height(72.dp)) }
            }

            if (unsavedDialogMounted) {
                val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
                val bgColor = if (isDark) Color(0xFF242424) else Color(0xFFFFFFFF)
                val btnColor = if (isDark) Color(0xFF434343) else Color(0xFFF0F0F0)
                val textColor = if (isDark) Color.White else Color.Black

                OverlayDialog(
                    show = showUnsavedDialog,
                    title = "是否保存修改？",
                    titleColor = textColor,
                    summary = "当前规则已发生更改，是否保存此操作？",
                    summaryColor = textColor,
                    backgroundColor = bgColor,
                    exitDurationMillis = 500,
                    onDismissRequest = { showUnsavedDialog = false },
                    onDismissFinished = { unsavedDialogMounted = false },
                    content = {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                text = "不保存",
                                onClick = {
                                    showUnsavedDialog = false
                                    unsavedDialogMounted = false
                                    nav.pop()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = btnColor,
                                    textColor = textColor
                                )
                            )
                            Spacer(Modifier.width(20.dp))
                            TextButton(
                                text = "保存",
                                onClick = {
                                    showUnsavedDialog = false
                                    viewModel.saveRule {
                                        unsavedDialogMounted = false
                                        nav.pop()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color(0xFF3382FF),
                                    textColor = Color.White
                                )
                            )
                        }
                    }
                )
            }
        }
    }
    // 用 lastEditingTimeType 锁住 title，关闭动画期间 editingTimeType 变 null 时 title 保持不变
    var lastEditingTimeType by remember { mutableStateOf(TimeType.START) }
    LaunchedEffect(editingTimeType) {
        if (editingTimeType != null) lastEditingTimeType = editingTimeType!!
    }

    val currentEditingTime = when (editingTimeType) {
        TimeType.START -> fixedStartTime
        TimeType.END -> fixedEndTime
        null -> LocalTime.NOON
    }
    val hourState = remember { mutableIntStateOf(currentEditingTime.hour) }
    val minuteState = remember { mutableIntStateOf(currentEditingTime.minute) }

    LaunchedEffect(currentEditingTime) {
        hourState.intValue = currentEditingTime.hour
        minuteState.intValue = currentEditingTime.minute
    }

    WindowBottomSheet(
        show = editingTimeType != null,
        backgroundColor = if (!isSystemInDarkTheme()) androidx.compose.ui.graphics.Color(0xFFFFFFFF)
            else MiuixTheme.colorScheme.background,
        title = if (lastEditingTimeType == TimeType.START) "开始时间" else "结束时间",
        startAction = {
            IconButton(onClick = { editingTimeType = null }) {
                Icon(MiuixIcons.Close, contentDescription = "取消")
            }
        },
        endAction = {
            IconButton(onClick = {
                val time = LocalTime.of(hourState.intValue, minuteState.intValue)
                when (editingTimeType) {
                    TimeType.START -> viewModel.updateFixedStartTime(time)
                    TimeType.END -> viewModel.updateFixedEndTime(time)
                    null -> {}
                }
                editingTimeType = null
            }) {
                Icon(MiuixIcons.Ok, contentDescription = "确认")
            }
        },
        onDismissRequest = { editingTimeType = null }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberPicker(
                value = hourState.intValue,
                onValueChange = { hourState.intValue = it },
                range = 0..23,
                label = { it.toString().padStart(2, '0') },
                modifier = Modifier.weight(1f)
            )
            Text(
                text = ":",
                style = MiuixTheme.textStyles.title1,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            NumberPicker(
                value = minuteState.intValue,
                onValueChange = { minuteState.intValue = it },
                range = 0..59,
                label = { it.toString().padStart(2, '0') },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StackedWallpaperPickerCard(
    lockSource: WallpaperSource?,
    desktopSource: WallpaperSource?,
    label: String,
    onClick: (topIsLock: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 9f / 19.5f,
    lockSharedKey: String = "",
    desktopSharedKey: String = "",
    sharedCornerRadius: androidx.compose.ui.unit.Dp = 12.dp
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val context = LocalContext.current
    var topIsLock by rememberSaveable { mutableStateOf(true) }

    val effectiveLock = lockSource ?: desktopSource
    val effectiveDesktop = desktopSource ?: lockSource
    val bothEmpty = effectiveLock == null && effectiveDesktop == null
    val showStack = !bothEmpty

    val topSource = if (topIsLock) effectiveLock else effectiveDesktop
    val bottomSource = if (topIsLock) effectiveDesktop else effectiveLock

    var containerHeightPx by remember { mutableIntStateOf(0) }
    val containerHeightDp = with(density) { containerHeightPx.toDp() }

    // ─── 【设计令牌（Design Tokens）】 ───
    val bottomRestScale = 0.9f
    val cardShape = miuixShape(12.dp)

    val peekHeightDp = 30.dp

    val scrollOffset = remember { Animatable(0f) }

    fun bottomRestY(): Float {
        return if (containerHeightPx > 0) peekHeightDp.value else 0f
    }

    // ─── 三卡流转动力学推导链 ───
    val containerHeight = containerHeightDp.value
    val progress = if (containerHeight > 0) (abs(scrollOffset.value) / containerHeight).coerceIn(0f, 1f) else 0f

    // 1. 最上层（Card A - 响应滑出，同步缩小淡出）
    val topTransYVal = scrollOffset.value
    val topScaleVal = 1f - 0.15f * progress
    val topAlphaVal = if (progress < 0.7f) 1f else 1f - ((progress - 0.7f) / 0.3f)

    // 2. 中层（Card B - 响应放大接班）
    val botTransYVal = bottomRestY() * (1f - progress)
    val botScaleVal = bottomRestScale + (1f - bottomRestScale) * progress

    // 中层透明度与暗度控制
    val botAlphaVal = 1f
    // Card B 的 scrim：静止时 0.4，随 progress 推进逐渐退到 0
    val botScrimAlphaVal = 0.4f * (1f - progress)

    // 3. 最底层（Card C - 随着上滑在底部无缝显现的新底衬）
    val newBotTransYVal = bottomRestY()
    val newBotScaleVal = bottomRestScale
    val newBotAlphaVal = 0.5f * progress
    // Card C 的 scrim 随 progress 从 0 增长到 0.4，动画结束时正好等于新 Card B 的初始压暗，无跳变
    val newBotScrimAlphaVal = 0.4f * progress

    // ─── 明暗自适应文字颜色 ───
    val lockLuminance by produceState(-1f, effectiveLock) {
        value = withContext(Dispatchers.IO) { computeTopCenterLuminance(context, effectiveLock) }
    }
    val desktopLuminance by produceState(-1f, effectiveDesktop) {
        value = withContext(Dispatchers.IO) { computeTopCenterLuminance(context, effectiveDesktop) }
    }
    val lockIsLight = lockLuminance > 140f
    val desktopIsLight = desktopLuminance > 140f

    val lockTextColor by animateColorAsState(
        targetValue = if (lockIsLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 300),
        label = "lockTextColor"
    )
    val desktopTextColor by animateColorAsState(
        targetValue = if (desktopIsLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 300),
        label = "desktopTextColor"
    )

    // ─── UI ───
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .onSizeChanged { containerHeightPx = it.height }
                .pointerInput(showStack, containerHeightPx) {
                    if (!showStack || containerHeightPx == 0) return@pointerInput

                    // 遵循前度设定：5% 触发灵敏阈值，微操即滑出
                    val thresholdVal = containerHeightDp.value * 0.05f

                    detectVerticalDragGestures(
                        onDragStart = {
                            scope.launch { scrollOffset.stop() }
                        },
                        onVerticalDrag = { _, amount ->
                            val deltaDp = amount / density.density
                            val maxUp = -containerHeightDp.value * 1.2f
                            scope.launch {
                                val newValue = (scrollOffset.value + deltaDp).coerceIn(maxUp, 0f)
                                scrollOffset.snapTo(newValue)
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (abs(scrollOffset.value) >= thresholdVal) {
                                    try {
                                        scrollOffset.animateTo(
                                            targetValue = -containerHeightDp.value,
                                            animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing)
                                        )
                                        topIsLock = !topIsLock
                                        scrollOffset.snapTo(0f)
                                    } catch (e: Exception) {
                                    }
                                } else {
                                    scrollOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 200, easing = LinearOutSlowInEasing)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                scrollOffset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 200, easing = LinearOutSlowInEasing)
                                )
                            }
                        }
                    )
                }
        ) {
            if (bothEmpty) {
                WallpaperThumbnail(
                    source = null,
                    modifier = Modifier.fillMaxSize(),
                    size = null,
                    onClick = { onClick(true) },
                    useTransform = false,
                    placeholderIcon = MiuixIcons.Photos,
                    fillParent = true
                )
            } else if (!showStack) {
                // 单卡片状态
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(cardShape)
                ) {
                    WallpaperThumbnail(
                        source = topSource,
                        modifier = Modifier.fillMaxSize(),
                        size = null,
                        onClick = { onClick(true) },
                        showBorder = false,
                        showBackground = true,
                        useTransform = true,
                        fillParent = true
                    )
                    // 顶部加入自适应标识（如果是单卡，判断哪个不为空即显示哪个）
                    Text(
                        text = if (lockSource != null) "锁屏" else "桌面",
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 13.sp,
                            color = if (lockSource != null) lockTextColor else desktopTextColor
                        ),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    )
                }
            } else {
                // 三卡并行动态流转架构
                if (topIsLock) {
                    // ==========================================
                    // 1. 【最底层 (Card C)】- 新底衬（锁屏）
                    // ==========================================
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(0, newBotTransYVal.dp.roundToPx()) }
                            .graphicsLayer {
                                scaleX = newBotScaleVal
                                scaleY = newBotScaleVal
                                shadowElevation = with(density) { (4.dp * progress).toPx() }
                                shape = cardShape
                            }
                            .clip(cardShape)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WallpaperThumbnail(
                                source = effectiveLock,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = newBotScrimAlphaVal))
                            )
                        }
                        Text(
                            text = "锁屏",
                            style = MiuixTheme.textStyles.body2.copy(
                                fontSize = 13.sp,
                                color = lockTextColor.copy(alpha = lockTextColor.alpha * newBotAlphaVal)
                            ),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 16.dp)
                        )
                    }

                    // ==========================================
                    // 2. 【中层 (Card B)】- 响应放大接班卡（桌面）
                    // ==========================================
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(0, botTransYVal.dp.roundToPx()) }
                            .graphicsLayer {
                                scaleX = botScaleVal
                                scaleY = botScaleVal
                                alpha = botAlphaVal
                                shadowElevation = with(density) { ((4 + 4 * progress).dp).toPx() }
                                shape = cardShape
                            }
                            .clip(cardShape)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WallpaperThumbnail(
                                source = effectiveDesktop,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { onClick(false) },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = botScrimAlphaVal))
                            )
                        }
                        Text(
                            text = "桌面",
                            style = MiuixTheme.textStyles.body2.copy(
                                fontSize = 13.sp,
                                color = desktopTextColor
                            ),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 16.dp)
                        )
                    }

                    // ==========================================
                    // 3. 【最上层 (Card A)】- 滑出主卡（锁屏）
                    // ==========================================
                    NavSharedElement(
                        key = lockSharedKey,
                        cornerRadius = sharedCornerRadius,
                        clipContent = false
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset { IntOffset(0, topTransYVal.dp.roundToPx()) }
                                .graphicsLayer {
                                    scaleX = topScaleVal
                                    scaleY = topScaleVal
                                    alpha = topAlphaVal
                                    shadowElevation = with(density) { 8.dp.toPx() }
                                    shape = cardShape
                                }
                                .clip(cardShape)
                        ) {
                            WallpaperThumbnail(
                                source = effectiveLock,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { onClick(true) },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Text(
                                text = "锁屏",
                                style = MiuixTheme.textStyles.body2.copy(
                                    fontSize = 13.sp,
                                    color = lockTextColor
                                ),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 16.dp)
                            )
                        }
                    }
                } else {
                    // === 反向角色流转 ===
                    // ==========================================
                    // 1. 【最底层 (Card C)】- 新底衬（桌面）
                    // ==========================================
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(0, newBotTransYVal.dp.roundToPx()) }
                            .graphicsLayer {
                                scaleX = newBotScaleVal
                                scaleY = newBotScaleVal
                                shadowElevation = with(density) { (4.dp * progress).toPx() }
                                shape = cardShape
                            }
                            .clip(cardShape)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WallpaperThumbnail(
                                source = effectiveDesktop,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = newBotScrimAlphaVal))
                            )
                        }
                        Text(
                            text = "桌面",
                            style = MiuixTheme.textStyles.body2.copy(
                                fontSize = 13.sp,
                                color = desktopTextColor.copy(alpha = desktopTextColor.alpha * newBotAlphaVal)
                            ),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 16.dp)
                        )
                    }

                    // ==========================================
                    // 2. 【中层 (Card B)】- 响应放大接班卡（锁屏）
                    // ==========================================
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(0, botTransYVal.dp.roundToPx()) }
                            .graphicsLayer {
                                scaleX = botScaleVal
                                scaleY = botScaleVal
                                alpha = botAlphaVal
                                shadowElevation = with(density) { ((4 + 4 * progress).dp).toPx() }
                                shape = cardShape
                            }
                            .clip(cardShape)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            WallpaperThumbnail(
                                source = effectiveLock,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { onClick(true) },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = botScrimAlphaVal))
                            )
                        }
                        Text(
                            text = "锁屏",
                            style = MiuixTheme.textStyles.body2.copy(
                                fontSize = 13.sp,
                                color = lockTextColor
                            ),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 16.dp)
                        )
                    }

                    // ==========================================
                    // 3. 【最上层 (Card A)】- 滑出主卡（桌面）
                    // ==========================================
                    NavSharedElement(
                        key = desktopSharedKey,
                        cornerRadius = sharedCornerRadius,
                        clipContent = false
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset { IntOffset(0, topTransYVal.dp.roundToPx()) }
                                .graphicsLayer {
                                    scaleX = topScaleVal
                                    scaleY = topScaleVal
                                    alpha = topAlphaVal
                                    shadowElevation = with(density) { 8.dp.toPx() }
                                    shape = cardShape
                                }
                                .clip(cardShape)
                        ) {
                            WallpaperThumbnail(
                                source = effectiveDesktop,
                                modifier = Modifier.fillMaxSize(),
                                size = null,
                                onClick = { onClick(false) },
                                showBorder = false,
                                showBackground = true,
                                useTransform = true,
                                fillParent = true
                            )
                            Text(
                                text = "桌面",
                                style = MiuixTheme.textStyles.body2.copy(
                                    fontSize = 13.sp,
                                    color = desktopTextColor
                                ),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 间距撑开
        val extraSpacerHeight = if (showStack) peekHeightDp else 0.dp


        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions
        )
    }
}

private suspend fun computeTopCenterLuminance(
    context: android.content.Context,
    source: WallpaperSource?
): Float {
    if (source == null) return 100f
    return when (source) {
        is WallpaperSource.SolidColor -> {
            val c = androidx.compose.ui.graphics.Color(source.color)
            0.299f * c.red * 255f + 0.587f * c.green * 255f + 0.114f * c.blue * 255f
        }
        is WallpaperSource.LocalImage -> {
            try {
                val options = BitmapFactory.Options()
                options.inJustDecodeBounds = true
                context.contentResolver.openInputStream(source.uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
                var sampleSize = 1
                while (options.outWidth / sampleSize > 100 || options.outHeight / sampleSize > 100) {
                    sampleSize *= 2
                }
                options.inJustDecodeBounds = false
                options.inSampleSize = sampleSize
                val bitmap = context.contentResolver.openInputStream(source.uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                } ?: return 100f

                val w = bitmap.width
                val h = bitmap.height
                val startX = (w * 0.25f).toInt().coerceIn(0, w - 1)
                val endX = (w * 0.75f).toInt().coerceIn(0, w - 1)
                val startY = (h * 0.05f).toInt().coerceIn(0, h - 1)
                val endY = (h * 0.15f).toInt().coerceIn(0, h - 1)

                var r = 0L; var g = 0L; var b = 0L; var count = 0
                val stepX = maxOf(1, (endX - startX) / 8)
                val stepY = maxOf(1, (endY - startY) / 4)
                for (x in startX..endX step stepX) {
                    for (y in startY..endY step stepY) {
                        val pixel = bitmap.getPixel(x, y)
                        r += android.graphics.Color.red(pixel)
                        g += android.graphics.Color.green(pixel)
                        b += android.graphics.Color.blue(pixel)
                        count++
                    }
                }
                val luminance = if (count > 0) {
                    0.299f * (r / count) + 0.587f * (g / count) + 0.114f * (b / count)
                } else 100f

                bitmap.recycle()
                luminance + source.portraitTransform.brightness * 255f
            } catch (_: Exception) {
                100f
            }
        }
        is WallpaperSource.NetworkImage -> 100f
    }
}

private fun formatTime(time: LocalTime): String {
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

private enum class TimeType { START, END }

enum class WallpaperSlot {
    LOCK,
    DESKTOP
}