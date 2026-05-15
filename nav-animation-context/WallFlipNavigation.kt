package com.xz.wallflip.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import com.xz.wallflip.ui.home.HomeScreen
import com.xz.wallflip.ui.home.HomeViewModel
import com.xz.wallflip.ui.settings.SettingsScreen

sealed class Screen {
    data object Home : Screen()
    data class RuleEditor(val ruleId: Long?) : Screen()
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
    // ViewModel 实例缓存，避免每次导航切换时重建导致 Room Flow 重新收集
    val homeViewModel = remember { HomeViewModel(repository, scheduler) }

    val entryProvider = entryProvider<Screen> {
        entry(Screen.Home) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToEditor = { ruleId ->
                    backStack.add(Screen.RuleEditor(ruleId))
                },
                onNavigateToSettings = {
                    backStack.add(Screen.Settings)
                }
            )
        }

        entry<Screen.RuleEditor> { screen ->
            val viewModel = remember(screen.ruleId) {
                RuleEditorViewModel(repository, scheduler, screen.ruleId)
            }
            RuleEditorScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStack.size > 1) {
                        backStack.removeLast()
                    }
                }
            )
        }

        entry(Screen.Settings) {
            SettingsScreen(
                onNavigateBack = {
                    if (backStack.size > 1) {
                        backStack.removeLast()
                    }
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
                    if (backStack.size > 1) {
                        backStack.removeLast()
                    }
                },
                onNavigateToLicense = {
                    backStack.add(Screen.LicenseDetail)
                }
            )
        }

        entry(Screen.LicenseDetail) {
            LicenseDetailPage(
                onNavigateBack = {
                    if (backStack.size > 1) {
                        backStack.removeLast()
                    }
                }
            )
        }
    }

    val entries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryProvider = entryProvider
    )

    NavDisplay(
        entries = entries,
        modifier = modifier,
        transitionEffects = NavDisplayTransitionEffects(
            enableCornerClip = true,
            dimAmount = 0.5f,
            blockInputDuringTransition = true,
            popDirectionFollowsSwipeEdge = false
        ),
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLast()
            }
        }
    )
}
