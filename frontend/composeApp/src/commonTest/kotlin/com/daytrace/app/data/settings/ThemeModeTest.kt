package com.daytrace.app.data.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeModeTest {
    @Test
    fun storedNamesMapToThemeModes() {
        assertEquals(ThemeMode.LIGHT, "LIGHT".toThemeMode())
        assertEquals(ThemeMode.DARK, "DARK".toThemeMode())
    }

    @Test
    fun missingValueDefaultsToLight() {
        assertEquals(ThemeMode.LIGHT, null.toThemeMode())
    }

    @Test
    fun unknownValueDefaultsToLight() {
        assertEquals(ThemeMode.LIGHT, "SYSTEM".toThemeMode())
    }
}
