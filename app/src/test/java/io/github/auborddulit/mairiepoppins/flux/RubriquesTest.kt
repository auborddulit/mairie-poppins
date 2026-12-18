package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les titres et catégories viennent des vrais flux de flux-conflent (relevés le 18 décembre 2026). */
class RubriquesTest {
    @Test
    fun `annonces de Fillols`() {
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(listOf("Calendrier"), "Rifla del curs de català"))
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(listOf("Calendrier"), "vide grenier 11 octobre 2026"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Calendrier"), "Conseil municipal 15 décembre 2026"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Calendrier"), "conseil municipal"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Comptes rendus du conseil municipal"), "Séance du 6 octobre"))
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(listOf("Actualités"), "Achats groupés"))
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(emptyList(), "Coupure d'eau mardi"))
    }

    @Test
    fun `documents de Fillols`() {
        assertEquals(Rubrique.CONSEIL, Rubriques.document(listOf("Comptes rendus du conseil municipal"), "Pv conseil municipal du 09 juin 2026 à 17h30"))
        assertEquals(Rubrique.ACTES, Rubriques.document(listOf("Documents officiels et arrêtés"), "019-2026 arrete permanent limitation 30km_h 12.08.2026"))
        assertEquals(Rubrique.ACTES, Rubriques.document(listOf("Documents officiels et arrêtés"), "Fillols rapport sydeel 2024"))
        assertEquals(Rubrique.BULLETIN, Rubriques.document(listOf("La Fulla"), "La Fulla n° 31"))
        // Sans catégorie : le titre suffit.
        assertEquals(Rubrique.CONSEIL, Rubriques.document(emptyList(), "Procès-verbal du conseil"))
        assertEquals(Rubrique.ACTES, Rubriques.document(emptyList(), "Délibération n° 12"))
    }

    @Test
    fun `une source à une seule rubrique range tout dans ses annonces`() {
        val a = Annonce(id = "cc:1", source = Sources.CONFLENT_CANIGO.id, titre = "Conseil communautaire : ordre du jour", lien = "", date = 0, vueLe = 0)
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(Sources.CONFLENT_CANIGO, a))
        assertEquals(listOf(Rubrique.ANNONCES), Sources.CATLLAR.rubriques)
    }

    @Test
    fun `seuls les arrêtés et délibérations ne préviennent pas au départ`() {
        assertFalse(Rubrique.ACTES.prevenirParDefaut)
        assertTrue(Rubrique.entries.filter { it != Rubrique.ACTES }.all { it.prevenirParDefaut })
    }
}
