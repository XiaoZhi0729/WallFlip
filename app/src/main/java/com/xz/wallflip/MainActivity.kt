package com.xz.wallflip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.xz.wallflip.navigation.WallFlipNavigation
import com.xz.wallflip.ui.theme.WallFlipTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as WallFlipApp

        setContent {
            WallFlipTheme {
                WallFlipNavigation(
                    repository = app.repository,
                    scheduler = app.scheduler
                )
            }
        }
    }
}
