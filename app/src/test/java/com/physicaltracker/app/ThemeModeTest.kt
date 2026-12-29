package com.physicaltracker.app

import com.physicaltracker.app.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun themeModeResolvesDarkLightSystemAndDefaultsSafelyToDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("unknown"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("SYSTEM"))

        assertFalse(ThemeMode.DARK.resolveIsLight(systemIsDark = false))
        assertFalse(ThemeMode.DARK.resolveIsLight(systemIsDark = true))

        assertTrue(ThemeMode.LIGHT.resolveIsLight(systemIsDark = true))
        assertTrue(ThemeMode.LIGHT.resolveIsLight(systemIsDark = false))

        assertFalse(ThemeMode.SYSTEM.resolveIsLight(systemIsDark = true))
        assertTrue(ThemeMode.SYSTEM.resolveIsLight(systemIsDark = false))
    }
}
