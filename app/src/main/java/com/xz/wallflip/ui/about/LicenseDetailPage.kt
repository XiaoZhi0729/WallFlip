package com.xz.wallflip.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.components.KyantProgressiveBlurTopBar
import com.xz.wallflip.ui.components.rememberKyantTopBarBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberKyantLayerBackdrop
import com.xz.wallflip.ui.components.liquid.FloatingLiquidBackButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior

import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class LicenseEntry(
    val name: String,
    val description: String,
    val author: String,
    val license: String,
    val url: String,
)

private val licenseItems = listOf(
    LicenseEntry(
        name = "MIUIX",
        description = "HyperOS 风格 Compose 组件库",
        author = "YuKongA",
        license = "Apache-2.0",
        url = "https://github.com/YuKongA/Compose-Miuix-UI",
    ),
    LicenseEntry(
        name = "Jetpack Compose",
        description = "Android 现代声明式 UI 框架",
        author = "Google",
        license = "Apache-2.0",
        url = "https://developer.android.com/jetpack/compose",
    ),
    LicenseEntry(
        name = "Room",
        description = "Android 本地数据库持久化框架",
        author = "Google",
        license = "Apache-2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/room",
    ),
    LicenseEntry(
        name = "WorkManager",
        description = "Android 后台任务调度框架",
        author = "Google",
        license = "Apache-2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/work",
    ),
    LicenseEntry(
        name = "Coil",
        description = "Kotlin 协程图片加载库",
        author = "Coil Contributors",
        license = "Apache-2.0",
        url = "https://github.com/coil-kt/coil",
    ),
    LicenseEntry(
        name = "NavigationDemo",
        description = "Compose Navigation3 使用示例",
        author = "姚赞丰",
        license = "Apache-2.0",
        url = "https://b23.tv/eQKEawg",
    ),
    LicenseEntry(
        name = "Gson",
        description = "Google JSON 序列化/反序列化库",
        author = "Google",
        license = "Apache-2.0",
        url = "https://github.com/google/gson",
    ),
    LicenseEntry(
        name = "Kotlinx Serialization",
        description = "Kotlin 官方序列化框架",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/Kotlin/kotlinx.serialization",
    ),
    LicenseEntry(
        name = "Navigation3",
        description = "Compose 导航框架",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/JetBrains/compose-multiplatform",
    ),
    LicenseEntry(
        name = "Kotlin",
        description = "现代编程语言",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/JetBrains/kotlin",
    ),
    LicenseEntry(
        name = "OkHttp",
        description = "Android/JVM HTTP 客户端库",
        author = "Square",
        license = "Apache-2.0",
        url = "https://github.com/square/okhttp",
    ),
    LicenseEntry(
        name = "Kyant Shapes",
        description = "G2 连续曲率平滑圆角形状库",
        author = "Kyant0",
        license = "Apache-2.0",
        url = "https://github.com/Kyant0/shapes",
    ),
    LicenseEntry(
        name = "Haze",
        description = "Compose 渐进模糊效果库",
        author = "Chris Banes",
        license = "Apache-2.0",
        url = "https://github.com/chrisbanes/haze",
    ),
    LicenseEntry(
        name = "ConfettiKit",
        description = "Compose 彩花粒子动效库",
        author = "vinceglb",
        license = "MIT",
        url = "https://github.com/vinceglb/ConfettiKit",
    ),
    LicenseEntry(
        name = "Cresto",
        description = "iOS 风格图标与界面设计资源",
        author = "Nevodev",
        license = "MIT",
        url = "https://github.com/Nevodev/Cresto",
    ),
    LicenseEntry(
        name = "AndroidLiquidGlass",
        description = "Android 液态玻璃视觉效果库",
        author = "Kyant0",
        license = "Apache-2.0",
        url = "https://github.com/Kyant0/AndroidLiquidGlass",
    ),
    LicenseEntry(
        name = "backdrop",
        description = "Compose 实时背景采样库，支撑模糊/液态玻璃效果",
        author = "Kyant0",
        license = "Apache-2.0",
        url = "https://github.com/Kyant0/backdrop",
    ),
)

@Composable
fun LicenseDetailPage(
    nav: NavPath<com.xz.wallflip.navigation.Screen>
) {
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = MiuixScrollBehavior()
    val hazeState = rememberKyantTopBarBackdrop()
    val buttonBackdrop = rememberKyantLayerBackdrop()
    val layoutDirection = LocalLayoutDirection.current

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            KyantProgressiveBlurTopBar(
                backdrop = hazeState,
                exportedBackdrop = buttonBackdrop,
            ) {
                TopAppBar(
                    title = "开源项目使用",
                    largeTitle = "开源项目使用",
                    scrollBehavior = scrollBehavior,
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    navigationIcon = {
                        Spacer(Modifier.size(50.dp))
                    },
                )
            }
        },
    ) { paddingValues ->
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            end = paddingValues.calculateEndPadding(layoutDirection),
            bottom = 0.dp,
        )

        // 外层 Box：backdrop 层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(hazeState)
        ) {
            // 中层 Box：padding 层
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                // 内层：列表内容
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding(),
                        bottom = paddingValues.calculateBottomPadding()
                    )
                ) {
                    item {
                        Box(modifier = Modifier.height(12.dp))
                    }

                    licenseItems.forEachIndexed { index, item ->
                        item(key = "license_$index") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = if (index < licenseItems.lastIndex) 0.dp else 0.dp),
                            ) {
                                ArrowPreference(
                                    title = item.name,
                                    summary = "${item.description}\n许可: ${item.license} — ${item.author}",
                                    summaryColor = top.yukonga.miuix.kmp.basic.BasicComponentDefaults.summaryColor(
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    ),
                                    onClick = { uriHandler.openUri(item.url) },
                                )
                            }

                            if (index < licenseItems.lastIndex) {
                                Box(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.height(6.dp))
                    }

                    item {
                        Text(
                            text = "在此，谨向上述所有开源项目及其全体贡献者致以最诚挚、最衷心的感谢。正是你们对技术民主化的坚定信念、持续不断的创造与毫无保留的分享，构筑了现代软件工程的基石。你们的劳动不仅降低了创新的门槛，更滋养了一个蓬勃生长的协作生态。这份恩惠，WallFlip铭感于心。",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Left,
                        )
                    }
                }
            }
        }
    }
        FloatingLiquidBackButton(onClick = { nav.pop() }, backdrop = buttonBackdrop)
    }
}
