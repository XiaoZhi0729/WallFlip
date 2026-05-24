package com.xz.wallflip.ui.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.xz.wallflip.BuildConfig
import com.xz.wallflip.navigation.Screen
import com.xz.wallflip.navigation.path.NavPath
import com.xz.wallflip.ui.welcome.UpdateSection
import com.xz.wallflip.ui.welcome.WelcomeUpdateScreen
import com.xz.wallflip.update.UpdateChecker

@Composable
fun ChangelogPage(nav: NavPath<Screen>) {
    var remoteSections by remember { mutableStateOf<List<UpdateSection>?>(null) }

    LaunchedEffect(Unit) {
        remoteSections = UpdateChecker.fetchChangelogSections()
    }

    WelcomeUpdateScreen(
        nav = nav,
        onCheckUpdate = { UpdateChecker.check(BuildConfig.VERSION_CODE) },
        changelogSections = remoteSections,
        isLoading = remoteSections == null,
    )
}
