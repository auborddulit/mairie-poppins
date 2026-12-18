package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.jsoup.Jsoup

class PageOrigineTest {
    private fun annonce(lien: String, titre: String, texte: String = "") = Annonce(
        id = "fillols:x", source = "fillols", titre = titre, lien = lien, date = 0, vueLe = 0,
        texte = if (texte.isEmpty()) emptyList() else listOf(Paragraphe(texte)),
    )

    private fun page(nom: String, adresse: String) = Jsoup.parse(String(ressource(nom)), adresse)

    @Test
    fun evenementDuCalendrier() {
        val lien = "https://www.fillols.fr/loto/calendrier/fr"
        val a = annonce(lien, "Loto de l'association, samedi 9 janvier à la salle des fêtes", "Le 09/01/2027. Ouverture des portes à 20 h.")
        val p = PageOrigine.extraire(page("fillols-page-calendrier.html", lien), a)!!
        assertEquals(
            listOf(
                "Le 09/01/2027.",
                "Ouverture des portes à 20\u00A0h. Nombreux lots, buvette et pâtisseries maison.",
                "Réservations : comite@exemple.fr ou la mairie.",
                "Carton : 3\u00A0€", "Plaque de 6 : 15\u00A0€", "Affiche",
            ),
            p.map { it.texte },
        )
        assertEquals(listOf("mailto:comite@exemple.fr", "https://www.fillols.fr/contact/la-mairie/fr"), p[2].liens.map { it.adresse })
        assertTrue(p[3].puce)
    }

    @Test
    fun actualite() {
        val lien = "https://www.fillols.fr/actualites/accueil/fr"
        val a = annonce(lien, "Coupure d'eau mardi 22 décembre, de 9 h à 12 h")
        val p = PageOrigine.extraire(page("fillols-page-actualite.html", lien), a)!!
        assertEquals(
            listOf("Travaux sur le réseau, route du Col. Pensez à faire des réserves.", "Le service des eaux remercie chacun de sa patience."),
            p.map { it.texte },
        )
    }

    @Test
    fun laPageParleDAutreChose() {
        val lien = "https://www.fillols.fr/actualites/accueil/fr"
        assertNull(PageOrigine.extraire(page("fillols-page-actualite.html", lien), annonce(lien, "Marché de Noël")))
        assertNull(PageOrigine.extraire(page("pas-un-flux.html", lien), annonce(lien, "Marché de Noël")))
    }

    @Test
    fun lectureParLeReseau() = ServeurDEssai().use { s ->
        s.reponses["/loto/calendrier/fr"] = { ServeurDEssai.Reponse(200, ressource("fillols-page-calendrier.html")) }
        val po = PageOrigine(Telechargeur(userAgent("0.1.1"), 5_000))
        val r = po.lire(annonce(s.adresse("/loto/calendrier/fr"), "Loto"))
        assertTrue(r is LecturePage.Lue)
        assertEquals("MairiePoppins/0.1.1", s.requetes.single().userAgent)
        // Page absente (404) : le site ne la donne pas.
        assertEquals(LecturePage.SiteMuet, po.lire(annonce(s.adresse("/absent/calendrier/fr"), "Loto")))
        // La page répond, mais l'événement n'y est plus.
        s.reponses["/fini/calendrier/fr"] = { ServeurDEssai.Reponse(200, ressource("fillols-page-calendrier.html")) }
        assertEquals(LecturePage.Illisible, po.lire(annonce(s.adresse("/fini/calendrier/fr"), "Vide-grenier de printemps")))
    }

    @Test
    fun comparaison() {
        assertEquals("coupure d eau 9 h", PageOrigine.normal("Coupure d’eau — 9\u00A0h !"))
    }
}
