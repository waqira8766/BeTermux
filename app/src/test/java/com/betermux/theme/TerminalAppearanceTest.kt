package com.betermux.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TerminalAppearanceTest {
    @Test
    fun persistedWallpaperSettingsAreBoundedAndDefaultsCanBeRestored() {
        val context = RuntimeEnvironment.getApplication()
        val defaults = TerminalAppearance.wallpaper(context)
        TerminalAppearance.setWallpaper(context, TerminalAppearance.Wallpaper(2f, 0.25f, 0.75f, 0.8f, 12f, 0.7f))
        assertEquals(TerminalAppearance.Wallpaper(2f, 0.25f, 0.75f, 0.8f, 12f, 0.7f),
            TerminalAppearance.wallpaper(context))

        TerminalAppearance.setWallpaper(context, defaults.copy(zoom = Float.NaN, opacity = 3f, blur = -1f))
        assertEquals(defaults, TerminalAppearance.wallpaper(context))
        TerminalAppearance.setCursor(context, 2)
        val version = TerminalAppearance.typographyRevision(context)
        TerminalAppearance.reset(context)
        assertEquals(defaults, TerminalAppearance.wallpaper(context))
        assertEquals(-1, TerminalAppearance.cursor(context))
        assertEquals(version + 1, TerminalAppearance.typographyRevision(context))
    }
}
