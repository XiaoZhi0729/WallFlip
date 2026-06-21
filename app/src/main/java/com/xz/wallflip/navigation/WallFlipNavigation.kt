package com.xz.wallflip.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.xz.wallflip.data.preferences.AppPreferences
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransitionState
import com.xz.wallflip.navigation.ui.NavDisplay
import com.xz.wallflip.navigation.ui.NavSharedElement
import com.xz.wallflip.ui.about.AboutPage
import com.xz.wallflip.ui.about.LicenseDetailPage
import com.xz.wallflip.ui.editor.RuleEditorScreen
import com.xz.wallflip.ui.editor.RuleEditorViewModel
import com.xz.wallflip.ui.editor.WallpaperDualCropEditor
import com.xz.wallflip.ui.editor.WallpaperDualCropViewModel
import com.xz.wallflip.ui.home.HomeScreen
import com.xz.wallflip.ui.home.HomeViewModel
import com.xz.wallflip.ui.settings.SettingsScreen
import com.xz.wallflip.ui.welcome.WelcomeDoneScreen
import com.xz.wallflip.ui.welcome.WelcomeScreen
import com.xz.wallflip.ui.welcome.WelcomeUpdateDoneScreen
import com.xz.wallflip.ui.welcome.WelcomeUpdateScreen
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.shapes.SmoothRoundedCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

sealed class Screen {
    data object WelcomeIntro : Screen()
    data object WelcomeSetup : Screen()
    data object WelcomeDone : Screen()
    data object WelcomeUpdate : Screen()
    data object WelcomeUpdateDone : Screen()
    data class Home(val playWelcomeEntryAnimation: Boolean = false) : Screen()
    data class RuleEditor(val ruleId: Long?, val sharedKey: String? = null) : Screen()
    data class WallpaperDualCropEditor(
        val ruleId: Long?,
        val initialMode: WallpaperMode,
        val initialPage: Int,
        val sharedKey: String? = null
    ) : Screen()
    data object Settings : Screen()
    data object About : Screen()
    data object LicenseDetail : Screen()
    data object Changelog : Screen()
    data object LiquidGlassDemo : Screen()
}

