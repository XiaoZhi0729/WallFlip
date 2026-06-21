@file:OptIn(ExperimentalScrollBarApi::class)

package com.xz.wallflip.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.res.Configuration
import android.widget.Toast
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.R
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.ui.components.KyantProgressiveBlurTopBar
import com.xz.wallflip.ui.components.rememberKyantTopBarBackdrop
import com.xz.wallflip.ui.components.liquid.FloatingLiquidBackButton
import com.xz.wallflip.ui.components.liquid.LiquidSwitchPreference
import com.xz.wallflip.ui.modifier.shaderRipple
import com.xz.wallflip.ui.modifier.tiltOnPress
import com.xz.wallflip.update.CheckResult
import com.xz.wallflip.update.UpdateChecker
import com.kyant.backdrop.backdrops.LayerBackdrop as KyantLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberKyantLayerBackdrop
import io.github.vinceglb.confettikit.compose.ConfettiKit
import io.github.vinceglb.confettikit.core.Angle
import io.github.vinceglb.confettikit.core.Party
import io.github.vinceglb.confettikit.core.Position
import io.github.vinceglb.confettikit.core.emitter.Emitter
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.shapes.SmoothRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.miuixCapsuleShape
import kotlin.time.Duration.Companion.seconds

@Composable
fun AboutPage(
    nav: NavPath<com.xz.wallflip.navigation.Screen>,
    padding: PaddingValues,
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val topBarBackdrop = rememberKyantTopBarBackdrop()
    val buttonBackdrop = rememberKyantLayerBackdrop()
    val contentBackdrop = rememberKyantLayerBackdrop()

    // 长按大图卡撒花：每次长按递增触发新一轮 ConfettiKit 重组
    var confettiBurstKey by remember { mutableIntStateOf(0) }

    // 启动时检查更新开关
    var checkUpdateOnStartup by remember { mutableStateOf(prefs.checkUpdateOnStartup) }
    // 手动检查更新
    var isCheckingForUpdates by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                KyantProgressiveBlurTopBar(
                    backdrop = topBarBackdrop,
                    exportedBackdrop = buttonBackdrop,
                ) {
                    SmallTopAppBar(
                        title = "关于",
                        color = Color.Transparent,
                        navigationIcon = {
                            Spacer(Modifier.size(50.dp))
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(Modifier.fillMaxSize()) {
                // 内容层 backdrop 源（供 LiquidSwitchPreference 采样）：独立空 Box，与顶栏源为兄弟节点
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.background)
                        .kyantLayerBackdrop(contentBackdrop),
                )
                // 顶栏 backdrop 源：包裹内容（LazyColumn 嵌于其中），与 SettingsScreen 一致
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.background)
                        .kyantLayerBackdrop(topBarBackdrop),
                ) {
                    AboutContent(
                        padding = PaddingValues(
                            top = innerPadding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        ),
                        lazyListState = lazyListState,
                        contentBackdrop = contentBackdrop,
                        checkUpdateOnStartup = checkUpdateOnStartup,
                        onCheckUpdateOnStartupChange = {
                            checkUpdateOnStartup = it
                            prefs.checkUpdateOnStartup = it
                        },
                        isCheckingForUpdates = isCheckingForUpdates,
                        onCheckForUpdates = {
                            if (isCheckingForUpdates) return@AboutContent
                            scope.launch {
                                isCheckingForUpdates = true
                                try {
                                    when (val result = UpdateChecker.check(BuildConfig.VERSION_CODE)) {
                                        is CheckResult.HasUpdate -> {
                                            prefs.hasUpdateAvailable = true
                                            nav.push(
                                                com.xz.wallflip.navigation.Screen.Changelog,
                                                NavTransitionType.SwipeRight,
                                            )
                                        }
                                        CheckResult.UpToDate -> {
                                            prefs.hasUpdateAvailable = false
                                            Toast.makeText(context, "已是最新版本", Toast.LENGTH_SHORT).show()
                                        }
                                        CheckResult.Failed ->
                                            Toast.makeText(context, "检查更新失败", Toast.LENGTH_SHORT).show()
                                    }
                                } finally {
                                    isCheckingForUpdates = false
                                }
                            }
                        },
                        onLongPressLogo = { confettiBurstKey += 1 },
                        onNavigateToLicense = {
                            nav.push(com.xz.wallflip.navigation.Screen.LicenseDetail, NavTransitionType.SwipeRight)
                        },
                        onNavigateToChangelog = {
                            nav.push(com.xz.wallflip.navigation.Screen.Changelog, NavTransitionType.SwipeRight)
                        },
                    )
                }
            }
        }
        FloatingLiquidBackButton(onClick = { nav.pop() }, backdrop = buttonBackdrop)

        if (confettiBurstKey > 0) {
            // 强制每次长按里程碑都重新组合以重新触发撒花
            key(confettiBurstKey) {
                ConfettiKit(
                    modifier = Modifier.fillMaxSize(),
                    parties = parade(),
                )
            }
        }
    }
}
// PLACEHOLDER_NEWCONTENT
@Composable
private fun AboutContent(
    padding: PaddingValues,
    lazyListState: LazyListState,
    contentBackdrop: KyantLayerBackdrop,
    checkUpdateOnStartup: Boolean,
    onCheckUpdateOnStartupChange: (Boolean) -> Unit,
    isCheckingForUpdates: Boolean,
    onCheckForUpdates: () -> Unit,
    onLongPressLogo: () -> Unit,
    onNavigateToLicense: () -> Unit,
    onNavigateToChangelog: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val configuration = LocalConfiguration.current
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTabletLandscape = isLargeScreen && isLandscape

    val scrollPadding = pageContentPadding(
        padding,
        padding,
        false,
        extraStart = WindowInsets.displayCutout.asPaddingValues().calculateLeftPadding(LayoutDirection.Ltr),
        extraEnd = WindowInsets.displayCutout.asPaddingValues().calculateRightPadding(LayoutDirection.Ltr),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = scrollPadding.calculateTopPadding(),
                start = scrollPadding.calculateLeftPadding(LayoutDirection.Ltr),
                end = scrollPadding.calculateRightPadding(LayoutDirection.Ltr),
                bottom = scrollPadding.calculateBottomPadding(),
            ),
        ) {
            // 1. 顶部大图卡 / 平板横屏双列
            item(key = "hero") {
                if (isTabletLandscape) {
                    // 平板横屏：左图（竖版无 _pad）+ 右侧信息列
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 12.dp, end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // 左列：竖版图（2:3），宽度占左半
                        val isDarkHero = isSystemInDarkTheme()
                        val leftRes = if (isDarkHero) R.drawable.about_background else R.drawable.about_background_light
                        val heroShape = SmoothRoundedCornerShape(24.dp)
                        val density = LocalDensity.current
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .tiltOnPress(maxTilt = 10f)
                                .shaderRipple(dark = !isDarkHero)
                                .pointerInput(onNavigateToChangelog, onLongPressLogo) {
                                    detectTapGestures(
                                        onTap = { onNavigateToChangelog() },
                                        onLongPress = { onLongPressLogo() },
                                    )
                                }
                                .clip(heroShape)
                                .paint(
                                    painter = painterResource(leftRes),
                                    contentScale = ContentScale.Crop,
                                )
                                .drawBehind {
                                    val outline = heroShape.createOutline(size, LayoutDirection.Ltr, density)
                                    drawOutline(
                                        outline = outline,
                                        style = Stroke(4.dp.toPx()),
                                        color = if (isDarkHero) Color.White.copy(.2f) else Color.Black.copy(.05f),
                                        blendMode = BlendMode.Luminosity,
                                    )
                                },
                        )
                        // 右列：所有信息卡
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SectionHeader("开发者", topPadding = 0.dp)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                            ) {
                                DeveloperRow(
                                    name = "XiaoZhi",
                                    tagline = "I wish that I can turn back time.",
                                    avatarRes = R.drawable.touxiang,
                                    badges = listOf("主开发者", "设计"),
                                    onClick = { uriHandler.openUri("https://github.com/XiaoZhi0729") },
                                )
                            }
                            SectionHeader("版本信息", topPadding = 0.dp)
                            VersionInfoCard(modifier = Modifier.fillMaxWidth())
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                            ) {
                                LiquidSwitchPreference(
                                    title = "启动时检查更新",
                                    checked = checkUpdateOnStartup,
                                    onCheckedChange = onCheckUpdateOnStartupChange,
                                    backdrop = contentBackdrop,
                                )
                                ArrowPreference(
                                    title = if (isCheckingForUpdates) "正在检查更新…" else "检查更新",
                                    enabled = !isCheckingForUpdates,
                                    onClick = onCheckForUpdates,
                                )
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                            ) {
                                ArrowPreference(
                                    title = "开源许可",
                                    endActions = {
                                        Text(
                                            text = "Apache-2.0",
                                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                                            color = colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                    onClick = { uriHandler.openUri("https://www.apache.org/licenses/LICENSE-2.0.txt") },
                                )
                                ArrowPreference(
                                    title = "开源项目使用",
                                    onClick = onNavigateToLicense,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "点击卡片以进入更新日志页面",
                                style = MiuixTheme.textStyles.body2,
                                color = colorScheme.onSurfaceVariantActions.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                } else {
                    AboutHeroCard(
                        onClick = onNavigateToChangelog,
                        onLongPress = onLongPressLogo,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            if (!isTabletLandscape) {
                // 2. 开发者分组
                item(key = "developer") {
                    SectionHeader("开发者")
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                    ) {
                        DeveloperRow(
                            name = "XiaoZhi",
                            tagline = "I wish that I can turn back time.",
                            avatarRes = R.drawable.touxiang,
                            badges = listOf("主开发者", "设计"),
                            onClick = { uriHandler.openUri("https://github.com/XiaoZhi0729") },
                        )
                    }
                }

                // 3. 版本信息分组
                item(key = "version") {
                    SectionHeader("版本信息")
                    VersionInfoCard(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }

                // 4. 更新分组
                item(key = "update") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                    ) {
                        LiquidSwitchPreference(
                            title = "启动时检查更新",
                            checked = checkUpdateOnStartup,
                            onCheckedChange = onCheckUpdateOnStartupChange,
                            backdrop = contentBackdrop,
                        )
                        ArrowPreference(
                            title = if (isCheckingForUpdates) "正在检查更新…" else "检查更新",
                            enabled = !isCheckingForUpdates,
                            onClick = onCheckForUpdates,
                        )
                    }
                }

                // 5. 开源许可分组
                item(key = "license") {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
                    ) {
                        ArrowPreference(
                            title = "开源许可",
                            endActions = {
                                Text(
                                    text = "Apache-2.0",
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = {
                                uriHandler.openUri("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            },
                        )
                        ArrowPreference(
                            title = "开源项目使用",
                            onClick = onNavigateToLicense,
                        )
                    }
                    Text(
                        text = "点击卡片以进入更新日志页面",
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceVariantActions.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
        VerticalScrollBar(
            adapter = rememberScrollBarAdapter(lazyListState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            trackPadding = scrollPadding,
        )
    }
}

@Composable
private fun SectionHeader(text: String, topPadding: androidx.compose.ui.unit.Dp = 18.dp) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.subtitle,
        color = colorScheme.onSurfaceVariantActions,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = topPadding, bottom = 8.dp),
    )
}
// PLACEHOLDER_ROWS

@Composable
private fun DeveloperRow(
    name: String,
    tagline: String,
    avatarRes: Int,
    badges: List<String>,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(avatarRes),
            contentDescription = "$name 头像",
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = name,
                fontSize = 18.sp,
                fontWeight = FontWeight.W500,
                color = colorScheme.onSurface,
            )
            Text(
                text = tagline,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariantActions,
            )
            Row(modifier = Modifier.padding(top = 4.dp)) {
                badges.forEach { DeveloperBadge(it) }
            }
        }
        Image(
            painter = painterResource(R.drawable.ic_ios_back),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colorScheme.onSurfaceVariantActions),
            modifier = Modifier
                .size(width = 9.dp, height = 16.dp)
                .graphicsLayer { scaleX = -1f },
        )
    }
}

@Composable
private fun DeveloperBadge(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        color = colorScheme.onSurfaceVariantActions,
        modifier = Modifier
            .padding(end = 4.dp)
            .background(
                color = colorScheme.onSurface.copy(alpha = 0.06f),
                shape = miuixCapsuleShape(),
            )
            .padding(vertical = 2.dp, horizontal = 8.dp),
    )
}

