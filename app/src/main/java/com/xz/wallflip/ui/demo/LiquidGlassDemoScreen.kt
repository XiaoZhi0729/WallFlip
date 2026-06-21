package com.xz.wallflip.ui.demo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberKyantLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop
import com.xz.wallflip.ui.components.liquid.FloatingLiquidBackButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LiquidGlassDemoScreen(nav: NavPath<Screen>) {
    var current by remember { mutableStateOf<LiquidDemoDestination?>(null) }
    val backdrop = rememberKyantLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = current?.title ?: "液态玻璃组件库",
                navigationIcon = {
                    Spacer(Modifier.size(50.dp))
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .kyantLayerBackdrop(backdrop)
        ) {
        AnimatedContent(
            targetState = current,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "liquid-demo-nav"
        ) { dest ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (dest == null) {
                    DemoHomeList(onNavigate = { current = it })
                } else {
                    LiquidDemoContent(dest)
                }
            }
        }
        }
    }
        FloatingLiquidBackButton(
            onClick = { if (current != null) current = null else nav.pop() },
            backdrop = backdrop,
        )
    }
}

@Composable
private fun DemoHomeList(onNavigate: (LiquidDemoDestination) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(LiquidDemoDestination.entries) { dest ->
            Text(
                text = dest.title,
                color = MiuixTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(dest) }
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            )
        }
    }
}
