package io.github.thiagocardoso13.elchetrains

import io.github.thiagocardoso13.elchetrains.Station.ALICANTE
import io.github.thiagocardoso13.elchetrains.Station.ELCHE_PARC
import io.github.thiagocardoso13.elchetrains.Station.TORRELLANO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteTest {
    private val route = Route(ELCHE_PARC, ALICANTE)

    @Test
    fun choosingTheOtherEndTurnsTheRouteAround() {
        assertEquals(route.swapped(), route.withFrom(ALICANTE))
        assertEquals(route.swapped(), route.withTo(ELCHE_PARC))
        assertEquals(Route(TORRELLANO, ALICANTE), route.withFrom(TORRELLANO))
        assertEquals(Route(ELCHE_PARC, TORRELLANO), route.withTo(TORRELLANO))
    }

    @Test
    fun survivesBeingStored() {
        assertEquals(route, Route.decode(route.encode()))
    }

    @Test
    fun ignoresStoredTextThatIsNotARoute() {
        for (text in listOf("", "62103", "62103>62103", "62103>00000", "62103>60911>62104")) {
            assertNull(text, Route.decode(text))
        }
    }
}
