package com.sholatapp.ui.screens

import com.sholatapp.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsScreenLogicTest {

    @Test
    fun `profile initial uses the saved name and has a neutral fallback`() {
        assertEquals("A", settingsAvatarInitial("Akbar"))
        assertEquals("S", settingsAvatarInitial("  Siti"))
        assertEquals("M", settingsAvatarInitial("   "))
    }

    @Test
    fun `coordinate summary stays absent until a real location exists`() {
        assertNull(formatCoordinates(0.0, 0.0))
        assertEquals("-7.2575, 112.7521", formatCoordinates(-7.2575, 112.7521))
    }

    @Test
    fun `identity subtitle does not invent a location`() {
        assertEquals(
            "Lokasi belum tersedia · KEMENAG RI",
            settingsIdentitySubtitle(UiState(isLoading = false, isLocationAvailable = false))
        )
        assertEquals(
            "Surabaya · KEMENAG RI",
            settingsIdentitySubtitle(
                UiState(
                    isLoading = false,
                    isLocationAvailable = true,
                    locationAddress = "Surabaya"
                )
            )
        )
    }
}
