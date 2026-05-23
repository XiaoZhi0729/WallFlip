package com.xz.wallflip.ui.editor

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import java.time.LocalTime

@Composable
fun RuleEditorScreen(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    viewModel: RuleEditorViewModel
) {
    val name by viewModel.name.collectAsState()
    val triggerType by viewModel.triggerType.collectAsState()
    val fixedTime by viewModel.fixedTime.collectAsState()
    val dayWallpaper by viewModel.dayWallpaper.collectAsState()
    val nightWallpaper by viewModel.nightWallpaper.collectAsState()
    val saveError by viewModel.saveError.collectAsState()

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600
    val pickerAspectRatio = remember(
        isLargeScreen,
        configuration.screenWidthDp,
        configuration.screenHeightDp
    ) {
        if (isLargeScreen) {
            val width = configuration.screenWidthDp.toFloat()
            val height = configuration.screenHeightDp.toFloat()
            if (width > 0f && height > 0f) width / height else 9f / 16f
        } else {
            9f / 19.5f
        }
    }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberTopBarBlurBackdrop()

    LaunchedEffect(saveError) {
        saveError?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearSaveError()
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
                        IconButton(onClick = { nav.pop() }) {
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
                        val sharedKeyDay = "wallpaper_picker_day_${viewModel.ruleId ?: "new"}"
                        NavSharedElement(
                            key = sharedKeyDay,
                            cornerRadius = 12.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            WallpaperPickerCard(
                                source = dayWallpaper,
                                label = getDayWallpaperLabel(triggerType),
                                aspectRatio = pickerAspectRatio,
                                onClick = {
                                    nav.push(
                                        item = com.xz.wallflip.navigation.Screen.WallpaperDualCropEditor(viewModel.ruleId, 0, sharedKey = sharedKeyDay),
                                        type = NavTransitionType.Zoom,
                                        sharedKey = sharedKeyDay
                                    )
                                },
                                placeholderIcon = MiuixIcons.Photos,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val sharedKeyNight = "wallpaper_picker_night_${viewModel.ruleId ?: "new"}"
                        NavSharedElement(
                            key = sharedKeyNight,
                            cornerRadius = 12.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            WallpaperPickerCard(
                                source = nightWallpaper,
                                label = getNightWallpaperLabel(triggerType),
                                aspectRatio = pickerAspectRatio,
                                onClick = {
                                    nav.push(
                                        item = com.xz.wallflip.navigation.Screen.WallpaperDualCropEditor(viewModel.ruleId, 1, sharedKey = sharedKeyNight),
                                        type = NavTransitionType.Zoom,
                                        sharedKey = sharedKeyNight
                                    )
                                },
                                placeholderIcon = MiuixIcons.Photos,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                        labelColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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
                            .padding(bottom = 12.dp),
                        insideMargin = PaddingValues(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TriggerTypeOption(
                                label = "跟随系统深浅色",
                                summary = "系统切换浅色/深色模式时更换对应壁纸",
                                selected = triggerType == TriggerType.SYSTEM_THEME,
                                onClick = { viewModel.updateTriggerType(TriggerType.SYSTEM_THEME) }
                            )

                            TriggerTypeOption(
                                label = "定时切换",
                                summary = "在固定的时间点更换壁纸",
                                selected = triggerType == TriggerType.FIXED_TIME,
                                onClick = { viewModel.updateTriggerType(TriggerType.FIXED_TIME) }
                            )

                            if (triggerType == TriggerType.FIXED_TIME) {
                                Button(
                                    onClick = { showTimePicker = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("切换时间 ${formatTime(fixedTime)}")
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    // ─── 时间选择器 ───
    val hourState =     remember { mutableIntStateOf(fixedTime.hour) }
    val minuteState = remember { mutableIntStateOf(fixedTime.minute) }

    LaunchedEffect(fixedTime) {
        hourState.intValue = fixedTime.hour
        minuteState.intValue = fixedTime.minute
    }

    WindowBottomSheet(
        show = showTimePicker,
        title = "选择时间",
        startAction = {
            IconButton(onClick = { showTimePicker = false }) {
                Icon(MiuixIcons.Close, contentDescription = "取消")
            }
        },
        endAction = {
            IconButton(onClick = {
                viewModel.updateFixedTime(LocalTime.of(hourState.intValue, minuteState.intValue))
                showTimePicker = false
            }) {
                Icon(MiuixIcons.Ok, contentDescription = "确认")
            }
        },
        onDismissRequest = { showTimePicker = false }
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
fun WallpaperPickerCard(
    source: WallpaperSource?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 9f / 19.5f,
    placeholderIcon: androidx.compose.ui.graphics.vector.ImageVector = MiuixIcons.Photos
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        ) {
            if (source == null) {
                WallpaperThumbnail(
                    source = source,
                    modifier = Modifier.fillMaxSize(),
                    size = null,
                    onClick = onClick,
                    useTransform = false,
                    placeholderIcon = placeholderIcon,
                    fillParent = true
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 4.dp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.18f),
                            shape = miuixShape(12.dp)
                        )
                        .padding(8.dp)
                ) {
                    WallpaperThumbnail(
                        source = source,
                        modifier = Modifier.fillMaxSize(),
                        size = null,
                        onClick = onClick,
                        showBorder = false,
                        showBackground = true,
                        useTransform = true,
                        placeholderIcon = placeholderIcon,
                        fillParent = true
                    )
                }
            }
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
fun TriggerTypeOption(
    label: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = miuixShape(12.dp)

    BasicComponent(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
        insideMargin = PaddingValues(vertical = 12.dp, horizontal = 4.dp),
        onClick = onClick,
        startAction = {
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface
        )
        Text(
            text = summary,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

private fun formatTime(time: LocalTime): String {
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

private fun getDayWallpaperLabel(triggerType: TriggerType): String {
    return when (triggerType) {
        TriggerType.SYSTEM_THEME -> "浅色模式"
        TriggerType.FIXED_TIME -> "要应用的壁纸"
    }
}

private fun getNightWallpaperLabel(triggerType: TriggerType): String {
    return when (triggerType) {
        TriggerType.SYSTEM_THEME -> "深色模式"
        TriggerType.FIXED_TIME -> "备用壁纸"
    }
}

enum class WallpaperSlot {
    DAY,
    NIGHT
}
