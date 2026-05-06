package com.xz.wallflip.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.NavDisplayTransitionEffects
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.ui.about.AboutPage
import com.xz.wallflip.ui.about.LicenseDetailPage
import com.xz.wallflip.ui.editor.RuleEditorScreen
import com.xz.wallflip.ui.editor.RuleEditorViewModel
import com.xz.wallflip.ui.editor.WallpaperDualCropEditor
import com.xz.wallflip.ui.editor.WallpaperDualCropViewModel
import com.xz.wallflip.ui.home.HomeScreen
import com.xz.wallflip.ui.home.HomeViewModel
import com.xz.wallflip.ui.settings.SettingsScreen

/** FAB 在屏幕根坐标中的中心位置和半径（像素） */
data class FabBounds(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float
) {
    val radius: Float get() = minOf(width, height) / 2f
}

/** 包一层避免 Long? 和「没有 overlay」的 null 混淆 */
@JvmInline
value class RuleIdBox(val ruleId: Long?)

sealed class Screen {
    data object Home : Screen()
    data class RuleEditor(val ruleId: Long?) : Screen()
    data class WallpaperDualCropEditor(
        val ruleId: Long,
        val initialPage: Int
    ) : Screen()
    data object Settings : Screen()
    data object About : Screen()
    data object LicenseDetail : Screen()
}

@Composable
fun WallFlipNavigation(
    backStack: MutableList<Screen>,
    repository: RuleRepository,
    scheduler: WallpaperScheduler,
    modifier: Modifier = Modifier
) {
    val homeViewModel = remember { HomeViewModel(repository, scheduler) }

    // ── Overlay 状态（仅 FAB 新建路径使用）──────────────────────────
    var showOverlay by remember { mutableStateOf(false) }
    var overlayBounds by remember { mutableStateOf<FabBounds?>(null) }
    var overlayRuleId by remember { mutableStateOf<RuleIdBox?>(null) }
    var overlayProgress by remember { mutableStateOf(0f) }
    var overlayWallpaperPage by remember { mutableStateOf<Int?>(null) }
    var overlayWallpaperSession by remember { mutableStateOf(0) }

    val entryProvider = entryProvider<Screen> {
        entry(Screen.Home) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToEditor = { ruleId, fabBounds ->
                    if (fabBounds != null) {
                        // FAB 路径 → ZoomRevealOverlay，backStack 不动
                        overlayBounds = fabBounds
                        overlayRuleId = RuleIdBox(ruleId)
                        overlayProgress = 0f
                        overlayWallpaperPage = null
                        overlayWallpaperSession = 0
                        showOverlay = true
                    } else {
                        // 卡片路径 → 正常 NavDisplay 侧滑
                        backStack.add(Screen.RuleEditor(ruleId))
                    }
                },
                onNavigateToSettings = {
                    backStack.add(Screen.Settings)
                }
            )
        }

        // 卡片点击（编辑已有规则）走这里，FAB 新建不走这里
        entry<Screen.RuleEditor> { screen ->
            val viewModel = remember(screen.ruleId) {
                RuleEditorViewModel(repository, scheduler, screen.ruleId)
            }
            RuleEditorScreen(
                viewModel = viewModel,
                onNavigateToWallpaperEditor = { initialPage ->
                    screen.ruleId?.let { ruleId ->
                        backStack.add(Screen.WallpaperDualCropEditor(ruleId, initialPage))
                    }
                },
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeLast()
                }
            )
        }

        entry<Screen.WallpaperDualCropEditor> { screen ->
            val viewModel = remember(screen.ruleId) {
                WallpaperDualCropViewModel(repository, screen.ruleId)
            }
            WallpaperDualCropEditor(
                viewModel = viewModel,
                initialPage = screen.initialPage,
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeLast()
                }
            )
        }

        entry(Screen.Settings) {
            SettingsScreen(
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeLast()
                },
                onNavigateToAbout = {
                    backStack.add(Screen.About)
                }
            )
        }

        entry(Screen.About) {
            AboutPage(
                padding = PaddingValues(),
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeLast()
                },
                onNavigateToLicense = {
                    backStack.add(Screen.LicenseDetail)
                }
            )
        }

        entry(Screen.LicenseDetail) {
            LicenseDetailPage(
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeLast()
                }
            )
        }
    }

    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryProvider = entryProvider
    )

    val dimAlpha = (overlayProgress * 0.42f).coerceIn(0f, 0.42f)
    val blurRadius = (overlayProgress * 18f).dp

    Box(modifier = modifier.fillMaxSize()) {
        // NavDisplay 在底层，负责普通页面切换
        NavDisplay(
            entries = entries,
            modifier = Modifier
                .fillMaxSize()
                .blur(blurRadius),
            transitionEffects = NavDisplayTransitionEffects(
                enableCornerClip = true,
                dimAmount = 0.5f,
                blockInputDuringTransition = true,
                popDirectionFollowsSwipeEdge = false
            ),
            onBack = {
                if (backStack.size > 1) backStack.removeLast()
            }
        )

        // ZoomRevealOverlay 叠在最上层，仅 FAB 路径激活
        // overlay 期间 backStack 不变（仍是 Home），NavDisplay 不播任何动画
        if (showOverlay) {
            val bounds = overlayBounds
            val idBox = overlayRuleId
            if (bounds != null && idBox != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = dimAlpha
                        }
                        .background(Color.Black)
                )
                ZoomRevealOverlay(
                    fabBounds = bounds,
                    onProgressChanged = { overlayProgress = it },
                    onDismissed = {
                        showOverlay = false
                        overlayBounds = null
                        overlayRuleId = null
                        overlayProgress = 0f
                        overlayWallpaperPage = null
                    }
                ) { requestClose ->
                    val viewModel = remember(idBox.ruleId) {
                        RuleEditorViewModel(repository, scheduler, idBox.ruleId)
                    }
                    val wallpaperPage = overlayWallpaperPage
                    if (wallpaperPage == null) {
                        RuleEditorScreen(
                            viewModel = viewModel,
                            onNavigateToWallpaperEditor = { initialPage ->
                                overlayWallpaperSession += 1
                                overlayWallpaperPage = initialPage
                            },
                            onNavigateBack = requestClose
                        )
                    } else {
                        BackHandler {
                            overlayWallpaperPage = null
                        }
                        val wallpaperViewModel = remember(viewModel, overlayWallpaperSession) {
                            WallpaperDualCropViewModel(viewModel)
                        }
                        WallpaperDualCropEditor(
                            viewModel = wallpaperViewModel,
                            initialPage = wallpaperPage,
                            onNavigateBack = {
                                overlayWallpaperPage = null
                            }
                        )
                    }
                }
            }
        }
    }
}
