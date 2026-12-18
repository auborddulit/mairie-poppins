package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Des titres réels des flux de documents de flux-conflent (relevés le 18 décembre 2026). */
class DateDuTitreTest {
    @Test
    fun `jour, mois et année`() {
        assertEquals(DateDuTitre(2026, 6, 9), DateDuTitre.lire("Pv conseil municipal du 09 juin 2026 à 17h30"))
        assertEquals(DateDuTitre(2026, 9, 12), DateDuTitre.lire("Délibérations du CM du 12 septembre 26"))
        assertEquals(DateDuTitre(2023, 3, 29), DateDuTitre.lire("Deliberations-CM-du-29-mars-23"))
        assertEquals(DateDuTitre(2022, 12, 1), DateDuTitre.lire("PV Conseil communautaire du 1er décembre 22"))
        assertEquals(DateDuTitre(2026, 8, 12), DateDuTitre.lire("019-2026 arrete permanent limitation 30km_h 12.08.2026"))
        assertEquals(DateDuTitre(2025, 9, 23), DateDuTitre.lire("Pv conseil municipal du 23 septembre 2025 à 17h30-1"))
    }

    @Test
    fun `mois et année, ou année seule`() {
        assertEquals(DateDuTitre(2026, 12), DateDuTitre.lire("La Fulla n° 32 · décembre 2026"))
        assertEquals(DateDuTitre(2024), DateDuTitre.lire("Fillols rapport sydeel 2024"))
        // Un jour impossible ne garde que le mois et l'année.
        assertEquals(DateDuTitre(2026, 2), DateDuTitre.lire("Séance du 31 février 2026"))
    }

    @Test
    fun `sans date`() {
        assertNull(DateDuTitre.lire("Bulletin municipal n°1"))
        assertNull(DateDuTitre.lire("La Fulla n° 31"))
    }

    @Test
    fun `rangées de la plus ancienne à la plus récente`() {
        val dates = listOf(DateDuTitre(2026, 6, 9), DateDuTitre(2026), DateDuTitre(2026, 6), DateDuTitre(2025, 12, 31))
        assertEquals(listOf(DateDuTitre(2025, 12, 31), DateDuTitre(2026), DateDuTitre(2026, 6), DateDuTitre(2026, 6, 9)), dates.sorted())
    }
}
