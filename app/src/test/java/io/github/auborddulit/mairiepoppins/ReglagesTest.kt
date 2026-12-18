package io.github.auborddulit.mairiepoppins

import io.github.auborddulit.kit.Accent
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglagesTest {
    @Test
    fun accentParDefautPrune() {
        assertEquals(Accent.PRUNE, accentDepuisCle(null))
    }

    @Test
    fun accentEnregistreGarde() {
        assertEquals(Accent.SYSTEME, accentDepuisCle("systeme"))
        assertEquals(Accent.VERT, accentDepuisCle("vert"))
    }

    @Test
    fun accentDisparuDevientSysteme() {
        assertEquals(Accent.SYSTEME, accentDepuisCle("framboise"))
    }

    @Test
    fun langueDepuisEtiquettes() {
        assertEquals(Langue.SYSTEME, Langue.depuisEtiquettes(""))
        assertEquals(Langue.SYSTEME, Langue.depuisEtiquettes(null))
        assertEquals(Langue.FRANCAIS, Langue.depuisEtiquettes("fr"))
        assertEquals(Langue.FRANCAIS, Langue.depuisEtiquettes("fr-FR,en-US"))
        assertEquals(Langue.ANGLAIS, Langue.depuisEtiquettes("en-GB"))
        assertEquals(Langue.SYSTEME, Langue.depuisEtiquettes("ca-ES"))
    }
}
