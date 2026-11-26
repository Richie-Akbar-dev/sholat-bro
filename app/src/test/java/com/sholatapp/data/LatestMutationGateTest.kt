package com.sholatapp.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LatestMutationGateTest {

    @Test
    fun `latest intent wins for a rapid check then uncheck of the same prayer`() {
        val gate = LatestMutationGate()

        val checkedIntent = gate.issue("20261006:fajr")
        val uncheckedIntent = gate.issue("20261006:fajr")

        assertFalse(gate.isCurrent("20261006:fajr", checkedIntent))
        assertTrue(gate.isCurrent("20261006:fajr", uncheckedIntent))
    }

    @Test
    fun `different prayer keys remain independently current`() {
        val gate = LatestMutationGate()

        val fajrIntent = gate.issue("20261006:fajr")
        val dhuhrIntent = gate.issue("20261006:dhuhr")

        assertTrue(gate.isCurrent("20261006:fajr", fajrIntent))
        assertTrue(gate.isCurrent("20261006:dhuhr", dhuhrIntent))
    }

    @Test
    fun `local midnight invalidates prior daily intents permanently`() {
        val gate = LatestMutationGate()
        val yesterdayIntent = gate.issue("20261006:isha")

        gate.clear()
        val todayIntent = gate.issue("20261007:fajr")

        assertFalse(gate.isCurrent("20261006:isha", yesterdayIntent))
        assertTrue(gate.isCurrent("20261007:fajr", todayIntent))
    }
}
