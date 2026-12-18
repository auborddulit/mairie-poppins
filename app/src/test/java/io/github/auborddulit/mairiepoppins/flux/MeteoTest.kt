package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.time.LocalDate

class MeteoTest {
    private val id = Sources.VIGILANCE_66.id
    private val t0 = 1_797_608_820_000L // 18/12/2026 à 16 h 47 (Paris)
    private val jour18 = LocalDate.of(2026, 12, 18)

    /** Le flux d'exemple, lu puis rangé comme le fait la vérification. */
    private fun annonces(): List<Annonce> {
        val lues = LecteurFlux.lire(KXmlParser(), javaClass.getResourceAsStream("/flux/vigilance-66.xml")!!, Sources.VIGILANCE_66.adresseFlux!!)
        return Fusion.fusionner(emptyList(), id, lues, t0, premiereLecture = false)
    }

    private fun annonce(guid: String, texte: String = "") =
        Annonce(id = "$id:$guid", source = id, titre = "", lien = "", date = t0, vueLe = t0, extrait = texte)

    @Test
    fun leJourLePhenomeneLaCouleurEtLesPlages() {
        val v = annonces().mapNotNull(Meteo::lire).first { it.couleur == CouleurMeteo.ORANGE }
        assertEquals(jour18, v.jour)
        assertEquals(1, v.phenomene)
        assertEquals("Jaune de 6 h à 14 h, orange de 14 h à minuit", v.plages)
        assertEquals("Jaune de 15 h à 21 h 30", Meteo.lire(annonces().first { it.id.endsWith("-3-jaune") })!!.plages)
    }

    @Test
    fun aujourdhuiDAbordPuisLaPlusForte() {
        val e = Meteo.enCours(annonces(), id, jour18)
        assertEquals(listOf(CouleurMeteo.ORANGE, CouleurMeteo.JAUNE, CouleurMeteo.JAUNE), e.map { it.couleur })
        assertEquals(listOf(1, 1, 3), e.map { it.phenomene })
        assertEquals(CouleurMeteo.ORANGE, Meteo.plusForte(e)!!.couleur)
        // Le lendemain, seule la vigilance du 19 reste ; deux jours après, plus rien.
        assertEquals(2, Meteo.enCours(annonces(), id, jour18.plusDays(1)).size)
        assertTrue(Meteo.enCours(annonces(), id, jour18.plusDays(2)).isEmpty())
    }

    @Test
    fun uneVigilanceSortieDuFluxEstLevee() {
        // Le vent orange du 18 n'est plus dans le flux : il ne compte plus, même s'il reste en mémoire.
        val lues = LecteurFlux.lire(KXmlParser(), javaClass.getResourceAsStream("/flux/vigilance-66.xml")!!, Sources.VIGILANCE_66.adresseFlux!!)
            .filterNot { it.guid.endsWith("-1-orange") }
        val apres = Fusion.fusionner(annonces(), id, lues, t0 + 3_600_000, premiereLecture = false)
        assertEquals(3, apres.size)
        assertTrue(apres.single { it.id.endsWith("-1-orange") }.horsFlux)
        assertTrue(Meteo.enCours(apres, id, jour18).none { it.jour == jour18 })
    }

    @Test
    fun laCouleurLaPlusForteParJourEtPhenomene() {
        val a = listOf(annonce("vigilance-66-2026-12-18-2-jaune"), annonce("vigilance-66-2026-12-18-2-rouge"))
        assertEquals(listOf(CouleurMeteo.ROUGE), Meteo.enCours(a, id, jour18).map { it.couleur })
    }

    @Test
    fun sansPlagesEtGuidInattendu() {
        assertNull(Meteo.lire(annonce("vigilance-66-2026-12-18-1-orange", "Pyrénées-Orientales. Source : Météo-France, bulletin du 18/12/2026 à 16 h."))!!.plages)
        assertNull(Meteo.lire(annonce("vigilance-66-2026-12-18-1-vert")))
        assertNull(Meteo.lire(annonce("autre-chose")))
    }
}
