package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FusionTest {
    private val jour = 24L * 3600 * 1000
    private val t0 = 1_800_000_000_000L

    private fun entree(guid: String, date: Long? = t0, titre: String = "Annonce $guid") =
        EntreeLue(guid, titre, "https://exemple.fr/$guid", date, "", null, emptyList())

    @Test
    fun premiereLectureSansNouveau() {
        val a = Fusion.fusionner(emptyList(), "fillols", listOf(entree("a"), entree("b")), t0, premiereLecture = true)
        assertEquals(2, a.size)
        assertTrue(a.all { it.lue })
    }

    @Test
    fun `une annonce lue a la premiere lecture reste de depart`() {
        val avant = Fusion.fusionner(emptyList(), "fillols", listOf(entree("a")), t0, premiereLecture = true)
        assertTrue(avant.single().deDepart)
        val apres = Fusion.fusionner(avant, "fillols", listOf(entree("b", t0 + jour), entree("a")), t0 + jour, false)
        assertEquals(listOf(false, true), apres.map { it.deDepart })
    }

    @Test
    fun lesSuivantesSontNouveau() {
        val avant = Fusion.fusionner(emptyList(), "fillols", listOf(entree("a")), t0, true)
        val apres = Fusion.fusionner(avant, "fillols", listOf(entree("b", t0 + jour), entree("a")), t0 + jour, false)
        assertEquals(listOf("fillols:b", "fillols:a"), apres.map { it.id })
        assertFalse(apres[0].lue)
        assertTrue(apres[1].lue)
    }

    @Test
    fun gardeLEtatLuEtLaPremiereVue() {
        val avant = Fusion.fusionner(emptyList(), "fillols", listOf(entree("a", null)), t0, false).map { it.copy(lue = true) }
        val apres = Fusion.fusionner(avant, "fillols", listOf(entree("a", null, titre = "Titre corrigé")), t0 + jour, false)
        assertTrue(apres.single().lue)
        assertEquals("Titre corrigé", apres.single().titre)
        assertEquals(t0, apres.single().date)
        assertEquals(t0, apres.single().vueLe)
    }

    @Test
    fun gardeLeTexteLuSurLaPage() {
        val avant = Fusion.fusionner(emptyList(), "fillols", listOf(entree("a")), t0, true)
            .map { it.copy(textePage = listOf(Paragraphe("Texte entier"))) }
        val memePage = Fusion.fusionner(avant, "fillols", listOf(entree("a")), t0 + jour, false)
        assertEquals(listOf(Paragraphe("Texte entier")), memePage.single().textePage)
        val autrePage = Fusion.fusionner(avant, "fillols", listOf(entree("a").copy(lien = "https://exemple.fr/ailleurs")), t0 + jour, false)
        assertEquals(null, autrePage.single().textePage)
    }

    @Test
    fun uneAnnonceSortieDuFluxResteQuatreVingtDixJours() {
        val avant = Fusion.fusionner(emptyList(), "fillols", listOf(entree("vieille", t0 - 100 * jour), entree("recente", t0 - 10 * jour)), t0, true)
        val apres = Fusion.fusionner(avant, "fillols", emptyList(), t0, false)
        assertEquals(listOf("fillols:recente"), apres.map { it.id })
    }

    @Test
    fun uneAnnonceSortieDuFluxEstMarquee() {
        val avant = Fusion.fusionner(emptyList(), "meteo", listOf(entree("a"), entree("b")), t0, true)
        assertFalse(avant.any { it.horsFlux })
        val apres = Fusion.fusionner(avant, "meteo", listOf(entree("b")), t0 + jour, false)
        assertTrue(apres.single { it.id == "meteo:a" }.horsFlux)
        assertFalse(apres.single { it.id == "meteo:b" }.horsFlux)
        // De retour dans le flux : plus marquée.
        assertFalse(Fusion.fusionner(apres, "meteo", listOf(entree("a")), t0 + 2 * jour, false).single { it.id == "meteo:a" }.horsFlux)
    }

    @Test
    fun neTouchePasAuxAutresSources() {
        val cc = Fusion.fusionner(emptyList(), "cc", listOf(entree("x")), t0, true)
        val tout = Fusion.fusionner(cc, "fillols", listOf(entree("x", t0 + 1)), t0, true)
        assertEquals(setOf("cc:x", "fillols:x"), tout.map { it.id }.toSet())
    }

    @Test
    fun doublonsEtMaximum() {
        val lues = (1..150).map { entree("e$it", t0 - it * 1000L) } + entree("e1")
        val a = Fusion.fusionner(emptyList(), "fillols", lues, t0, true)
        assertEquals(Fusion.MAXIMUM_PAR_SOURCE, a.size)
        assertEquals("fillols:e1", a.first().id)
    }

    @Test
    fun verificationALOuverture() {
        assertTrue(Fusion.doitVerifierALOuverture(null, t0))
        assertFalse(Fusion.doitVerifierALOuverture(t0 - 2 * 3600_000, t0))
        assertTrue(Fusion.doitVerifierALOuverture(t0 - 3 * 3600_000, t0))
        // Horloge du téléphone revenue en arrière : on vérifie.
        assertTrue(Fusion.doitVerifierALOuverture(t0 + jour, t0))
    }
}
