package com.xz.wallflip.ui.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.ui.components.WallpaperThumbnail
import com.xz.wallflip.util.ImageHelper
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.miuixShape
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import java.time.LocalTime

@Composable
fun RuleEditorScreen(
    viewModel: RuleEditorViewModel,
    onNavigateBack: () -> Unit
) {
    val name by viewModel.name.collectAsState()
    val triggerType by viewModel.triggerType.collectAsState()
    val fixedTime by viewModel.fixedTime.collectAsState()
    val sunriseOffsetMinutes by viewModel.sunriseOffsetMinutes.collectAsState()
    val sunsetOffsetMinutes by viewModel.sunsetOffsetMinutes.collectAsState()
    val dayWallpaper by viewModel.dayWallpaper.collectAsState()
    val nightWallpaper by viewModel.nightWallpaper.collectAsState()
    val lockScreenChangeEnabled by viewModel.lockScreenChangeEnabled.collectAsState()

    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }
    var selectingWallpaperFor by remember { mutableStateOf<WallpaperSlot?>(null) }

    val scrollBehavior = MiuixScrollBehavior()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val permanentUri = ImageHelper.copyImageToInternalStorage(context, it)
            permanentUri?.let { savedUri ->
                when (selectingWallpaperFor) {
                    WallpaperSlot.DAY -> viewModel.updateDayWallpaper(WallpaperSource.LocalImage(savedUri))
                    WallpaperSlot.NIGHT -> viewModel.updateNightWallpaper(WallpaperSource.LocalImage(savedUri))
                    null -> {}
                }
            }
            selectingWallpaperFor = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = "编辑规则",
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(MiuixIcons.Back, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveRule(onNavigateBack) }) {
                        Icon(MiuixIcons.Ok, contentDescription = "保存")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperPickerCard(
                    source = dayWallpaper,
                    label = getDayWallpaperLabel(triggerType),
                    onClick = {
                        selectingWallpaperFor = WallpaperSlot.DAY
                        imagePickerLauncher.launch("image/*")
                    },
                    modifier = Modifier.weight(1f)
                )
                WallpaperPickerCard(
                    source = nightWallpaper,
                    label = getNightWallpaperLabel(triggerType),
                    onClick = {
                        selectingWallpaperFor = WallpaperSlot.NIGHT
                        imagePickerLauncher.launch("image/*")
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // ─── 规则名称 ───
            SmallTitle(text = "规则名称")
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

            // ─── 触发条件 ───
            SmallTitle(text = "触发条件")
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
                    // 日夜模式
                    TriggerTypeOption(
                        label = "日夜自动切换",
                        summary = "根据日出日落自动更换日间/夜间壁纸",
                        selected = triggerType == TriggerType.DAY_NIGHT,
                        onClick = { viewModel.updateTriggerType(TriggerType.DAY_NIGHT) }
                    )

                    if (triggerType == TriggerType.DAY_NIGHT) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "日出偏移",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Text(
                                    text = formatOffsetLabel(sunriseOffsetMinutes),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = sunriseOffsetMinutes.toFloat(),
                                onValueChange = { value ->
                                    viewModel.updateSunriseOffsetMinutes(value.toInt())
                                },
                                valueRange = -120f..120f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "日落偏移",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                                Text(
                                    text = formatOffsetLabel(sunsetOffsetMinutes),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = sunsetOffsetMinutes.toFloat(),
                                onValueChange = { value ->
                                    viewModel.updateSunsetOffsetMinutes(value.toInt())
                                },
                                valueRange = -120f..120f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    TriggerTypeOption(
                        label = "跟随系统深浅色",
                        summary = "系统切换浅色/深色模式时更换对应壁纸",
                        selected = triggerType == TriggerType.SYSTEM_THEME,
                        onClick = { viewModel.updateTriggerType(TriggerType.SYSTEM_THEME) }
                    )

                    // 定时模式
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

            // ─── 锁屏触发 ───
            SmallTitle(text = "锁屏触发")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
            ) {
                SwitchPreference(
                    checked = lockScreenChangeEnabled,
                    onCheckedChange = { viewModel.updateLockScreenChangeEnabled(it) },
                    title = "锁屏后更换壁纸",
                    summary = "屏幕锁定后更换为深色模式壁纸（含锁屏界面）"
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    // ─── 时间选择器 ───
    val hourState = remember { mutableIntStateOf(fixedTime.hour) }
    val minuteState = remember { mutableIntStateOf(fixedTime.minute) }

    WindowBottomSheet(
        show = showTimePicker,
        title = "选择时间",
        startAction = {
            IconButton(onClick = { showTimePicker = false }) {
                Icon(
                    imageVector = MiuixIcons.Close,
                    contentDescription = "取消"
                )
            }
        },
        endAction = {
            IconButton(onClick = {
                viewModel.updateFixedTime(LocalTime.of(hourState.intValue, minuteState.intValue))
                showTimePicker = false
            }) {
                Icon(
                    imageVector = MiuixIcons.Ok,
                    contentDescription = "确认"
                )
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
fun WallpaperPickerRow(
    source: WallpaperSource?,
    label: String,
    onPick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WallpaperThumbnail(
            source = source,
            size = 72.dp
        )
        Button(
            onClick = onPick,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                when {
                    source == null -> "选择${label}"
                    else -> "更换${label}"
                }
            )
        }
    }
}

@Composable
fun WallpaperPickerPair(
    daySource: WallpaperSource?,
    nightSource: WallpaperSource?,
    onPickDay: () -> Unit,
    onPickNight: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WallpaperPickerCard(
            source = daySource,
            label = "浅色模式",
            onClick = onPickDay,
            modifier = Modifier.weight(1f)
        )
        WallpaperPickerCard(
            source = nightSource,
            label = "深色模式",
            onClick = onPickNight,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun WallpaperPickerCard(
    source: WallpaperSource?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (source == null) {
            WallpaperThumbnail(
                source = source,
                modifier = Modifier.fillMaxWidth(),
                size = null,
                onClick = onClick
            )
        } else {
            FramedWallpaperThumbnail(
                source = source,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
private fun FramedWallpaperThumbnail(
    source: WallpaperSource,
    onClick: () -> Unit,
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
            onClick = onClick,
            showBorder = false,
            showBackground = true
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
    RadioButtonPreference(
        title = label,
        summary = summary,
        selected = selected,
        onClick = onClick,
        insideMargin = PaddingValues(vertical = 8.dp)
    )
}

private fun formatTime(time: LocalTime): String {
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

private fun formatOffsetLabel(minutes: Int): String {
    return when {
        minutes > 0 -> "延后 ${minutes} 分钟"
        minutes < 0 -> "提前 ${-minutes} 分钟"
        else -> "准点"
    }
}

private fun getDayWallpaperLabel(triggerType: TriggerType): String {
    return when (triggerType) {
        TriggerType.DAY_NIGHT -> "日间壁纸"
        TriggerType.SYSTEM_THEME -> "浅色模式"
        TriggerType.FIXED_TIME -> "要应用的壁纸"
    }
}

private fun getNightWallpaperLabel(triggerType: TriggerType): String {
    return when (triggerType) {
        TriggerType.DAY_NIGHT -> "夜间壁纸"
        TriggerType.SYSTEM_THEME -> "深色模式"
        TriggerType.FIXED_TIME -> "备用壁纸"
    }
}

enum class WallpaperSlot {
    DAY,
    NIGHT
}
