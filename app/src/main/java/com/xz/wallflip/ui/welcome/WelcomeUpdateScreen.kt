package com.xz.wallflip.ui.welcome

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import top.yukonga.miuix.kmp.theme.miuixShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.wallpaper.CacheBackfillProgress
import com.xz.wallflip.domain.wallpaper.WallpaperRenderCacheBackfiller
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.components.BlurredTopBar
import com.xz.wallflip.ui.components.rememberTopBarBlurBackdrop
import com.xz.wallflip.update.CheckResult
import com.xz.wallflip.update.DownloadState
import com.xz.wallflip.update.UpdateDownloader
import com.xz.wallflip.update.pendingUpdateForNavigation
import com.xz.wallflip.update.UpdateInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val WELCOME_UPDATE_DONE_BUTTON_KEY = "welcome_update_done_button"

private const val FOOTER_TITLE = "注意事项"

private val FOOTER_LINES = listOf(
    "更新过程中请保持网络连接",
    "下载完成后将自动跳转安装，请勿关闭应用",
    "如遇安装失败，请前往系统设置允许「安装未知应用」权限",
    "更新不会影响已设置的壁纸规则和应用数据",
    "问题反馈 QQ：2315965945",
)

@Composable
fun WelcomeUpdateScreen(
    nav: NavPath<Screen>,
    onCheckUpdate: (suspend () -> CheckResult)? = null,
    changelogSections: List<UpdateSection>? = null,
    isLoading: Boolean = false,
) {
    val backdrop = rememberTopBarBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingUpdateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkState by remember { mutableStateOf<CheckState>(CheckState.Idle) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var pausedProgress by remember { mutableIntStateOf(0) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    val isDark = isSystemInDarkTheme()
    val logoRes = if (isDark) {
        com.xz.wallflip.R.drawable.logo_shense
    } else {
        com.xz.wallflip.R.drawable.logo_qianse
    }
    val displaySections = changelogSections ?: emptyList()

    val showNewVersion = checkState == CheckState.ReadyToDownload
            || checkState == CheckState.Downloading
            || checkState == CheckState.DownloadPaused
            || checkState == CheckState.DownloadFailed

    val versionText = when {
        isLoading -> "正在检查更新..."
        showNewVersion && pendingUpdateInfo != null ->
            "v${pendingUpdateInfo!!.versionName} (${pendingUpdateInfo!!.versionCode})"
        else -> "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    }

    val buttonText = when {
        onCheckUpdate == null -> "继续"
        checkState == CheckState.Checking -> "正在检查更新"
        checkState == CheckState.ReadyToDownload -> "下载新版本"
        checkState == CheckState.DownloadPaused -> "继续下载"
        checkState == CheckState.DownloadFailed -> "重试"
        else -> "检查更新"
    }

    fun startDownload() {
        val info = pendingUpdateInfo ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
                return
            }
        }
        checkState = CheckState.Downloading
        downloadJob = scope.launch {
            UpdateDownloader.downloadApk(context, info.downloadUrl).collect { state ->
                when (state) {
                    is DownloadState.Progress -> {
                        downloadProgress = if (state.percent >= 0) state.percent else 0
                    }
                    is DownloadState.Completed -> {
                        UpdateDownloader.installApk(context, state.file)
                        checkState = CheckState.Idle
                    }
                    is DownloadState.Failed -> {
                        checkState = CheckState.DownloadFailed
                        android.widget.Toast.makeText(context, "下载失败: ${state.message}", android.widget.Toast.LENGTH_LONG).show()
                    }
                    else -> {}
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        pendingUpdateForNavigation?.let { info ->
            pendingUpdateForNavigation = null
            pendingUpdateInfo = info
            checkState = CheckState.ReadyToDownload
        }
    }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                    title = "软件更新",
                    largeTitle = "",
                    scrollBehavior = scrollBehavior,
                    color = Color.Transparent,
                    navigationIcon = {
                        IconButton(onClick = { nav.pop() }) {
                            Icon(MiuixIcons.Back, contentDescription = "返回")
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            end = paddingValues.calculateEndPadding(layoutDirection),
            bottom = 0.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding() + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + 128.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(id = logoRes),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth(0.5f),
                                contentScale = ContentScale.Fit,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = versionText,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                textAlign = TextAlign.Center,
                            )
                            if (!isLoading) {
                                Spacer(modifier = Modifier.height(100.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }

                    if (!isLoading) {
                        items(displaySections) { section ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp),
                            ) {
                                Text(
                                    text = section.title,
                                    style = MiuixTheme.textStyles.title4,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    section.content.forEach { line ->
                                        Text(
                                            text = line,
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 26.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.35f))
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = FOOTER_TITLE,
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    FOOTER_LINES.forEach { line ->
                                        Row {
                                            Text(
                                                text = "· ",
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            )
                                            Text(
                                                text = line,
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }

            if (!isLoading) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(MiuixTheme.colorScheme.background)
                        .padding(horizontal = 26.dp)
                        .padding(
                            top = 12.dp,
                            bottom = paddingValues.calculateBottomPadding() + 24.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (checkState == CheckState.Downloading || checkState == CheckState.DownloadPaused) {
                        DownloadProgressButton(
                            progress = if (checkState == CheckState.DownloadPaused) pausedProgress else downloadProgress,
                            isPaused = checkState == CheckState.DownloadPaused,
                            onClick = {
                                if (checkState == CheckState.DownloadPaused) {
                                    startDownload()
                                } else {
                                    downloadJob?.cancel()
                                    pausedProgress = downloadProgress
                                    checkState = CheckState.DownloadPaused
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Button(
                            onClick = {
                                when {
                                    onCheckUpdate == null -> {
                                        AppPreferences(context).lastSeenVersionCode = BuildConfig.VERSION_CODE
                                        nav.push(
                                            item = Screen.WelcomeUpdateDone,
                                            type = NavTransitionType.SwipeRight,
                                        )
                                    }
                                    checkState == CheckState.Checking -> {
                                        // 正在检查中，不做任何事
                                    }
                                    checkState == CheckState.ReadyToDownload
                                        || checkState == CheckState.DownloadPaused
                                        || checkState == CheckState.DownloadFailed -> {
                                        startDownload()
                                    }
                                    else -> {
                                        checkState = CheckState.Checking
                                        scope.launch {
                                            when (val result = onCheckUpdate!!()) {
                                                is CheckResult.HasUpdate -> {
                                                    pendingUpdateInfo = result.info
                                                    checkState = CheckState.ReadyToDownload
                                                }
                                                CheckResult.UpToDate -> {
                                                    checkState = CheckState.Idle
                                                    android.widget.Toast.makeText(context, "已是最新版本", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                                CheckResult.Failed -> {
                                                    checkState = CheckState.Idle
                                                    android.widget.Toast.makeText(context, "检查失败，请稍后重试", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 52.dp,
                            enabled = checkState != CheckState.Checking,
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Text(buttonText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressButton(
    progress: Int,
    isPaused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0, 100)
    val shape = miuixShape(16.dp)
    val primaryColor = MiuixTheme.colorScheme.primary
    val trackColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.2f)

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped / 100f)
                .fillMaxHeight()
                .background(primaryColor)
        )
        Text(
            text = if (isPaused) "已暂停 $clamped%" else "已下载 $clamped%",
            modifier = Modifier.align(Alignment.Center),
            color = Color.White,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun WelcomeUpdateDoneScreen(
    nav: NavPath<Screen>,
    repository: RuleRepository,
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val backdrop = rememberTopBarBlurBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    val scope = rememberCoroutineScope()
    val backfiller = remember(context, repository) {
        WallpaperRenderCacheBackfiller(context.applicationContext, repository)
    }

    var stage by remember { mutableStateOf(CacheUpdateStage.Ready) }
    var progress by remember { mutableStateOf(CacheBackfillProgress()) }

    fun enterHome() {
        prefs.isFirstLaunch = false
        prefs.lastSeenVersionCode = BuildConfig.VERSION_CODE
        nav.pushAndClearHistory(
            item = Screen.Home(),
            type = NavTransitionType.Zoom,
            sharedKey = WELCOME_UPDATE_DONE_BUTTON_KEY,
        )
    }

    Scaffold(
        topBar = {
            BlurredTopBar(backdrop = backdrop) {
                TopAppBar(
                    title = "软件更新",
                    largeTitle = "",
                    scrollBehavior = scrollBehavior,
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
                                .padding(top = 0.dp, bottom = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Photos,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "图片缓存更新",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(40.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MiuixTheme.colorScheme.outline.copy(alpha = 0.35f))
                            )
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            end = paddingValues.calculateEndPadding(layoutDirection),
            bottom = 0.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .layerBackdrop(backdrop),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = paddingValues.calculateTopPadding() + 12.dp,
                        bottom = paddingValues.calculateBottomPadding() + 128.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 26.dp),
                        ) {
                            Text(
                                text = "缓存状态",
                                style = MiuixTheme.textStyles.title4,
                                color = MiuixTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AnimatedContent(targetState = stage, label = "cacheUpdateStage") { currentStage ->
                                    Text(
                                        text = when (currentStage) {
                                            CacheUpdateStage.Ready -> "点击开始更新图片缓存"
                                            CacheUpdateStage.Updating -> progressText(progress)
                                            CacheUpdateStage.Completed -> "更新完毕"
                                        },
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                }

                                if (stage == CacheUpdateStage.Updating && !progress.currentRuleName.isNullOrBlank()) {
                                    Text(
                                        text = progress.currentRuleName.orEmpty(),
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    )
                                }
                            }
                        }
                    }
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
                        bottom = paddingValues.calculateBottomPadding() + 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavSharedElement(
                    key = WELCOME_UPDATE_DONE_BUTTON_KEY,
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            when (stage) {
                                CacheUpdateStage.Ready -> {
                                    stage = CacheUpdateStage.Updating
                                    scope.launch {
                                        runCatching {
                                            backfiller.backfillMissingBlurCaches { updateProgress ->
                                                progress = updateProgress
                                            }
                                        }
                                        stage = CacheUpdateStage.Completed
                                    }
                                }
                                CacheUpdateStage.Completed -> enterHome()
                                CacheUpdateStage.Updating -> Unit
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 52.dp,
                        enabled = stage != CacheUpdateStage.Updating,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(
                            text = when (stage) {
                                CacheUpdateStage.Ready -> "开始更新"
                                CacheUpdateStage.Updating -> "更新中"
                                CacheUpdateStage.Completed -> "进入首页"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
