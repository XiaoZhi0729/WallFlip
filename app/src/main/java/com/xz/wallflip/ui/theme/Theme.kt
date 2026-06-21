package com.xz.wallflip.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme

// ─── HyperOS 生命感美学 · 核心色彩阶梯 ───

// MIUIX 蓝 — 核心交互色
val HyperBlue = Color(0xFF3482FF)
val HyperBlueDark = Color(0xFF277AF7)

// 浅色模式 — 灰白阶梯背景
val BackgroundLight = Color(0xFFEEF0F2)
val SurfaceVariantLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFFFFFFF)
val SecondaryVariantLight = Color(0xFFF8F8F8)
val OnBackgroundLight = Color(0xFF1A1A1A)
val OnSurfaceVariantLight = Color(0xFF8A8A8A)
val OnSurfaceActionsLight = Color(0xFF6B6B6B)
val DimLight = Color(0x4D000000)
val ErrorLight = Color(0xFFE53935)

// 深色模式 — 纯黑阶梯
val BackgroundDark = Color(0xFF000000)
val SurfaceVariantDark = Color(0xFF1B1C1D)
val SurfaceContainerDark = Color(0xFF1B1C1D)
val SecondaryVariantDark = Color(0xFF1B1C1D)
val OnBackgroundDark = Color(0xFFE8E8E8)
val OnSurfaceVariantDark = Color(0xFF8A8A8A)
val OnSurfaceActionsDark = Color(0xFF9E9E9E)
val DimDark = Color(0x80000000)
val ErrorDark = Color(0xFFEF5350)

@Composable
fun WallFlipTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) {
        MiuixTheme.colorScheme.copy(
            background = BackgroundDark,
            onBackground = OnBackgroundDark,
            onBackgroundVariant = OnSurfaceVariantDark,
            surface = SurfaceContainerDark,
            onSurface = OnBackgroundDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceSecondary = OnSurfaceVariantDark,
            surfaceContainer = SurfaceContainerDark,
            onSurfaceContainer = OnBackgroundDark,
            onSurfaceContainerVariant = OnSurfaceVariantDark,
            surfaceContainerHigh = Color(0xFF1C1C1E),
            onSurfaceContainerHigh = OnBackgroundDark,
            surfaceContainerHighest = Color(0xFF2C2C2E),
            onSurfaceContainerHighest = OnBackgroundDark,
            onSurfaceVariantSummary = OnSurfaceVariantDark,
            onSurfaceVariantActions = OnSurfaceActionsDark,
            disabledOnSurface = Color(0xFF555555),
            secondaryVariant = SecondaryVariantDark,
            onSecondaryVariant = OnBackgroundDark,
            disabledSecondaryVariant = Color(0xFF1B1C1D),
            disabledOnSecondaryVariant = Color(0xFF555555),
            secondaryContainer = SurfaceVariantDark,
            onSecondaryContainer = OnBackgroundDark,
            secondaryContainerVariant = Color(0xFF1B1C1D),
            onSecondaryContainerVariant = OnSurfaceVariantDark,
            primary = HyperBlue,
            onPrimary = Color.White,
            disabledPrimary = Color(0xFF253E64),
            disabledOnPrimary = Color(0xFF677993),
            disabledPrimaryButton = Color(0xFF253E64),
            disabledOnPrimaryButton = Color(0xFF677893),
            primaryContainer = Color(0xFF338FE4),
            onPrimaryContainer = Color.White,
            secondary = Color(0xFF505050),
            onSecondary = Color.White,
            disabledSecondary = Color(0xFF3F3F3F),
            disabledOnSecondary = Color(0xFF797979),
            error = ErrorDark,
            onError = Color.Black,
            errorContainer = Color(0xFF4A1C1C),
            onErrorContainer = ErrorDark,
            tertiaryContainer = Color(0xFF1B1C1D),
            onTertiaryContainer = OnSurfaceVariantDark,
            tertiaryContainerVariant = Color(0xFF1B1C1D),
            outline = Color(0xFF2C2C2E),
            dividerLine = Color(0xFF1C1C1E),
            windowDimming = DimDark,
            sliderKeyPoint = HyperBlue,
            sliderKeyPointForeground = Color.White,
            sliderBackground = Color(0xFF1B1C1D)
        )
    } else {
        MiuixTheme.colorScheme.copy(
            background = BackgroundLight,
            onBackground = OnBackgroundLight,
            onBackgroundVariant = OnSurfaceVariantLight,
            surface = SurfaceContainerLight,
            onSurface = OnBackgroundLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceSecondary = OnSurfaceVariantLight,
            surfaceContainer = SurfaceContainerLight,
            onSurfaceContainer = OnBackgroundLight,
            onSurfaceContainerVariant = OnSurfaceVariantLight,
            surfaceContainerHigh = Color(0xFFF5F5F5),
            onSurfaceContainerHigh = OnBackgroundLight,
            surfaceContainerHighest = Color(0xFFEEEEEE),
            onSurfaceContainerHighest = OnBackgroundLight,
            onSurfaceVariantSummary = OnSurfaceVariantLight,
            onSurfaceVariantActions = OnSurfaceActionsLight,
            disabledOnSurface = Color(0xFFBBBBBB),
            secondaryVariant = SecondaryVariantLight,
            onSecondaryVariant = OnBackgroundLight,
            disabledSecondaryVariant = Color(0xFFE8E8E8),
            disabledOnSecondaryVariant = Color(0xFFBBBBBB),
            secondaryContainer = SurfaceVariantLight,
            onSecondaryContainer = OnBackgroundLight,
            secondaryContainerVariant = Color(0xFFEDEDED),
            onSecondaryContainerVariant = OnSurfaceVariantLight,
            primary = HyperBlueDark,
            onPrimary = Color.White,
            disabledPrimary = Color(0xFFB3D4FF),
            disabledOnPrimary = Color(0xFFE0EEFF),
            disabledPrimaryButton = Color(0xFFB3D4FF),
            disabledOnPrimaryButton = Color(0xFFE0EEFF),
            primaryContainer = Color(0xFFE8F2FF),
            onPrimaryContainer = Color(0xFF0D47A1),
            secondary = Color(0xFFE8E8E8),
            onSecondary = Color.White,
            disabledSecondary = Color(0xFFF0F0F0),
            disabledOnSecondary = Color(0xFFFCFCFC),
            error = ErrorLight,
            onError = Color.White,
            errorContainer = Color(0xFFFFEBEE),
            onErrorContainer = ErrorLight,
            tertiaryContainer = Color(0xFFF5F5F5),
            onTertiaryContainer = OnSurfaceVariantLight,
            tertiaryContainerVariant = Color(0xFFF0F0F0),
            outline = Color(0xFFDDDDDD),
            dividerLine = Color(0xFFE8E8E8),
            windowDimming = DimLight,
            sliderKeyPoint = HyperBlueDark,
            sliderKeyPointForeground = Color.White,
            sliderBackground = Color(0xFFE8E8E8)
        )
    }

    MiuixTheme(colors = colors) {
        content()
    }
}
