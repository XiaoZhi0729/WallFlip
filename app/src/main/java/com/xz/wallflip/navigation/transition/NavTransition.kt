package com.xz.wallflip.navigation.transition

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope

abstract class NavTransition {
    var appearance by mutableStateOf(NavItemAppearance.WillEnter)
    
    var isPredictiveBacking by mutableStateOf(false)

    val isNotExiting by derivedStateOf {
        appearance != NavItemAppearance.Exiting && appearance != NavItemAppearance.Exited
    }

    val isExited by derivedStateOf {
        appearance == NavItemAppearance.Exited
    }

    abstract val progress: Float

    abstract val modifier: Modifier
    abstract val animationScope: CoroutineScope

    @Composable
    abstract fun Content(topProgress: Float, content: @Composable () -> Unit)

    @Composable
    abstract fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit)

    abstract suspend fun enter()
    abstract suspend fun exit()
}