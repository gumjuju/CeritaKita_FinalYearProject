package com.example.ceritakita

import com.example.ceritakita.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeModeTest {
    @Test
    fun systemModeFollowsAndroidTheme() {
        assertTrue(AppThemeMode.SYSTEM.isDark(systemIsDark = true))
        assertFalse(AppThemeMode.SYSTEM.isDark(systemIsDark = false))
    }

    @Test
    fun explicitModesOverrideAndroidTheme() {
        assertFalse(AppThemeMode.LIGHT.isDark(systemIsDark = true))
        assertTrue(AppThemeMode.DARK.isDark(systemIsDark = false))
    }

    @Test
    fun unknownPreferenceDefaultsToSystem() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromPreference("invalid"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromPreference(null))
    }
}