@Composable
private fun VersionInfoCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(colorScheme.surfaceContainer, Color.Transparent),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            VersionInfoRow(label = "版本名称", value = BuildConfig.VERSION_NAME)
            VersionInfoRow(label = "版本号", value = BuildConfig.VERSION_CODE.toString())
        }
    }
}

@Composable
private fun VersionInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = colorScheme.onSurface,
        )
        Text(
            text = value,
            fontSize = 16.sp,
            textAlign = TextAlign.End,
            color = colorScheme.onSurfaceVariantActions,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )
    }
}
/**
 * 关于页大图卡（Cresto 风格）。预渲染主视觉图 + Luminosity 发光描边 + 按压倾斜。
 * 单击跳更新日志，长按撒花。
 *
 * 图按设备 + 深浅色四选一：
 * - 手机竖版（2:3）：about_background / about_background_light
 * - 平板横版（~4:3）：about_background_pad / about_background_light_pad
 */
@Composable
private fun AboutHeroCard(
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isDark = isSystemInDarkTheme()
    val isLargeScreen = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val shape = SmoothRoundedCornerShape(24.dp)

    val heroRes = when {
        isLargeScreen && isDark -> R.drawable.about_background_pad
        isLargeScreen           -> R.drawable.about_background_light_pad
        isDark                  -> R.drawable.about_background
        else                    -> R.drawable.about_background_light
    }
    val ratio = if (isLargeScreen) 2f / 1f else 2f / 3f

    Box(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .aspectRatio(ratio),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .tiltOnPress(maxTilt = 10f)
                .shaderRipple(dark = !isDark)
                .pointerInput(onClick, onLongPress) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onLongPress = { onLongPress() },
                    )
                }
                .clip(shape)
                .paint(
                    painter = painterResource(heroRes),
                    contentScale = ContentScale.Crop,
                )
                .drawBehind {
                    val outline = shape.createOutline(
                        size = size,
                        layoutDirection = LayoutDirection.Ltr,
                        density = density,
                    )
                    drawOutline(
                        outline = outline,
                        style = Stroke(4.dp.toPx()),
                        color = if (isDark) Color.White.copy(.2f) else Color.Black.copy(.05f),
                        blendMode = BlendMode.Luminosity,
                    )
                },
        )
    }
}

private fun parade(): List<Party> {
    val party = Party(
        speed = 10f,
        maxSpeed = 30f,
        damping = 0.91f,
        angle = Angle.RIGHT - 45,
        spread = 270,
        colors = listOf(
            Color(0xFFFBBF24).toArgb(),
            Color(0xFFA855F7).toArgb(),
            Color(0xFFF43F5E).toArgb(),
            Color(0xFFEC4899).toArgb(),
            Color(0xFF60A5FA).toArgb(),
            Color(0xFFFB923C).toArgb(),
            Color(0xFF4ADE80).toArgb(),
        ),
        timeToLive = 4000L,
        emitter = Emitter(duration = 0.8.seconds).perSecond(150),
        position = Position.Relative(-0.1, 0.1),
    )

    return listOf(
        party,
        party.copy(
            angle = party.angle - 90,
            position = Position.Relative(1.1, 0.1),
        ),
    )
}



