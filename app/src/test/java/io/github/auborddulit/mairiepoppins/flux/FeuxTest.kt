package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.time.LocalDate

class FeuxTest {
    private val id = Sources.FEUX_66.id

    /** Le flux d'exemple, lu puis rangé comme le fait la vérification. */
    private fun annonces(): List<Annonce> {
        val lues = LecteurFlux.lire(KXmlParser(), javaClass.getResourceAsStream("/flux/feux-66.xml")!!, Sources.FEUX_66.adresseFlux!!)
        return Fusion.fusionner(emptyList(), id, lues, 1_784_300_000_000, premiereLecture = false)
    }

    private fun annonce(guid: String, texte: String = "") =
        Annonce(id = "$id:$guid", source = id, titre = "", lien = "", date = 0, vueLe = 0, extrait = texte)

    @Test
    fun laSerieLeNiveauEtLaPeriode() {
        val a = annonces().mapNotNull(Feux::lire)
        assertEquals(3, a.size)
        val massif = a.first { it.serie == SerieFeux.MASSIF }
        assertEquals(2, massif.niveau)
        assertEquals(LocalDate.of(2026, 7, 18), massif.debut)
        assertEquals(LocalDate.of(2026, 7, 18), massif.fin)
        val eleve = a.first { it.niveau == 3 }
        assertEquals(LocalDate.of(2026, 7, 18), eleve.debut)
        assertEquals(LocalDate.of(2026, 7, 19), eleve.fin)
    }

    @Test
    fun leBandeauDesLOrange() {
        val a = annonces().mapNotNull(Feux::lire)
        assertTrue(a.first { it.serie == SerieFeux.MASSIF }.forte)
        assertTrue(a.first { it.niveau == 3 }.forte)
        assertFalse(a.first { it.serie == SerieFeux.DANGER && it.niveau == 2 }.forte)
    }

    @Test
    fun enCoursAujourdhuiOuDemain() {
        // Le 17 juillet : le massif (demain) et le danger élevé (demain) l'emportent sur le modéré du jour.
        val e = Feux.enCours(annonces(), id, LocalDate.of(2026, 7, 17))
        assertEquals(listOf(SerieFeux.MASSIF, SerieFeux.DANGER), e.map { it.serie })
        assertEquals(3, e[1].niveau)
        // Le 15 juillet : seulement le modéré, qui commence demain.
        assertEquals(listOf(2), Feux.enCours(annonces(), id, LocalDate.of(2026, 7, 15)).map { it.niveau })
        // Le 20 juillet : tout est passé.
        assertTrue(Feux.enCours(annonces(), id, LocalDate.of(2026, 7, 20)).isEmpty())
    }

    @Test
    fun uneEntreeQuiSAllonge() {
        val a = Feux.lire(annonce("feux-66-danger-4-20260801", "Pyrénées-Orientales : danger de feux de forêt très élevé (rouge), prévu du 01/08/2026 au 04/08/2026."))!!
        assertEquals(4, a.niveau)
        assertEquals(LocalDate.of(2026, 8, 4), a.fin)
    }

    @Test
    fun sansPeriodeLisibleLePremierJourSeul() {
        val a = Feux.lire(annonce("feux-66-massif-3-20260801", "Texte sans date."))!!
        assertEquals(LocalDate.of(2026, 8, 1), a.debut)
        assertEquals(LocalDate.of(2026, 8, 1), a.fin)
    }

    @Test
    fun unGuidInattenduEstIgnore() {
        assertNull(Feux.lire(annonce("autre-chose")))
        assertTrue(Feux.enCours(emptyList(), id, LocalDate.of(2026, 7, 17)).isEmpty())
    }
}
