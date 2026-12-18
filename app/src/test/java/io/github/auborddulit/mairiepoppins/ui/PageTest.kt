package io.github.auborddulit.mairiepoppins.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageTest {
    @Test
    fun pileGardeeEnTexte() {
        listOf(Page(Ecran.ACCUEIL), Page(Ecran.ANNONCE, "catllar:https://catllar.fr/?p=1|2"), Page(Ecran.A_PROPOS)).forEach {
            assertEquals(it, Page.depuisTexte(it.enTexte()))
        }
    }

    @Test
    fun siteLisible() {
        assertEquals("fillols.fr", site("https://www.fillols.fr/loto/calendrier/fr"))
        assertEquals("catllar.fr", site("https://catllar.fr/?p=1"))
    }
}
