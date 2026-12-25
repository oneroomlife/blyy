package com.azurlane.blyy.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.TextStyles as MiuixTextStyles

private val CommandCenterDarkScheme = darkColorScheme(
    primary = AppColors.PrimaryDark,
    onPrimary = AppColors.OnPrimaryDark,
    primaryContainer = AppColors.PrimaryContainerDark,
    onPrimaryContainer = AppColors.OnPrimaryContainerDark,
    secondary = AppColors.SecondaryDark,
    onSecondary = AppColors.OnSecondaryDark,
    secondaryContainer = AppColors.SecondaryContainerDark,
    onSecondaryContainer = AppColors.OnSecondaryContainerDark,
    tertiary = AppColors.TertiaryDark,
    onTertiary = AppColors.OnTertiaryDark,
    tertiaryContainer = AppColors.TertiaryContainerDark,
    onTertiaryContainer = AppColors.OnTertiaryContainerDark,
    background = AppColors.BackgroundDark,
    onBackground = AppColors.OnBackgroundDark,
    surface = AppColors.SurfaceDark,
    onSurface = AppColors.OnSurfaceDark,
    surfaceVariant = AppColors.SurfaceVariantDark,
    onSurfaceVariant = AppColors.OnSurfaceVariantDark,
    surfaceContainerLowest = AppColors.SurfaceContainerLowestDark,
    surfaceContainerLow = AppColors.SurfaceContainerLowDark,
    surfaceContainer = AppColors.SurfaceContainerDark,
    surfaceContainerHigh = AppColors.SurfaceContainerHighDark,
    surfaceContainerHighest = AppColors.SurfaceContainerHighestDark,
    error = AppColors.SemanticDark.Error,
    onError = Color(0xFF1A0000),
    errorContainer = AppColors.SemanticDark.ErrorContainer,
    onErrorContainer = AppColors.SemanticDark.Error,
    outline = AppColors.Border.MediumDark,
    outlineVariant = AppColors.Border.LightDark
)

private val CommandCenterLightScheme = lightColorScheme(
    primary = AppColors.PrimaryLight,
    onPrimary = AppColors.OnPrimaryLight,
    primaryContainer = AppColors.PrimaryContainerLight,
    onPrimaryContainer = AppColors.OnPrimaryContainerLight,
    secondary = AppColors.SecondaryLight,
    onSecondary = AppColors.OnSecondaryLight,
    secondaryContainer = AppColors.SecondaryContainerLight,
    onSecondaryContainer = AppColors.OnSecondaryContainerLight,
    tertiary = AppColors.TertiaryLight,
    onTertiary = AppColors.OnTertiaryLight,
    tertiaryContainer = AppColors.TertiaryContainerLight,
    onTertiaryContainer = AppColors.OnTertiaryContainerLight,
    background = AppColors.BackgroundLight,
    onBackground = AppColors.OnBackgroundLight,
    surface = AppColors.SurfaceLight,
    onSurface = AppColors.OnSurfaceLight,
    surfaceVariant = AppColors.SurfaceVariantLight,
    onSurfaceVariant = AppColors.OnSurfaceVariantLight,
    surfaceContainerLowest = AppColors.SurfaceContainerLightestLight,
    surfaceContainerLow = AppColors.SurfaceContainerLightLight,
    surfaceContainer = AppColors.SurfaceContainerLight,
    surfaceContainerHigh = AppColors.SurfaceContainerHighLight,
    surfaceContainerHighest = AppColors.SurfaceContainerHighestLight,
    error = AppColors.SemanticLight.Error,
    onError = Color.White,
    errorContainer = AppColors.SemanticLight.ErrorContainer,
    onErrorContainer = AppColors.SemanticLight.Error,
    outline = AppColors.Border.MediumLight,
    outlineVariant = AppColors.Border.LightLight
)

