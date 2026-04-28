package com.xz.wallflip.ui.editor

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.theme.MiuixTheme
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

    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }
    var selectingWallpaperFor by remember { mutableStateOf<WallpaperSlot?>(null) }

    val scrollBehavior = MiuixScrollBehavior()
    val blurSupported = isRenderEffectSupported()
    Log.d("RuleEditorScreen", "Blur supported: $blurSupported")
    val backdrop = if (blurSupported) rememberLayerBackdrop() else null
    Log.d("RuleEditorScreen", "Backdrop created: ${backdrop != null}")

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
            Box(
                modifier = if (backdrop != null) {
                    Modifier.textureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        blurRadius = 50f,
                        colors = BlurColors(
                            blendColors = listOf(
                                BlendColorEntry(color = MiuixTheme.colorScheme.surface.copy(0.6f))
                            )
                        )
                    )
                } else Modifier.background(MiuixTheme.colorScheme.surface)
            ) {
                TopAppBar(
                    title = "编辑规则",
                    color = Color.Transparent,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.saveRule(onNavigateBack)
                }
            ) {
                Icon(Icons.Default.Check, contentDescription = "保存")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
                    .padding(paddingValues)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
            ) {
            Spacer(modifier = Modifier.height(12.dp))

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
                                    text = "${sunriseOffsetMinutes}分钟",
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
                                    text = "${sunsetOffsetMinutes}分钟",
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
                            Text("${fixedTime.hour.toString().padStart(2, '0')}:${fixedTime.minute.toString().padStart(2, '0')}")
                        }
                    }
                }
            }

            // ─── 壁纸来源 ───
            SmallTitle(text = "壁纸来源")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                insideMargin = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WallpaperPickerCard(
                        source = dayWallpaper,
                        label = if (triggerType == TriggerType.DAY_NIGHT) "浅色模式" else "日间壁纸",
                        onClick = {
                            selectingWallpaperFor = WallpaperSlot.DAY
                            imagePickerLauncher.launch("image/*")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WallpaperPickerCard(
                        source = nightWallpaper,
                        label = if (triggerType == TriggerType.DAY_NIGHT) "深色模式" else "夜间壁纸",
                        onClick = {
                            selectingWallpaperFor = WallpaperSlot.NIGHT
                            imagePickerLauncher.launch("image/*")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(72.dp))
            }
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
        WallpaperThumbnail(
            source = source,
            modifier = Modifier.fillMaxWidth(),
            size = null,
            onClick = onClick
        )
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.main
            )
            Text(
                text = summary,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}

enum class WallpaperSlot {
    DAY,
    NIGHT
}
