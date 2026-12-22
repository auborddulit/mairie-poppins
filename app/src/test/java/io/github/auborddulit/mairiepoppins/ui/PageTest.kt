package io.github.auborddulit.mairiepoppins.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageTest {
    @Test
    fun pileGardeeEnTexte() {
        listOf(Page(Ecran.ACCUEIL), Page(Ecran.ANNONCE, "catllar:https://catllar.fr/?p=1|2"), Page(Ecran.A_PROPOS), Page(Ecran.SOURCE, "fillols"),
            Page(Ecran.ADRESSE_FLUX, "cc-conflent-canigo"), Page(Ecran.IMAGE, "https://exemple.fr/affiche.jpg?l=720|h=1018")).forEach {
            assertEquals(it, Page.depuisTexte(it.enTexte()))
        }
    }

    /** Deux écrans de la pile n'ont jamais la même clé : chacun garde son défilement, son filtre et sa recherche à lui. */
    @Test
    fun chaqueEcranDeLaPileASaCleDEtat() {
        val pile = listOf(Page(Ecran.ACCUEIL), Page(Ecran.SOURCES), Page(Ecran.SOURCE, "fillols"), Page(Ecran.DOCUMENTS, "fillols"),
            Page(Ecran.SOURCE, "fillols"))
        val cles = pile.mapIndexed { rang, page -> page.cleDEtat(rang) }
        assertEquals(pile.size, cles.toSet().size)
        // La même page à la même place retrouve la même clé (et donc son état) après un retour.
        assertEquals(cles[2], Page(Ecran.SOURCE, "fillols").cleDEtat(2))
    }

    @Test
    fun siteLisible() {
        assertEquals("fillols.fr", site("https://www.fillols.fr/loto/calendrier/fr"))
        assertEquals("catllar.fr", site("https://catllar.fr/?p=1"))
    }

    @Test
    fun adresseSansSchema() {
        assertEquals("auborddulit.github.io/flux-conflent/fillols.xml", sansSchema("https://auborddulit.github.io/flux-conflent/fillols.xml"))
        assertEquals("exemple.fr/flux", sansSchema("http://exemple.fr/flux"))
    }
}
