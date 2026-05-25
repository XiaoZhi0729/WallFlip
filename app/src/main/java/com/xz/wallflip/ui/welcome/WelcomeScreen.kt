package com.xz.wallflip.ui.welcome

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.about.effect.BgEffectBackground
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import com.xz.wallflip.util.BatteryOptimizationHelper
import com.xz.wallflip.util.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.shapes.SmoothRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val WELCOME_SHARED_KEY = "welcome_intro"
private const val WELCOME_DONE_BUTTON_KEY = "welcome_done_button"

private data class PermissionRow(
    val title: String,
    val summary: String,
    val checked: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun WelcomeScreen(
    nav: NavPath<Screen>,
    isSetup: Boolean,
) {
    if (isSetup) {
        WelcomeSetup(nav = nav)
    } else {
        WelcomeIntro(nav = nav)
    }
}

@Composable
private fun WelcomeIntro(
    nav: NavPath<Screen>,
) {
    val backdrop = rememberLayerBackdrop()
    val blurEnabled = remember { isRenderEffectSupported() }
    val isDark = isSystemInDarkTheme()
    val titleColors = rememberWelcomeTitleColors(isDark)
    val buttonColors = rememberWelcomeButtonColors(isDark)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background),
    ) {
        BgEffectBackground(
            dynamicBackground = true,
            modifier = Modifier.fillMaxSize(),
            bgModifier = Modifier.layerBackdrop(backdrop),
            isFullSize = true,
            effectBackground = true,
            isOs3Effect = true,
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .textureBlur(
                            backdrop = backdrop,
                            shape = SmoothRoundedCornerShape(28.dp),
                            blurRadius = 150f,
                            colors = titleColors,
                            contentBlendMode = ComposeBlendMode.DstIn,
                            downscaleFactor = 16,
                            enabled = blurEnabled,
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "WallFlip",
                        color = MiuixTheme.colorScheme.onBackground,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            NavSharedElement(
                key = WELCOME_SHARED_KEY,
                cornerRadius = 36.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 144.dp)
                    .size(72.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .textureBlur(
                            backdrop = backdrop,
                            shape = SmoothRoundedCornerShape(36.dp),
                            blurRadius = 24f,
                            colors = buttonColors,
                            downscaleFactor = 8,
                            enabled = blurEnabled,
                        )
                        .clip(SmoothRoundedCornerShape(36.dp))
                        .clickable {
                            nav.push(
                                item = Screen.WelcomeSetup,
                                type = NavTransitionType.Zoom,
                                sharedKey = WELCOME_SHARED_KEY,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Back,
                        contentDescription = "继续",
                        modifier = Modifier
                            .size(30.dp)
                            .graphicsLayer { scaleX = -1f },
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeSetup(
    nav: NavPath<Screen>,
) {
    val context = LocalContext.current
    val backdrop = rememberTopBarBlurBackdrop()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()
    val prefs = remember { AppPreferences(context) }
    val partialContinueButtonColor = remember(isDark) {
        if (isDark) Color(0xFF343434) else Color(0xFFECECEC)
    }
    var refreshTick by remember { mutableIntStateOf(0) }

    fun goNext() {
        nav.push(
            item = Screen.WelcomeDone,
            type = NavTransitionType.SwipeRight,
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        refreshTick++
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionRows = remember(refreshTick, context, prefs.autoStartGuideEnabled) {
        listOf(
            PermissionRow(
                title = "通知权限",
                summary = "显示壁纸切换结果和后台驻留状态。",
                checked = PermissionHelper.hasNotificationPermission(context),
                onClick = {
                    Toast.makeText(context, "请在系统弹窗中允许通知权限", Toast.LENGTH_SHORT).show()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            ),
            PermissionRow(
                title = "精确闹钟权限",
                summary = "保证定时换壁纸规则能够准点触发。",
                checked = PermissionHelper.canScheduleExactAlarms(context),
                onClick = {
                    Toast.makeText(context, "请允许精确闹钟权限，确保定时规则准点触发", Toast.LENGTH_SHORT).show()
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure {
                            Toast.makeText(context, "无法打开系统授权页，请手动前往系统设置开启", Toast.LENGTH_SHORT).show()
                        }
                },
            ),
            PermissionRow(
                title = "忽略电池优化",
                summary = "避免系统省电策略中断后台自动切换。",
                checked = PermissionHelper.isIgnoringBatteryOptimizations(context),
                onClick = {
                    Toast.makeText(context, "请允许忽略电池优化，避免后台任务被系统中断", Toast.LENGTH_SHORT).show()
                    BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                },
            ),
            PermissionRow(
                title = "自启动权限",
                summary = "开机后继续调度壁纸规则。",
                checked = prefs.autoStartGuideEnabled,
                onClick = {
                    Toast.makeText(context, "请开启自启动权限，返回后会自动刷新状态", Toast.LENGTH_SHORT).show()
                    prefs.autoStartGuideEnabled = true
                    refreshTick++
                    BatteryOptimizationHelper.openAutoStartSettings(context)
                },
            ),
        )
    }
    val allPermissionsGranted = permissionRows.all { it.checked }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                    title = "",
                    largeTitle = "",
                    color = Color.Transparent,
                    navigationIcon = {
                        IconButton(onClick = { nav.pop() }) {
                            Icon(MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                    bottomContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp)
                                .padding(top = 0.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "权限授权",
                                style = MiuixTheme.textStyles.title1,
                                color = MiuixTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(
                    top = 12.dp,
                    bottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 156.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Column {
                            permissionRows.forEach { row ->
                                PermissionSwitchRow(row = row)
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "部分权限由于系统兼容性可能无法及时更新开启状态",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.background)
                    .padding(horizontal = 26.dp)
                    .padding(
                        top = 12.dp,
                        bottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { goNext() },
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 52.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = partialContinueButtonColor,
                        contentColor = MiuixTheme.colorScheme.onSecondaryVariant,
                    ),
                ) {
                    Text(
                        text = "部分授权继续",
                        fontWeight = FontWeight.Bold,
                    )
                }
                Button(
                    onClick = {
                        if (allPermissionsGranted) {
                            goNext()
                        } else {
                            Toast.makeText(context, "请先完成上方所有权限授权", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 52.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(
                        text = "全部授权继续",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(row: PermissionRow) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = row.title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                text = row.summary,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = row.checked,
            onCheckedChange = { row.onClick() },
        )
    }
}

@Composable
fun WelcomeDoneScreen(
    nav: NavPath<Screen>,
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop()
    val blurEnabled = remember { isRenderEffectSupported() }
    val isDark = isSystemInDarkTheme()
    val titleColors = rememberWelcomeTitleColors(isDark)
    val doneButtonColor = remember(isDark) {
        if (isDark) Color(0x33FFFFFF) else Color(0xCC1A1A1A)
    }
    val exitProgress = remember { Animatable(0f) }
    val buttonInteractionSource = remember { MutableInteractionSource() }
    val isButtonPressed by buttonInteractionSource.collectIsPressedAsState()
    var setupDone by remember { mutableStateOf(false) }
    var isEnteringHome by remember { mutableStateOf(false) }
    val buttonScale by animateFloatAsState(
        targetValue = if (isButtonPressed || isEnteringHome) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 650f,
        ),
        label = "welcome-done-button-scale",
    )

    LaunchedEffect(Unit) {
        delay(2_000)
        setupDone = true
    }

    suspend fun enterHome() {
        if (isEnteringHome) return
        isEnteringHome = true
        exitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320),
        )
        prefs.isFirstLaunch = false
        prefs.lastSeenVersionCode = BuildConfig.VERSION_CODE
        nav.pushAndClearHistory(
            item = Screen.Home(playWelcomeEntryAnimation = true),
            type = NavTransitionType.None,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .graphicsLayer {
                alpha = 1f - exitProgress.value
                val scale = 1f - 0.025f * exitProgress.value
                scaleX = scale
                scaleY = scale
            },
    ) {
        BgEffectBackground(
            dynamicBackground = true,
            modifier = Modifier.fillMaxSize(),
            bgModifier = Modifier.layerBackdrop(backdrop),
            isFullSize = true,
            effectBackground = true,
            isOs3Effect = true,
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .textureBlur(
                            backdrop = backdrop,
                            shape = SmoothRoundedCornerShape(28.dp),
                            blurRadius = 150f,
                            colors = titleColors,
                            contentBlendMode = ComposeBlendMode.DstIn,
                            downscaleFactor = 16,
                            enabled = blurEnabled,
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "WallFlip",
                            color = MiuixTheme.colorScheme.onBackground,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (setupDone) "设置完毕" else "正在设置应用",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onBackground,
                            fontSize = 24.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = setupDone,
                enter = fadeIn(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                NavSharedElement(
                    key = WELCOME_DONE_BUTTON_KEY,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp)
                        .padding(bottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
                ) {
                    Button(
                        onClick = { scope.launch { enterHome() } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            },
                        minHeight = 52.dp,
                        interactionSource = buttonInteractionSource,
                        enabled = !isEnteringHome,
                        colors = ButtonDefaults.buttonColors(
                            color = doneButtonColor,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = "进入首页",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberWelcomeTitleColors(isDark: Boolean): BlurColors {
    val titleBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }
    return remember(titleBlend) { BlurColors(blendColors = titleBlend) }
}

@Composable
private fun rememberWelcomeButtonColors(isDark: Boolean): BlurColors {
    return remember(isDark) {
        if (isDark) {
            BlurColors(
                blendColors = listOf(
                    BlendColorEntry(Color(0x33ffffff), BlurBlendMode.SrcOver),
                ),
                saturation = 1.3f,
            )
        } else {
            BlurColors(
                blendColors = listOf(
                    BlendColorEntry(Color(0xCC1a1a1a), BlurBlendMode.SrcOver),
                ),
                saturation = 1.4f,
            )
        }
    }
}