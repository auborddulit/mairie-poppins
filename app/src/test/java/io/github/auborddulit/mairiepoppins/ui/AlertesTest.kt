package io.github.auborddulit.mairiepoppins.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertesTest {
    private val heure = 3_600_000L
    private val maintenant = 1_800_000_000_000L

    @Test
    fun inconnuSansMiseAJourDepuisPlusDeVingtQuatreHeures() {
        // Jamais lue : on ne sait rien.
        assertTrue(sansNouvelles(null, maintenant))
        // Une nuit sans réseau ne suffit pas (dernière mise à jour vers 21 h, la suivante vers 8 h).
        assertFalse(sansNouvelles(maintenant - 11 * heure, maintenant))
        assertFalse(sansNouvelles(maintenant - 24 * heure, maintenant))
        assertTrue(sansNouvelles(maintenant - 25 * heure, maintenant))
    }
}
