package io.github.thiagocardoso13.elchetrains

import org.junit.Assert.assertEquals
import org.junit.Test

class StationTest {
    @Test
    fun stopIdsAreUnique() {
        assertEquals(Station.entries.size, Station.entries.map { it.stopId }.toSet().size)
    }
}