private val ClassicDarkScheme = darkColorScheme(
    primary = ClassicColors.PrimaryDark,
    onPrimary = ClassicColors.OnPrimaryDark,
    primaryContainer = ClassicColors.PrimaryContainerDark,
    onPrimaryContainer = ClassicColors.OnPrimaryContainerDark,
    secondary = ClassicColors.SecondaryDark,
    onSecondary = ClassicColors.OnSecondaryDark,
    secondaryContainer = ClassicColors.SecondaryContainerDark,
    onSecondaryContainer = ClassicColors.OnSecondaryContainerDark,
    tertiary = ClassicColors.TertiaryDark,
    onTertiary = ClassicColors.OnTertiaryDark,
    tertiaryContainer = ClassicColors.TertiaryContainerDark,
    onTertiaryContainer = ClassicColors.OnTertiaryContainerDark,
    background = ClassicColors.BackgroundDark,
    onBackground = ClassicColors.OnBackgroundDark,
    surface = ClassicColors.SurfaceDark,
    onSurface = ClassicColors.OnSurfaceDark,
    surfaceVariant = ClassicColors.SurfaceVariantDark,
    onSurfaceVariant = ClassicColors.OnSurfaceVariantDark,
    surfaceContainerLowest = ClassicColors.SurfaceContainerLowestDark,
    surfaceContainerLow = ClassicColors.SurfaceContainerLowDark,
    surfaceContainer = ClassicColors.SurfaceContainerDark,
    surfaceContainerHigh = ClassicColors.SurfaceContainerHighDark,
    surfaceContainerHighest = ClassicColors.SurfaceContainerHighestDark,
    error = AppColors.SemanticDark.Error,
    onError = Color(0xFF1A0000),
    errorContainer = AppColors.SemanticDark.ErrorContainer,
    onErrorContainer = AppColors.SemanticDark.Error,
    outline = AppColors.Border.MediumDark,
    outlineVariant = AppColors.Border.LightDark
)

private val ClassicLightScheme = lightColorScheme(
    primary = ClassicColors.PrimaryLight,
    onPrimary = ClassicColors.OnPrimaryLight,
    primaryContainer = ClassicColors.PrimaryContainerLight,
    onPrimaryContainer = ClassicColors.OnPrimaryContainerLight,
    secondary = ClassicColors.SecondaryLight,
    onSecondary = ClassicColors.OnSecondaryLight,
    secondaryContainer = ClassicColors.SecondaryContainerLight,
    onSecondaryContainer = ClassicColors.OnSecondaryContainerLight,
    tertiary = ClassicColors.TertiaryLight,
    onTertiary = ClassicColors.OnTertiaryLight,
    tertiaryContainer = ClassicColors.TertiaryContainerLight,
    onTertiaryContainer = ClassicColors.OnTertiaryContainerLight,
    background = ClassicColors.BackgroundLight,
    onBackground = ClassicColors.OnBackgroundLight,
    surface = ClassicColors.SurfaceLight,
    onSurface = ClassicColors.OnSurfaceLight,
    surfaceVariant = ClassicColors.SurfaceVariantLight,
    onSurfaceVariant = ClassicColors.OnSurfaceVariantLight,
    surfaceContainerLowest = ClassicColors.SurfaceContainerLowestLight,
    surfaceContainerLow = ClassicColors.SurfaceContainerLowLight,
    surfaceContainer = ClassicColors.SurfaceContainerLight,
    surfaceContainerHigh = ClassicColors.SurfaceContainerHighLight,
    surfaceContainerHighest = ClassicColors.SurfaceContainerHighestLight,
    error = AppColors.SemanticLight.Error,
    onError = Color.White,
    errorContainer = AppColors.SemanticLight.ErrorContainer,
    onErrorContainer = AppColors.SemanticLight.Error,
    outline = AppColors.Border.MediumLight,
    outlineVariant = AppColors.Border.LightLight
)

