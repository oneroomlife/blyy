package com.azurlane.blyy.ui.theme

import androidx.compose.runtime.compositionLocalOf

enum class UiStyle {
    /** 碧蓝航线指挥中心风格（新版 UI） */
    COMMAND_CENTER,
    /** 升级前的经典 Material 风格 */
    CLASSIC,
    /** Miuix（小米澎湃）风格：独立 UI 层，共享业务逻辑/数据层/ViewModel */
    MIUIX
}

val LocalUiStyle = compositionLocalOf { UiStyle.COMMAND_CENTER }

/** 统一的深浅色判断，由 BlyyTheme 的 darkTheme 参数驱动，替代 isSystemInDarkTheme() */
val LocalIsDark = compositionLocalOf { true }

/** 手表/小屏判断，由 BlyyTheme 注入，替代每次调用 isWatchScreen() */
val LocalIsWatch = compositionLocalOf { false }

fun UiStyle.isCommandCenter(): Boolean = this == UiStyle.COMMAND_CENTER

fun UiStyle.isMiuix(): Boolean = this == UiStyle.MIUIX

/** Miuix 专属的三态深浅色模式；旧两套主题继续使用 forceDarkTheme + 系统深色。 */
enum class MiuixAppearanceMode {
    SYSTEM,
    LIGHT,
    DARK
}
