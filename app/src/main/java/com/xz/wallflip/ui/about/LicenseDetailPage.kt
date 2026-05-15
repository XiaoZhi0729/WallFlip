package com.xz.wallflip.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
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
        name = "Coil",
        description = "Kotlin 协程图片加载库",
        author = "Colin White",
        license = "Apache-2.0",
        url = "https://github.com/coil-kt/coil",
    ),
    LicenseEntry(
        name = "Okio",
        description = "高效 I/O 库",
        author = "Jesse Wilson",
        license = "Apache-2.0",
        url = "https://github.com/square/okio",
    ),
    LicenseEntry(
        name = "Kotlin",
        description = "由 JetBrains 开发的现代编程语言",
        author = "Andrey Breslav",
        license = "Apache-2.0",
        url = "https://github.com/JetBrains/kotlin",
    ),
    LicenseEntry(
        name = "Android Jetpack",
        description = "Room + WorkManager + Compose 等核心框架",
        author = "Google",
        license = "Apache-2.0",
        url = "https://developer.android.com/jetpack",
    ),
)

@Composable
fun LicenseDetailPage(
    nav: NavPath<com.xz.wallflip.navigation.Screen>
) {
    val uriHandler = LocalUriHandler.current
    val backdrop = rememberTopBarBlurBackdrop()

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                title = "开源项目使用",
                color = androidx.compose.ui.graphics.Color.Transparent,
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) {
                        Icon(MiuixIcons.Back, contentDescription = "返回")
                    }
                },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop)
                .padding(padding),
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
                            onClick = { uriHandler.openUri(item.url) },
                        )
                    }

                    if (index < licenseItems.lastIndex) {
                        Box(modifier = Modifier.height(12.dp))
                    }
                }
            }

            item {
                Box(modifier = Modifier.height(12.dp))
            }
        }
    }
}
