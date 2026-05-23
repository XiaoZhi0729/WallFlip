package com.xz.wallflip.navigation.transition

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope

class NoOpNavTransition(
    private val onPop: () -> Unit,
    override val animationScope: CoroutineScope,
) : NavTransition() {
    override val progress: Float = 0f
    override val modifier: Modifier = Modifier

    @Composable
    override fun Content(topProgress: Float, content: @Composable () -> Unit) {
        content()
    }

    @Composable
    override fun BackgroundContent(topProgress: Float, content: @Composable () -> Unit) {
        content()
    }

    override suspend fun enter() {
        appearance = NavItemAppearance.Entered
    }

    override suspend fun exit() {
        appearance = NavItemAppearance.Exited
        onPop()
    }
}
