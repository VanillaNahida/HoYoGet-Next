package com.vanillanahida.hoyogetnext.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** 原版 16 个命名强调色（dp2.java:861）。 */
enum class AccentColor(val label: String, val argb: Long) {
    Purple("默认紫", 0xFF6650A4),
    MiyousheBlue("米游社蓝", 0xFF51A7E0),
    Lemon("柠檬黄", 0xFFFCB333),
    Grass("草绿", 0xFF63BA47),
    Forest("森绿", 0xFF228B22),
    Olive("橄榄绿", 0xFF7F8000),
    Teal("青绿", 0xFF15B29F),
    RoyalBlue("宝蓝", 0xFF057AFE),
    Indigo("靛青", 0xFF6064EA),
    HoneyOrange("蜜橙", 0xFFF7811D),
    Coral("珊瑚橙", 0xFFFF7F50),
    Chocolate("巧克力", 0xFFD3691F),
    Pink("粉红", 0xFFF7509E),
    Chestnut("赤褐", 0xFFA42B2A),
    Vermilion("朱红", 0xFFE1383F),
    Graphite("石墨灰", 0xFF989898);

    val color: Color get() = Color(argb)

    companion object {
        fun of(argb: Long): AccentColor =
            entries.firstOrNull { it.argb == argb } ?: entries.firstOrNull { it.label == "默认紫" }!!
    }
}

/** 主题模式：0 极夜 / 1 白昼 / 2 跟随系统 / 3 跟随背景图片。 */
enum class ThemeMode(val label: String) {
    Night("极夜"), Day("白昼"), System("跟随系统"), Background("跟随背景图片");

    companion object {
        fun of(v: Int): ThemeMode = entries.getOrElse(v) { System }
    }
}

val LocalAccent = staticCompositionLocalOf { AccentColor.Purple }
val LocalCardAlpha = staticCompositionLocalOf { 0.2f }

private fun Color.forDarkSurface(): Color = if (luminance() < 0.35f) {
    Color(
        red = (red + (1f - red) * 0.42f).coerceIn(0f, 1f),
        green = (green + (1f - green) * 0.42f).coerceIn(0f, 1f),
        blue = (blue + (1f - blue) * 0.42f).coerceIn(0f, 1f),
        alpha = alpha,
    )
} else this

@Composable
fun HoYoGetTheme(
    mode: ThemeMode,
    accent: AccentColor,
    cardAlpha: Float,
    darkOverride: Boolean? = null,
    accentOverride: Color? = null,
    backgroundImage: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = darkOverride ?: when (mode) {
        ThemeMode.Night -> true
        ThemeMode.Day -> false
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Background -> isSystemInDarkTheme()
    }
    val base = accentOverride ?: accent.color
    // 以默认配色为底，只覆盖需要的字段，避免手写几十个颜色。
    val defaults: Colors = if (dark) darkColorScheme() else lightColorScheme()
    val card = cardAlpha.coerceIn(0.05f, 1f)
    val colors: Colors = if (dark) {
        darkColorScheme(
            primary = base.forDarkSurface(),
            primaryVariant = base.forDarkSurface(),
            background = defaults.background,
            surface = defaults.surface,
            // 弹层/卡片统一不透明，透明只通过卡片自身 colors 控制
            surfaceContainer = defaults.surfaceContainer,
            surfaceContainerHigh = defaults.surfaceContainerHigh,
            surfaceContainerHighest = defaults.surfaceContainerHighest,
            secondaryContainer = defaults.secondaryContainer,
            secondaryContainerVariant = defaults.secondaryContainerVariant,
        )
    } else {
        lightColorScheme(
            primary = base,
            primaryVariant = base,
            background = defaults.background,
            surface = defaults.surface,
            surfaceContainer = defaults.surfaceContainer,
            surfaceContainerHigh = defaults.surfaceContainerHigh,
            surfaceContainerHighest = defaults.surfaceContainerHighest,
            secondaryContainer = defaults.secondaryContainer,
            secondaryContainerVariant = defaults.secondaryContainerVariant,
        )
    }
    CompositionLocalProvider(LocalAccent provides accent, LocalCardAlpha provides card) {
        MiuixTheme(colors = colors, content = content)
    }
}