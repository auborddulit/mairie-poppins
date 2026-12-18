package io.github.auborddulit.mairiepoppins.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageTest {
    @Test
    fun pileGardeeEnTexte() {
        listOf(Page(Ecran.ACCUEIL), Page(Ecran.ANNONCE, "catllar:https://catllar.fr/?p=1|2"), Page(Ecran.A_PROPOS), Page(Ecran.SOURCE, "fillols"),
            Page(Ecran.ADRESSE_FLUX, "cc-conflent-canigo")).forEach {
            assertEquals(it, Page.depuisTexte(it.enTexte()))
        }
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