@Composable
fun WallFlipNavigation(
    repository: RuleRepository,
    scheduler: WallpaperScheduler,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { AppPreferences(context) }
    val homeViewModel = remember { HomeViewModel(context, repository, scheduler) }

    var activeDraftRuleViewModel by remember { mutableStateOf<RuleEditorViewModel?>(null) }

    val navPath = remember {
        NavPath<Screen>(
            animationScope = scope,
            sharedTransitionState = ZoomNavTransitionState()
        ).apply {
            val initialScreen = when {
                prefs.isFirstLaunch -> Screen.WelcomeIntro
                else -> Screen.Home()
            }
            push(
                item = initialScreen,
                type = NavTransitionType.SwipeRight
            )
        }
    }

    NavDisplay(
        path = navPath,
        modifier = modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            is Screen.WelcomeIntro -> WelcomeScreen(
                nav = navPath,
                isSetup = false
            )

            is Screen.WelcomeSetup -> WelcomeScreen(
                nav = navPath,
                isSetup = true
            )

            is Screen.WelcomeDone -> WelcomeDoneScreen(
                nav = navPath
            )

            is Screen.WelcomeUpdate -> WelcomeUpdateScreen(
                nav = navPath
            )

            is Screen.WelcomeUpdateDone -> WelcomeUpdateDoneScreen(
                nav = navPath,
                repository = repository
            )

            is Screen.Home -> HomeScreen(
                nav = navPath,
                viewModel = homeViewModel,
                repository = repository,
                scheduler = scheduler,
                playWelcomeEntryAnimation = screen.playWelcomeEntryAnimation,
                floatingActionButton = {
                    val developerModeEnabled by homeViewModel.developerModeEnabled.collectAsState()
                    Column(
                        modifier = Modifier.padding(end = 28.dp, bottom = 28.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (developerModeEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = MiuixTheme.colorScheme.secondaryContainer,
                                        shape = SmoothRoundedCornerShape(20.dp)
                                    )
                                    .clickable {
                                        navPath.push(
                                            item = Screen.LiquidGlassDemo,
                                            type = NavTransitionType.SwipeRight
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "G",
                                    color = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = MiuixTheme.colorScheme.secondaryContainer,
                                        shape = SmoothRoundedCornerShape(20.dp)
                                    )
                                    .clickable { homeViewModel.addDebugRules() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "D",
                                    color = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = MiuixTheme.colorScheme.secondaryContainer,
                                        shape = SmoothRoundedCornerShape(20.dp)
                                    )
                                    .clickable { homeViewModel.deleteDebugRules() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "C",
                                    color = MiuixTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        NavSharedElement(
                            key = "fab_add_rule",
                            cornerRadius = 28.dp,
                            modifier = Modifier
                                .size(56.dp)
                                .graphicsLayer { }
                                .fabShadow(
                                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    borderRadius = 28.dp,
                                    blurRadius = 20.dp,
                                    offsetY = 8.dp
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = MiuixTheme.colorScheme.primary,
                                        shape = SmoothRoundedCornerShape(28.dp)
                                    )
                                    .clickable {
                                        navPath.push(
                                            item = Screen.RuleEditor(ruleId = null, sharedKey = "fab_add_rule"),
                                            type = NavTransitionType.Zoom,
                                            sharedKey = "fab_add_rule"
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Add,
                                    contentDescription = "新建规则",
                                    tint = MiuixTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            )

            is Screen.RuleEditor -> {
                val viewModel = remember(screen.ruleId) {
                    RuleEditorViewModel(repository, scheduler, screen.ruleId)
                }
                activeDraftRuleViewModel = viewModel
                RuleEditorScreen(
                    nav = navPath,
                    viewModel = viewModel
                )
            }

            is Screen.WallpaperDualCropEditor -> {
                val editorVm = activeDraftRuleViewModel?.takeIf { it.ruleId == screen.ruleId }
                val dayVm: WallpaperDualCropViewModel? = if (screen.ruleId != null) {
                    remember(screen.ruleId, editorVm) {
                        WallpaperDualCropViewModel(repository, scheduler, screen.ruleId, WallpaperMode.DAY, editorVm)
                    }
                } else {
                    val draft = activeDraftRuleViewModel
                    remember(draft) {
                        draft?.let { WallpaperDualCropViewModel(it, WallpaperMode.DAY) }
                    }
                }
                val nightVm: WallpaperDualCropViewModel? = if (screen.ruleId != null) {
                    remember(screen.ruleId, editorVm) {
                        WallpaperDualCropViewModel(repository, scheduler, screen.ruleId, WallpaperMode.NIGHT, editorVm)
                    }
                } else {
                    val draft = activeDraftRuleViewModel
                    remember(draft) {
                        draft?.let { WallpaperDualCropViewModel(it, WallpaperMode.NIGHT) }
                    }
                }
                if (dayVm != null && nightVm != null) {
                    WallpaperDualCropEditor(
                        nav = navPath,
                        dayViewModel = dayVm,
                        nightViewModel = nightVm,
                        initialMode = screen.initialMode,
                        initialPage = screen.initialPage,
                        ruleId = screen.ruleId,
                        sharedKey = screen.sharedKey
                    )
                }
            }

            is Screen.Settings -> SettingsScreen(
                nav = navPath,
                onDeveloperModeChanged = { homeViewModel.refreshDeveloperMode() }
            )

            is Screen.About -> AboutPage(
                nav = navPath,
                padding = PaddingValues()
            )

            is Screen.LicenseDetail -> LicenseDetailPage(
                nav = navPath
            )

            is Screen.Changelog -> com.xz.wallflip.ui.about.ChangelogPage(
                nav = navPath
            )

            is Screen.LiquidGlassDemo -> com.xz.wallflip.ui.demo.LiquidGlassDemoScreen(
                nav = navPath
            )
        }
    }
}

private fun Modifier.fabShadow(
    color: Color,
    borderRadius: Dp = 28.dp,
    blurRadius: Dp = 16.dp,
    offsetY: Dp = 6.dp,
    spread: Dp = 0.dp
) = this.drawBehind {
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = android.graphics.Color.TRANSPARENT
            setShadowLayer(
                blurRadius.toPx(),
                0f,
                offsetY.toPx(),
                color.toArgb()
            )
        }
        canvas.nativeCanvas.drawRoundRect(
            spread.toPx(),
            spread.toPx(),
            size.width - spread.toPx(),
            size.height - spread.toPx(),
            borderRadius.toPx(),
            borderRadius.toPx(),
            paint
        )
    }
}
