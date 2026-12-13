package com.candquarzy.usmilelite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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

    @Test fun schemesHaveDistinctBackgroundsAndReadableControls() {
        for (accent in Accent.entries.filter { it != Accent.System }) {
            for (mode in listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.Black)) {
                val scheme = Appearance(mode, accent).scheme(accent.seed, mode.isDark(false))
                assertEquals(mode == ThemeMode.Black, scheme.surface == Color.Black)
                assertEquals(mode == ThemeMode.Light, scheme.surface.luminance() > .5f)
                with(scheme) {
                    for ((bg, fg) in listOf(surface to onSurface, surfaceContainer to onSurfaceVariant,
                        primary to onPrimary, primaryContainer to onPrimaryContainer)) {
                        val a = bg.luminance()
                        val b = fg.luminance()
                        assertTrue("$accent $mode $bg $fg", (maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
                    }
                }
            }
        }
    }
}
