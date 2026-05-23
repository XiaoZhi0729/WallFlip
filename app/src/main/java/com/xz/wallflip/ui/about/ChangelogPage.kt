package com.xz.wallflip.ui.about

import androidx.compose.runtime.Composable
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.welcome.WelcomeUpdateScreen
import com.xz.wallflip.update.UpdateChecker

@Composable
fun ChangelogPage(nav: NavPath<Screen>) {
    WelcomeUpdateScreen(
        nav = nav,
        onCheckUpdate = { UpdateChecker.check(BuildConfig.VERSION_CODE) }
    )
}
