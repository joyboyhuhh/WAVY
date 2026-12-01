package com.akshay.wavy.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun darkAndLightIgnoreSystemTheme() {
        assertTrue(ThemeMode.DARK.useDarkTheme(systemIsDark = false))
        assertTrue(ThemeMode.DARK.useDarkTheme(systemIsDark = true))
        assertFalse(ThemeMode.LIGHT.useDarkTheme(systemIsDark = false))
        assertFalse(ThemeMode.LIGHT.useDarkTheme(systemIsDark = true))
    }

    @Test
    fun systemThemeFollowsDevice() {
        assertTrue(ThemeMode.SYSTEM.useDarkTheme(systemIsDark = true))
        assertFalse(ThemeMode.SYSTEM.useDarkTheme(systemIsDark = false))
    }
}
