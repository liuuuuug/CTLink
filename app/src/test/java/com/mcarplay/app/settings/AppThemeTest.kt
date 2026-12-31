package com.mcarplay.app.settings

import androidx.appcompat.app.AppCompatDelegate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppThemeTest {
    @After
    fun restoreNightMode() {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    @Test
    fun defaultsToFollowSystem() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(AppTheme.Mode.SYSTEM, AppTheme.current(context))
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppTheme.DEFAULT.nightMode)
    }

    @Test
    fun threeModesMapToAppCompatNightModes() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppTheme.Mode.SYSTEM.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppTheme.Mode.LIGHT.nightMode)
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppTheme.Mode.DARK.nightMode)
    }

    @Test
    fun setPersistsModeAndAppliesImmediately() {
        val context = RuntimeEnvironment.getApplication()
        for (mode in AppTheme.Mode.entries) {
            AppTheme.set(context, mode)
            assertEquals(mode, AppTheme.current(context))
            assertEquals(mode.nightMode, AppCompatDelegate.getDefaultNightMode())
        }
    }

    @Test
    fun unknownStorageValueFallsBackToSystem() {
        assertEquals(AppTheme.Mode.SYSTEM, AppTheme.parse(null))
        assertEquals(AppTheme.Mode.SYSTEM, AppTheme.parse("unknown"))
        assertEquals(AppTheme.Mode.LIGHT, AppTheme.parse("light"))
        assertEquals(AppTheme.Mode.DARK, AppTheme.parse("dark"))
    }
}
