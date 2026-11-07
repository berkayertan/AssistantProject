package com.careerassistant.app

import com.careerassistant.core.domain.model.ThemePreference
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityUiStateTest {

    @Test
    fun `system preference follows the device`() {
        val state = MainActivityUiState.Ready(ThemePreference.System)
        assertTrue(state.shouldUseDarkTheme(isSystemDark = true))
        assertFalse(state.shouldUseDarkTheme(isSystemDark = false))
    }

    @Test
    fun `explicit preferences override the device`() {
        assertTrue(MainActivityUiState.Ready(ThemePreference.Dark).shouldUseDarkTheme(isSystemDark = false))
        assertFalse(MainActivityUiState.Ready(ThemePreference.Light).shouldUseDarkTheme(isSystemDark = true))
    }

    @Test
    fun `loading falls back to the device theme`() {
        assertTrue(MainActivityUiState.Loading.shouldUseDarkTheme(isSystemDark = true))
    }
}
