package com.candquarzy.usmilelite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion
import org.junit.Assert.*
import org.junit.Test

class AppearanceTest {
    @Test fun automaticTracksSystemAndManualModesIgnoreIt() {
        for (dark in listOf(false, true)) {
            assertEquals(dark, ThemeMode.Auto.isDark(dark))
            assertFalse(ThemeMode.Light.isDark(dark))
            assertTrue(ThemeMode.Dark.isDark(dark))
            assertTrue(ThemeMode.Black.isDark(dark))
        }
    }

    @Test fun restoresIndependentPreferencesAndFallsBackOnOldAndroid() {
        assertEquals(Appearance(), Appearance.read(emptyMap<String, String>(), true))
        assertEquals(Appearance(ThemeMode.Auto, Accent.Mint),
            Appearance.read(mapOf("mode" to "unknown", "accent" to "System"), false))
        assertEquals(Appearance(ThemeMode.Black, Accent.Rose),
            Appearance.read(mapOf("mode" to "Black", "accent" to "Rose"), false))
    }

    @Test fun legacyStylesUse2021WithoutForgettingThePreferredStandard() {
        val saved = Appearance.read(mapOf("style" to "Vibrant", "spec" to "SPEC_2025"), true)
        assertEquals(PaletteStyle.Vibrant, saved.style)
        val mono = saved.copy(style = PaletteStyle.Monochrome)
        assertEquals(SpecVersion.SPEC_2021, mono.activeSpec)
        assertEquals(SpecVersion.SPEC_2025, mono.copy(style = PaletteStyle.Neutral).activeSpec)
        val classic = saved.copy(spec = SpecVersion.SPEC_2021)
        assertEquals(SpecVersion.SPEC_2021, classic.activeSpec)
        assertNotEquals(saved.scheme(Accent.Mint.seed, false).primaryContainer,
            classic.scheme(Accent.Mint.seed, false).primaryContainer)
    }

    @Test fun customAccentResolvesOpaqueRgbAndSurvivesSwitchingToSystem() {
        val custom = Appearance.read(mapOf("accent" to "Custom", "custom" to "#01bCeD"), true)
        assertEquals(Color(0xff01bced), custom.seed(Color.Red))
        assertEquals("01BCED", custom.custom.hexRgb())
        val system = custom.copy(accent = Accent.System)
        assertEquals(Color.Red, system.seed(Color.Red))
        assertEquals(custom, system.copy(accent = Accent.Custom))
        for (bad in listOf("", "FFF", "FF00AAFF", "0XZ123", "-10000")) assertNull(parseAccent(bad))
    }

    @Test fun schemesHaveDistinctBackgroundsAndReadableControls() {
        for (style in PaletteStyle.entries) {
            for (spec in SpecVersion.entries) {
                val appearance = Appearance(style = style, spec = spec)
                if (appearance.activeSpec != spec) continue
                for (accent in Accent.entries.filter { it != Accent.System && it != Accent.Custom }) {
                    for (mode in listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.Black)) {
                        checkScheme(appearance.copy(mode = mode, accent = accent))
                    }
                }
            }
        }
    }

    private fun checkScheme(appearance: Appearance) {
        val mode = appearance.mode
        with(appearance.scheme(appearance.accent.seed, mode.isDark(false))) {
            assertEquals(mode == ThemeMode.Black, surface == Color.Black)
            assertEquals(mode == ThemeMode.Light, surface.luminance() > .5f)
            val pairs = listOf(surface to onSurface, surfaceContainer to onSurfaceVariant,
                primary to onPrimary, primaryContainer to onPrimaryContainer,
                secondaryContainer to onSecondaryContainer, tertiaryContainer to onTertiaryContainer)
            for ((bg, fg) in pairs) {
                val a = bg.luminance()
                val b = fg.luminance()
                assertTrue("$appearance $bg $fg", (maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
            }
        }
    }
}
