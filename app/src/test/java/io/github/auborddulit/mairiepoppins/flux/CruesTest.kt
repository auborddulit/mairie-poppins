package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.time.LocalDateTime
import java.time.ZoneId

class CruesTest {
    private val paris = ZoneId.of("Europe/Paris")
    private fun ms(annee: Int, mois: Int, jour: Int, h: Int, min: Int = 0) =
        LocalDateTime.of(annee, mois, jour, h, min).atZone(paris).toInstant().toEpochMilli()

    /** Le flux d'exemple, lu puis rangé comme le fait la vérification. */
    private fun annonces(): List<Annonce> {
        val lues = LecteurFlux.lire(KXmlParser(), javaClass.getResourceAsStream("/flux/crues-tet.xml")!!, Sources.CRUES_TET.adresseFlux!!)
        return Fusion.fusionner(emptyList(), Sources.CRUES_TET.id, lues, ms(2026, 12, 18, 12), premiereLecture = false)
    }

    private fun annonce(id: String, titre: String = "", texte: String = "", date: Long = ms(2026, 12, 18, 11)) =
        Annonce(id = "crues-tet:$id", source = "crues-tet", titre = titre, lien = "", date = date, vueLe = date, extrait = texte)

    @Test
    fun laCouleurEtLHeureViennentDuGuid() {
        val e = Crues.etat(annonces(), Sources.CRUES_TET.id)
        assertEquals(CouleurCrues.JAUNE, e.couleur)
        assertTrue(e.couleur.enVigilance)
        assertEquals(ms(2026, 12, 18, 10), e.depuis)
        assertEquals("Crues de la Têt : vigilance jaune", e.annonce?.titre)
    }

    @Test
    fun laHauteurEstLueDansLeTexte() {
        val h = Crues.etat(annonces(), Sources.CRUES_TET.id).hauteur!!
        assertEquals("Marquixanes", h.station)
        assertEquals(1.42, h.metres, 0.0001)
        assertEquals(ms(2026, 12, 18, 9, 55), h.mesureeLe)
    }

    @Test
    fun minuitEtHeuresRondes() {
        val a = annonce("crues-tet-vert-202611021600", texte = "Hauteur de la Têt à Marquixanes : 0,31 m le 02/11 à minuit.", date = ms(2026, 11, 2, 17))
        assertEquals(ms(2026, 11, 2, 0), Crues.hauteur(a)!!.mesureeLe)
        val b = annonce("crues-tet-vert-202611021600", texte = "Hauteur de la Têt à Marquixanes : 0,31 m le 02/11 à 16 h.", date = ms(2026, 11, 2, 17))
        assertEquals(ms(2026, 11, 2, 16), Crues.hauteur(b)!!.mesureeLe)
    }

    @Test
    fun uneMesureDuTrenteEtUnDecembreLueLePremierJanvier() {
        val a = annonce("crues-tet-jaune-202701010100", texte = "Hauteur de la Têt à Marquixanes : 1,10 m le 31/12 à 23 h 55.", date = ms(2027, 1, 1, 1))
        assertEquals(ms(2026, 12, 31, 23, 55), Crues.hauteur(a)!!.mesureeLe)
    }

    @Test
    fun sansChangementCEstLeVert() {
        val e = Crues.etat(emptyList(), Sources.CRUES_TET.id)
        assertEquals(CouleurCrues.VERT, e.couleur)
        assertFalse(e.couleur.enVigilance)
        assertNull(e.depuis)
        assertNull(e.hauteur)
    }

    @Test
    fun leRetourAuVertEstLeDernierChangement() {
        val e = Crues.etat(annonces().filter { "jaune" !in it.id }, Sources.CRUES_TET.id)
        assertEquals(CouleurCrues.VERT, e.couleur)
        assertEquals(ms(2026, 11, 2, 16), e.depuis)
    }

    @Test
    fun unGuidInattenduSeLitParLeTitre() {
        val a = annonce("autre-chose", titre = "Crues de la Têt : vigilance rouge")
        assertEquals(CouleurCrues.ROUGE, Crues.couleur(a))
        assertEquals(a.date, Crues.depuis(a))
        assertNull(Crues.couleur(annonce("autre-chose", titre = "Sans rapport")))
    }

    @Test
    fun lesAutresSourcesNeComptentPas() {
        val a = annonces().map { it.copy(source = "fillols") }
        assertEquals(CouleurCrues.VERT, Crues.etat(a, Sources.CRUES_TET.id).couleur)
    }
}
