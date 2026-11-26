package com.sholatapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationContractTest {

    @Test
    fun `primary navigation retains the approved five destinations and order`() {
        assertEquals(
            listOf(
                "Beranda",
                "Salat",
                "Zikir & Doa",
                "Puasa",
                "Pengaturan"
            ),
            AppTab.entries.map { it.label }
        )
        assertEquals(5, AppTab.entries.size)
    }

    @Test
    fun `compact navigation copy preserves the full Zikir and Doa destination semantics`() {
        val dzikirTab = AppTab.ZIKIR_DOA

        assertEquals("Zikir & Doa", dzikirTab.label)
        assertEquals("Zikir", dzikirTab.navigationLabel)
        assertTrue(AppTab.entries.all { it.navigationLabel.isNotBlank() })
    }
}
