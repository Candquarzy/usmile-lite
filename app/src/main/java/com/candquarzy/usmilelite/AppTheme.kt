package com.candquarzy.usmilelite

import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.colorResource
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion

internal enum class ThemeMode(val label: String) {
    Auto("自动"), Light("浅色"), Dark("深色"), Black("纯黑");

    fun isDark(systemDark: Boolean) = when (this) {
        Auto -> systemDark
        Light -> false
        Dark, Black -> true
    }
}

internal enum class Accent(val label: String, val seed: Color) {
    System("系统取色", Color.Unspecified),
    Mint("薄荷", Color(0xff009b85)),
    Rose("玫瑰", Color(0xffed8c9b)),
    Iris("鸢尾", Color(0xff8265d9)),
    Ocean("海蓝", Color(0xff357cec)),
    Sky("晴空", Color(0xff00a9cf)),
    Citrus("柑橘", Color(0xfff18836)),
    Honey("蜂蜜", Color(0xffe4ba26)),
    Leaf("青叶", Color(0xff73aa4c)),
    Custom("自定义", Color.Unspecified),
}

internal fun Color.hexRgb() = (toArgb() and 0xffffff).toString(16).padStart(6, '0').uppercase()

internal fun parseAccent(value: String): Color? {
    val hex = value.trim().removePrefix("#")
    if (hex.length != 6 || hex.any { it !in "0123456789abcdefABCDEF" }) return null
    return Color(0xff000000.toInt() or hex.toInt(16))
}

internal data class Appearance(
    val mode: ThemeMode = ThemeMode.Auto,
    val accent: Accent = Accent.System,
    val style: PaletteStyle = PaletteStyle.TonalSpot,
    val spec: SpecVersion = SpecVersion.SPEC_2025,
    val custom: Color = Accent.Mint.seed,
) {
    fun seed(system: Color?) = when (accent) {
        Accent.System -> system ?: Accent.Mint.seed
        Accent.Custom -> custom
        else -> accent.seed
    }

    // Preserve the user's preferred standard while using a style that only supports 2021.
    val supports2025: Boolean get() = when (style) {
        PaletteStyle.TonalSpot, PaletteStyle.Neutral, PaletteStyle.Vibrant, PaletteStyle.Expressive -> true
        else -> false
    }
    val activeSpec get() = if (supports2025) spec else SpecVersion.SPEC_2021

    fun scheme(seed: Color, dark: Boolean) = dynamicColorScheme(
        seedColor = seed, isDark = dark, isAmoled = mode == ThemeMode.Black,
        style = style, specVersion = activeSpec,
    )

    companion object {
        fun read(values: Map<String, *>, supportsDynamicColor: Boolean): Appearance {
            val mode = ThemeMode.entries.find { it.name == values["mode"] } ?: ThemeMode.Auto
            val accent = Accent.entries.find { it.name == values["accent"] } ?: Accent.System
            return Appearance(
                mode, if (accent == Accent.System && !supportsDynamicColor) Accent.Mint else accent,
                style = PaletteStyle.entries.find { it.name == values["style"] } ?: PaletteStyle.TonalSpot,
                spec = SpecVersion.entries.find { it.name == values["spec"] } ?: SpecVersion.SPEC_2025,
                custom = (values["custom"] as? String)?.let(::parseAccent) ?: Accent.Mint.seed,
            )
        }
    }
}

@Composable
internal fun systemSeed(): Color? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    colorResource(android.R.color.system_accent1_500)
} else null

@Composable
internal fun ComponentActivity.UsmileTheme(content: @Composable (Appearance, (Appearance) -> Unit) -> Unit) {
    val prefs = remember { getSharedPreferences("appearance", Context.MODE_PRIVATE) }
    val system = systemSeed()
    var appearance by remember { mutableStateOf(Appearance.read(prefs.all, system != null)) }
    val dark = appearance.mode.isDark(isSystemInDarkTheme())
    val seed = appearance.seed(system)
    val colors = remember(appearance, seed, dark) { appearance.scheme(seed, dark) }
    LaunchedEffect(dark) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialExpressiveTheme(colorScheme = colors) {
        content(appearance) { next ->
            appearance = next
            prefs.edit {
                putString("mode", next.mode.name)
                putString("accent", next.accent.name)
                putString("style", next.style.name)
                putString("spec", next.spec.name)
                putString("custom", next.custom.hexRgb())
            }
        }
    }
}
