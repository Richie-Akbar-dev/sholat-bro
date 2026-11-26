package com.sholatapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileScreenLogicTest {

    @Test
    fun `profile name stays local and has a respectful fallback`() {
        assertEquals("Aisyah", profileDisplayName("  Aisyah  "))
        assertEquals("Pengguna Mubin", profileDisplayName("   "))
    }

    @Test
    fun `tilawah streak summary has loading zero singular and plural states`() {
        assertEquals("Memuat progres Tilawah lokal…", profileTilawahStatus(null))
        assertEquals("Belum ada streak Tilawah yang tercatat", profileTilawahStatus(0))
        assertEquals("1 hari Tilawah berturut-turut", profileTilawahStatus(1))
        assertEquals("7 hari Tilawah berturut-turut", profileTilawahStatus(7))
    }
}
