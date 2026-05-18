package com.xz.wallflip.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.navigation.transition.NavTransitionType
import com.xz.wallflip.navigation.transition.zoom.ZoomNavTransitionState
import com.xz.wallflip.navigation.ui.NavDisplay
import com.xz.wallflip.ui.about.AboutPage
import com.xz.wallflip.ui.about.LicenseDetailPage
import com.xz.wallflip.ui.editor.RuleEditorScreen
import com.xz.wallflip.ui.editor.RuleEditorViewModel
import com.xz.wallflip.ui.editor.WallpaperDualCropEditor
import com.xz.wallflip.ui.editor.WallpaperDualCropViewModel
import com.xz.wallflip.ui.home.HomeScreen
import com.xz.wallflip.ui.home.HomeViewModel
import com.xz.wallflip.ui.settings.SettingsScreen
import com.xz.wallflip.navigation.ui.NavSharedElement
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.theme.MiuixTheme

sealed class Screen {
    data object Home : Screen()
    data class RuleEditor(val ruleId: Long?, val sharedKey: String? = null) : Screen()
    data class WallpaperDualCropEditor(
        val ruleId: Long?,
        val initialPage: Int,
        val sharedKey: String? = null
    ) : Screen()
    data object Settings : Screen()
    data object About : Screen()
    data object LicenseDetail : Screen()
}

@Composable
fun WallFlipNavigation(
    repository: RuleRepository,
    scheduler: WallpaperScheduler,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val homeViewModel = remember { HomeViewModel(context, repository, scheduler) }

    // 用于在新建规则时，将 RuleEditorViewModel 共享给 WallpaperDualCropEditor
    var activeDraftRuleViewModel by remember { mutableStateOf<RuleEditorViewModel?>(null) }

    // 使用 NavPath 替代 backStack
    val navPath = remember {
        NavPath<Screen>(
            animationScope = scope,
            sharedTransitionState = ZoomNavTransitionState()
        ).apply {
            // 初始页面
            push(Screen.Home, NavTransitionType.SwipeRight)
        }
    }

    // 使用 NavDisplay 渲染页面
    NavDisplay(
        path = navPath,
        modifier = modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            is Screen.Home -> HomeScreen(
                nav = navPath,
                viewModel = homeViewModel,
                repository = repository,
                scheduler = scheduler,
                floatingActionButton = {
                    Box(
                        modifier = Modifier.padding(end = 28.dp, bottom = 28.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        NavSharedElement(
                            key = "fab_add_rule",
                            cornerRadius = 35.dp,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable {
                                    navPath.push(
                                        item = Screen.RuleEditor(ruleId = null, sharedKey = "fab_add_rule"),
                                        type = NavTransitionType.Zoom,
                                        sharedKey = "fab_add_rule"
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = MiuixTheme.colorScheme.primary,
                                        shape = CircleShape
                                    ),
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
                if (screen.ruleId == null) {
                    activeDraftRuleViewModel = viewModel
                }
                RuleEditorScreen(
                    screen = screen,
                    nav = navPath,
                    viewModel = viewModel
                )
            }

            is Screen.WallpaperDualCropEditor -> {
                val viewModel = if (screen.ruleId != null) {
                    remember(screen.ruleId) {
                        WallpaperDualCropViewModel(repository, screen.ruleId)
                    }
                } else {
                    val draft = activeDraftRuleViewModel
                    remember(draft) {
                        if (draft != null) {
                            WallpaperDualCropViewModel(draft)
                        } else {
                            // 理论上不应发生，但为了安全起见
                            null
                        }
                    }
                }

                if (viewModel != null) {
                    WallpaperDualCropEditor(
                        nav = navPath,
                        viewModel = viewModel,
                        initialPage = screen.initialPage
                    )
                }
            }

            is Screen.Settings -> SettingsScreen(
                nav = navPath
            )

            is Screen.About -> AboutPage(
                nav = navPath,
                padding = PaddingValues()
            )

            is Screen.LicenseDetail -> LicenseDetailPage(
                nav = navPath
            )
        }
    }
}
