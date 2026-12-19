package io.github.auborddulit.mairiepoppins.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DatesTest {
    private val paris = ZoneId.of("Europe/Paris")
    private fun ms(a: Int, m: Int, j: Int, h: Int, min: Int = 0) = ZonedDateTime.of(a, m, j, h, min, 0, 0, paris).toInstant().toEpochMilli()

    @Test
    fun jours() {
        val maintenant = ms(2026, 12, 18, 9)
        assertEquals(Jour.AUJOURDHUI, jour(ms(2026, 12, 18, 0, 5), maintenant, paris))
        assertEquals(Jour.HIER, jour(ms(2026, 12, 17, 23, 55), maintenant, paris))
        assertEquals(Jour.CETTE_ANNEE, jour(ms(2026, 1, 2, 8), maintenant, paris))
        assertEquals(Jour.AVANT, jour(ms(2025, 12, 31, 20), maintenant, paris))
        // Une date un peu dans le futur (horloge d'un site en avance) compte pour aujourd'hui.
        assertEquals(Jour.AUJOURDHUI, jour(ms(2026, 12, 19, 10), maintenant, paris))
    }

    @Test
    fun hierAuPremierJanvier() {
        assertEquals(Jour.HIER, jour(ms(2026, 12, 31, 18), ms(2027, 1, 1, 9), paris))
    }

    @Test
    fun heureALaFrancaiseSeulementEnFrancais() {
        assertEquals(true, heureALaFrancaise(java.util.Locale.FRANCE))
        assertEquals(true, heureALaFrancaise(java.util.Locale.forLanguageTag("fr-BE")))
        assertEquals(false, heureALaFrancaise(java.util.Locale.UK))
    }
}