/** 品牌静态配色 — 双风格各自独立 */
private fun brandScheme(uiStyle: UiStyle, darkTheme: Boolean): ColorScheme = when {
    uiStyle == UiStyle.CLASSIC && darkTheme -> ClassicDarkScheme
    uiStyle == UiStyle.CLASSIC -> ClassicLightScheme
    darkTheme -> CommandCenterDarkScheme
    else -> CommandCenterLightScheme
}

/**
 * Material You 动态色 + 品牌主色锁定。
 * 动态色负责 surface/background 阶梯；primary/secondary 保留品牌识别。
 */
@Composable
private fun resolveColorScheme(
    uiStyle: UiStyle,
    darkTheme: Boolean,
    dynamicColor: Boolean
): ColorScheme {
    val brand = brandScheme(uiStyle, darkTheme)
    if (!dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return brand
    }
    val context = LocalContext.current
    val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return dynamic.copy(
        primary = brand.primary,
        onPrimary = brand.onPrimary,
        primaryContainer = brand.primaryContainer,
        onPrimaryContainer = brand.onPrimaryContainer,
        secondary = brand.secondary,
        onSecondary = brand.onSecondary,
        secondaryContainer = brand.secondaryContainer,
        onSecondaryContainer = brand.onSecondaryContainer,
        tertiary = brand.tertiary,
        onTertiary = brand.onTertiary,
        tertiaryContainer = brand.tertiaryContainer,
        onTertiaryContainer = brand.onTertiaryContainer,
        error = brand.error,
        onError = brand.onError,
        errorContainer = brand.errorContainer,
        onErrorContainer = brand.onErrorContainer
    )
}

