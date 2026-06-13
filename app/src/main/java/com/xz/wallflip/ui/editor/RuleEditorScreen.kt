package com.xz.wallflip.ui.editor

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.graphics.TransformOrigin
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import com.xz.wallflip.data.preferences.LuminanceStore
import com.xz.wallflip.R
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
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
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
    val dayTopIsLock by viewModel.dayTopIsLock.collectAsState()
    val nightTopIsLock by viewModel.nightTopIsLock.collectAsState()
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

    BackHandler(enabled = viewModel.hasChanges()) {
        unsavedDialogMounted = true
        showUnsavedDialog = true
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
                            topIsLock = dayTopIsLock,
                            onTopIsLockChange = { viewModel.updateDayTopIsLock(it) },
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
                                        initialMode = WallpaperMode.DAY,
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
                            topIsLock = nightTopIsLock,
                            onTopIsLockChange = { viewModel.updateNightTopIsLock(it) },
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
                                        initialMode = WallpaperMode.NIGHT,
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
                        colors = TextFieldDefaults.textFieldColors(
                            labelColor = MiuixTheme.colorScheme.onSurfaceVariantActions
                        ),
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
    topIsLock: Boolean,
    onTopIsLockChange: (Boolean) -> Unit,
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
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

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

    // 露出量按容器高度等比（8%），避免中心缩放的上缩补偿（0.05·H）在大屏吃掉固定值。
    // 实际可见露出 = peekHeightDp − 0.05·H = 0.03·H，恒为正且随尺寸缩放。
    val peekHeightDp = containerHeightDp * 0.08f

    val scrollOffset = remember { Animatable(0f) }
    val pressScale = remember { Animatable(1f) }
    val cardCFadeIn = remember { Animatable(0f) }  // Card C 淡入动画（0 = 不可见，1 = 完全可见）
    val cardCEnterScale = remember { Animatable(1f) }  // Card C 缩放动画（从小到大）
    val cardCEnterOffset = remember { Animatable(0f) }  // Card C 位移动画（从上到下，单位 dp）
    var instantVelocity by remember { mutableFloatStateOf(0f) }
    var halfwayHapticFired by remember { mutableStateOf(false) }

    val currentTopIsLock by rememberUpdatedState(topIsLock)
    val currentOnTopIsLockChange by rememberUpdatedState(onTopIsLockChange)

    LaunchedEffect(topIsLock) {
        scrollOffset.snapTo(0f)
    }

    fun bottomRestY(): Float {
        return if (containerHeightPx > 0) peekHeightDp.value else 0f
    }

    // ─── 三卡流转动力学推导链 ───
    val containerHeight = containerHeightDp.value
    val progress = if (containerHeight > 0) (abs(scrollOffset.value) / containerHeight).coerceIn(0f, 1f) else 0f

    // 「软嫩」缓动：类 iOS easeInOutCubic，中段快两端缓，无弹性过冲
    val softEasing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
    val easedProgress = softEasing.transform(progress)

    // 接班层专用缓动：偏 easeOut，前段跟手、后段轻柔落定
    val receiveEasing = CubicBezierEasing(0.25f, 0f, 0.25f, 1f)
    val receiveProgress = receiveEasing.transform(progress)

    // 1. 最上层（Card A - 响应滑出，同步缩小淡出）
    val topTransYVal = scrollOffset.value
    // 缩放跟随 easedProgress，幅度克制（8%），顶部锚点
    val topScaleVal = 1f - 0.08f * easedProgress
    // 从 progress=0.55 开始淡出，区间拉宽到 0.45，退出更从容不突兀
    val topAlphaVal = if (progress >= 1f) 0f else if (progress < 0.55f) 1f else {
        val fadeProgress = (progress - 0.55f) / 0.45f
        1f - softEasing.transform(fadeProgress.coerceIn(0f, 1f))
    }

    // 2. 中层（Card B - 响应放大接班，用接班曲线）
    val botTransYVal = bottomRestY() * (1f - receiveProgress)
    val botScaleVal = bottomRestScale + (1f - bottomRestScale) * receiveProgress

    // 中层透明度与暗度控制
    val botAlphaVal = 1f
    val botScrimAlphaVal = if (progress >= 1f) 0f else run {
        val t = 1f - receiveProgress
        t * t * (2f - t) * 0.35f
    }

    // 3. 最底层（Card C - 等 Card A 完全离开后再弹出）
    // Y 轴位移：静止时应用入场动画偏移，动画时使用固定偏移
    val newBotTransYVal = if (progress > 0f) {
        bottomRestY()
    } else {
        bottomRestY() + cardCEnterOffset.value
    }
    // 缩放：静止时应用入场动画缩放，动画时使用固定缩放
    val newBotScaleVal = if (progress > 0f) {
        bottomRestScale
    } else {
        bottomRestScale * cardCEnterScale.value
    }
    // Card C 在 progress > 0.9 时才出现（Card A 基本离屏）
    val cardCProgress = if (progress > 0.9f) {
        ((progress - 0.9f) / 0.1f).coerceIn(0f, 1f)
    } else 0f

    // Card C 的透明度：结合动画进度和淡入动画
    val newBotAlphaVal = if (progress > 0f) {
        cardCProgress  // 动画时逐渐完全出现
    } else {
        cardCFadeIn.value  // 静止时使用淡入动画值
    }

    // Card C 的压暗：动画时固定 0.5，静止时固定 0.35 随 cardCFadeIn 淡入
    val newBotScrimAlphaVal = if (progress > 0f) {
        0.35f * cardCProgress  // 动画时压暗逐渐达到目标值 0.35
    } else {
        // 静止时 Card C 是最底层，目标压暗固定 0.35，随 cardCFadeIn 淡入
        // 不读 animatable 残值，避免 swap 前后跳变
        0.35f * cardCFadeIn.value
    }

    // ─── 卡片旋转和位移 ───
    val dragProgress = if (containerHeightDp.value > 0) {
        (abs(scrollOffset.value) / containerHeightDp.value).coerceIn(0f, 1f)
    } else 0f

    // ─── 明暗自适应文字颜色 ───
    // 亮度异步计算，但用进程级缓存作 produceState 初值：再入页第一帧即正确，
    // 避免初值 -1f 命中"暗图→白色"分支造成的"先白后黑"闪烁，也避免重复解码 bitmap。
    val lockLuminance = rememberCardLuminance(effectiveLock, top = true)
    val desktopLuminance = rememberCardLuminance(effectiveDesktop, top = true)
    val lockIsLight = lockLuminance > 140f
    val desktopIsLight = desktopLuminance > 140f

    val lockIconLuminance = rememberCardLuminance(effectiveLock, top = false)
    val desktopIconLuminance = rememberCardLuminance(effectiveDesktop, top = false)
    val lockIconIsLight = lockIconLuminance > 140f
    val desktopIconIsLight = desktopIconLuminance > 140f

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

    val lockIconTint by animateColorAsState(
        targetValue = if (lockIconIsLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 300),
        label = "lockIconTint"
    )
    val desktopIconTint by animateColorAsState(
        targetValue = if (desktopIconIsLight) androidx.compose.ui.graphics.Color(0xFF222222).copy(alpha = 0.8f)
        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 300),
        label = "desktopIconTint"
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

                    val thresholdVal = containerHeightDp.value * 0.05f

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        scope.launch { scrollOffset.stop() }
                        halfwayHapticFired = false

                        // 按压反馈：轻微缩小
                        scope.launch {
                            pressScale.animateTo(
                                targetValue = 0.98f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }

                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPointerInputChange(down)

                        var lastChangeTime = System.currentTimeMillis()

                        var dragConsumed = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            velocityTracker.addPointerInputChange(change)
                            val deltaDp = (change.position.y - change.previousPosition.y) / density.density
                            val maxUp = -containerHeightDp.value * 1.2f
                            val newValue = (scrollOffset.value + deltaDp).coerceIn(maxUp, 0f)
                            scope.launch { scrollOffset.snapTo(newValue) }

                            // 实时速度追踪
                            val currentTime = System.currentTimeMillis()
                            val timeDelta = (currentTime - lastChangeTime).coerceAtLeast(1)
                            instantVelocity = (deltaDp / timeDelta * 1000f).coerceIn(-5000f, 5000f)
                            lastChangeTime = currentTime

                            // 触觉反馈：progress 过 0.5 时触发 LightImpact
                            val progress = if (containerHeightDp.value > 0) {
                                abs(scrollOffset.value) / containerHeightDp.value
                            } else 0f
                            if (!halfwayHapticFired && progress >= 0.5f) {
                                halfwayHapticFired = true
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            }

                            if (deltaDp != 0f) {
                                change.consume()
                                dragConsumed = true
                            }
                        }

                        // 松手回弹
                        scope.launch {
                            pressScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }

                        if (!dragConsumed) return@awaitEachGesture

                        val velocityDp = velocityTracker.calculateVelocity().y / density.density
                        scope.launch {
                            // 「软嫩」缓动复用，与视觉层保持一致
                            val softFlingEasing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
                            val softReturnEasing = CubicBezierEasing(0.25f, 0f, 0.25f, 1f)

                            if (abs(scrollOffset.value) >= thresholdVal || velocityDp < -300f) {
                                try {
                                    // Card A 飞走：spring 曲线，dampingRatio=1 无弹跳干净离场
                                    scrollOffset.animateTo(
                                        targetValue = -containerHeightDp.value,
                                        animationSpec = spring(
                                            dampingRatio = 1f,
                                            stiffness = 450f
                                        ),
                                        // 速度继承：手势速度直接传入
                                        initialVelocity = velocityDp
                                    )
                                    scrollOffset.snapTo(0f)
                                    currentOnTopIsLockChange(!currentTopIsLock)

                                    // 延迟后启动 Card C 入场动画：淡入 + 从上至下 + 从小至大
                                    launch {
                                        // 既然 Card C 在滑动时已经完全出现，这里直接 snap 到最终状态，避免跳闪
                                        cardCFadeIn.snapTo(1f)
                                        cardCEnterScale.snapTo(1f)
                                        cardCEnterOffset.snapTo(0f)
                                    }

                                    // 触觉反馈：swap 完成时触发 MediumImpact
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                } catch (_: Exception) {}
                            } else {
                                val durationMs = (abs(scrollOffset.value) / containerHeightDp.value * 280).toInt().coerceIn(120, 280)
                                scrollOffset.animateTo(
                                    targetValue = 0f,
                                    // 回弹用 softReturnEasing：easeOut 风格，卡片轻巧归位不抖动
                                    animationSpec = tween(durationMillis = durationMs, easing = softReturnEasing),
                                    initialVelocity = velocityDp * 0.75f
                                )
                            }
                        }
                    }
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
                                alpha = newBotAlphaVal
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
                            LivePhotoIndicator(
                                source = effectiveLock,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = lockIconTint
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
                            LivePhotoIndicator(
                                source = effectiveDesktop,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = desktopIconTint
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
                                    scaleX = topScaleVal * pressScale.value
                                    scaleY = topScaleVal * pressScale.value
                                    alpha = topAlphaVal
                                    transformOrigin = TransformOrigin(0.5f, 0f)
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
                            LivePhotoIndicator(
                                source = effectiveLock,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = lockIconTint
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
                                alpha = newBotAlphaVal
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
                            LivePhotoIndicator(
                                source = effectiveDesktop,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = desktopIconTint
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
                            LivePhotoIndicator(
                                source = effectiveLock,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = lockIconTint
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
                                    scaleX = topScaleVal * pressScale.value
                                    scaleY = topScaleVal * pressScale.value
                                    alpha = topAlphaVal
                                    transformOrigin = TransformOrigin(0.5f, 0f)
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
                            LivePhotoIndicator(
                                source = effectiveDesktop,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                tint = desktopIconTint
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

// ─── 实况图片状态指示器 ───
@Composable
private fun LivePhotoIndicator(
    source: WallpaperSource?,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.White
) {
    val livePhoto = source as? WallpaperSource.LocalImage
    if (livePhoto?.livePhotoVideoFileName != null) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(
                id = if (livePhoto.livePhotoEnabled) R.drawable.live_photo else R.drawable.live_photo_off
            ),
            contentDescription = if (livePhoto.livePhotoEnabled) "实况图片" else "实况图片已关闭",
            modifier = modifier.size(24.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint)
        )
    }
}

// 进程级亮度缓存：key = source 身份 + 亮度调整 + 采样区域(top/bottom)。
// 卡片自适应亮度 key：source 身份 + 亮度调整 + 采样区域(top/bottom)。
// 亮度值持久化在 LuminanceStore（磁盘 + 内存镜像），启动时载入，cold-start 也能首帧命中。
private fun cardLuminanceKey(source: WallpaperSource?, top: Boolean): String? {
    return when (source) {
        null -> null
        is WallpaperSource.LocalImage ->
            "card:local:${source.uri}:${source.portraitTransform.brightness}:${if (top) "T" else "B"}"
        is WallpaperSource.SolidColor -> "card:color:${source.color}"
        is WallpaperSource.NetworkImage -> "card:net"
    }
}

/**
 * 卡片自适应亮度：优先返回缓存值（无闪烁），未命中时异步计算并回填。
 *
 * 关键：用 remember(key) 而非 produceState。source 异步加载，进页第一帧为 null（key 也为 null），
 * produceState 初值 sticky 只取一次，会被锁死在 -1f；source 到位后只重启协程不重读初值，
 * 那一帧仍是 -1f(白) → animateColorAsState 从白补间到黑 → 闪烁。
 * remember(key) 在 key 变化时同步重算初值，source 到位即从 LuminanceStore 取正确值，首帧即正确，无补间。
 * LuminanceStore 持久化磁盘 → 杀后台 cold-start 也直接正确。
 *
 * @param top true=顶部中心区域（文字），false=右下角区域（图标）
 */
@Composable
private fun rememberCardLuminance(source: WallpaperSource?, top: Boolean): Float {
    val context = LocalContext.current
    val key = cardLuminanceKey(source, top)
    // key 变化时同步重算初值：缓存命中直接落正确值（无闪），未命中用 -1f 触发异步计算
    var luminance by remember(key) {
        mutableFloatStateOf(LuminanceStore.get(key) ?: -1f)
    }
    LaunchedEffect(key) {
        if (key == null || LuminanceStore.get(key) != null) return@LaunchedEffect
        val result = withContext(Dispatchers.IO) {
            if (top) computeTopCenterLuminance(context, source)
            else computeBottomEndLuminance(context, source)
        }
        LuminanceStore.put(key, result)
        luminance = result
    }
    return luminance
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

private suspend fun computeBottomEndLuminance(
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
                val startX = (w * 0.75f).toInt().coerceIn(0, w - 1)
                val endX = (w * 1.00f).toInt().coerceIn(0, w - 1)
                val startY = (h * 0.85f).toInt().coerceIn(0, h - 1)
                val endY = (h * 0.95f).toInt().coerceIn(0, h - 1)

                var r = 0L; var g = 0L; var b = 0L; var count = 0
                val stepX = maxOf(1, (endX - startX) / 6)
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