@Composable
fun BlyyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    uiStyle: UiStyle = UiStyle.COMMAND_CENTER,
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    content: @Composable () -> Unit
) {
    val colorScheme = resolveColorScheme(uiStyle, darkTheme, dynamicColor)
    val typography = if (uiStyle.isCommandCenter()) CommandCenterTypography else ClassicTypography
    val isWatch = isWatchScreen()
    val semantics = semanticColors(darkTheme)

    if (uiStyle == UiStyle.MIUIX) {
        // Miuix 0.9.0：controller 的属性在构造后更新不会触发重新生成 Monet 配色，
        // 因此按（深浅色、是否动态取色）重建；Monet 使用系统壁纸（keyColor=null），
        // API 31 以下没有系统动态色，退回官方静态 light/dark 方案。
        val useMonet = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val controller = remember(darkTheme, useMonet) {
            val mode = when {
                useMonet && darkTheme -> ColorSchemeMode.MonetDark
                useMonet -> ColorSchemeMode.MonetLight
                darkTheme -> ColorSchemeMode.Dark
                else -> ColorSchemeMode.Light
            }
            ThemeController(colorSchemeMode = mode, isDark = darkTheme)
        }
        MiuixTheme(controller = controller) {
            val colors = MiuixTheme.colorScheme
            val mScheme = if (darkTheme) darkColorScheme(
                primary = colors.primary, onPrimary = colors.onPrimary,
                primaryContainer = colors.primaryContainer, onPrimaryContainer = colors.onPrimaryContainer,
                secondary = colors.secondaryContainer, onSecondary = colors.onSecondaryContainer,
                secondaryContainer = colors.secondaryContainer, onSecondaryContainer = colors.onSecondaryContainer,
                tertiary = colors.onTertiaryContainer, onTertiary = colors.onTertiaryContainer,
                tertiaryContainer = colors.tertiaryContainer, onTertiaryContainer = colors.onTertiaryContainer,
                background = colors.background, onBackground = colors.onBackground,
                surface = colors.surface, onSurface = colors.onSurface,
                surfaceVariant = colors.surfaceContainer, onSurfaceVariant = colors.onSurfaceVariantSummary,
                surfaceContainerLowest = colors.surface, surfaceContainerLow = colors.surfaceContainer,
                surfaceContainer = colors.surfaceContainer, surfaceContainerHigh = colors.surfaceContainerHigh,
                surfaceContainerHighest = colors.surfaceContainerHighest,
                surfaceBright = colors.surface, surfaceDim = colors.surfaceContainerHigh,
                outline = colors.outline, outlineVariant = colors.dividerLine,
                error = colors.error, onError = colors.onError,
                errorContainer = colors.errorContainer, onErrorContainer = colors.onErrorContainer,
                inverseSurface = colors.surfaceContainerHighest, inverseOnSurface = colors.onSurfaceContainerHighest,
                inversePrimary = colors.primaryContainer, scrim = colors.windowDimming
            ) else lightColorScheme(
                primary = colors.primary, onPrimary = colors.onPrimary,
                primaryContainer = colors.primaryContainer, onPrimaryContainer = colors.onPrimaryContainer,
                secondary = colors.secondaryContainer, onSecondary = colors.onSecondaryContainer,
                secondaryContainer = colors.secondaryContainer, onSecondaryContainer = colors.onSecondaryContainer,
                tertiary = colors.onTertiaryContainer, onTertiary = colors.onTertiaryContainer,
                tertiaryContainer = colors.tertiaryContainer, onTertiaryContainer = colors.onTertiaryContainer,
                background = colors.background, onBackground = colors.onBackground,
                surface = colors.surface, onSurface = colors.onSurface,
                surfaceVariant = colors.surfaceContainer, onSurfaceVariant = colors.onSurfaceVariantSummary,
                surfaceContainerLowest = colors.surface, surfaceContainerLow = colors.surfaceContainer,
                surfaceContainer = colors.surfaceContainer, surfaceContainerHigh = colors.surfaceContainerHigh,
                surfaceContainerHighest = colors.surfaceContainerHighest,
                surfaceBright = colors.surface, surfaceDim = colors.surfaceContainerHigh,
                outline = colors.outline, outlineVariant = colors.dividerLine,
                error = colors.error, onError = colors.onError,
                errorContainer = colors.errorContainer, onErrorContainer = colors.onErrorContainer,
                inverseSurface = colors.surfaceContainerHighest, inverseOnSurface = colors.onSurfaceContainerHighest,
                inversePrimary = colors.primaryContainer, scrim = colors.windowDimming
            )
            val miuixTypography = miuixMaterialTypography(MiuixTheme.textStyles)
            CompositionLocalProvider(
                LocalUiStyle provides UiStyle.MIUIX,
                LocalIsDark provides darkTheme,
                LocalIsWatch provides isWatch,
                LocalSemanticColors provides semantics,
                MiuixLocalContentColor provides colors.onBackground
            ) {
                MaterialTheme(
                    // MIUIX 主题下 MaterialTheme 仅作为旧自定义组件的“调色/字级兼容桥”，
                    // 其角色全部来自 Miuix 0.9.0 当前 Colors/TextStyles（含 Monet）；
                    // 所有可见组件仍由 MiuixTheme 适配层渲染，不渲染 Material 组件。
                    colorScheme = mScheme,
                    typography = miuixTypography,
                    shapes = blyyMaterialShapes(UiStyle.CLASSIC),
                    content = content
                )
            }
        }
        return
    }

    CompositionLocalProvider(
        LocalUiStyle provides uiStyle,
        LocalIsDark provides darkTheme,
        LocalIsWatch provides isWatch,
        LocalSemanticColors provides semantics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = blyyMaterialShapes(uiStyle),
            content = content
        )
    }
}

private fun miuixMaterialTypography(ts: MiuixTextStyles): Typography = Typography(
    displayLarge = ts.title1,
    displayMedium = ts.title1,
    displaySmall = ts.title1,
    headlineLarge = ts.title1,
    headlineMedium = ts.title2,
    headlineSmall = ts.title2,
    titleLarge = ts.title3,
    titleMedium = ts.title4,
    titleSmall = ts.body1,
    bodyLarge = ts.body1,
    bodyMedium = ts.body2,
    bodySmall = ts.footnote1,
    labelLarge = ts.footnote1,
    labelMedium = ts.footnote1,
    labelSmall = ts.footnote2
)
