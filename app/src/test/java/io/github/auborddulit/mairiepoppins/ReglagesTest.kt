package io.github.auborddulit.mairiepoppins

import io.github.auborddulit.kit.Accent
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglagesTest {
    @Test
    fun accentParDefautSysteme() {
        assertEquals(Accent.SYSTEME, accentDepuisCle(null))
    }

    @Test
    fun accentEnregistreGarde() {
        assertEquals(Accent.SYSTEME, accentDepuisCle("systeme"))
        assertEquals(Accent.SAPIN, accentDepuisCle("sapin"))
    }

    @Test
    fun accentDeLAnciennePaletteRemplace() {
        assertEquals(Accent.TORRENT, accentDepuisCle("sarcelle"))
        assertEquals(Accent.GENTIANE, accentDepuisCle("bleu"))
        assertEquals(Accent.GRENAT, accentDepuisCle("prune"))
        assertEquals(Accent.ABRICOT, accentDepuisCle("cuivre"))
        assertEquals(Accent.GENET, accentDepuisCle("ocre"))
        assertEquals(Accent.SAPIN, accentDepuisCle("vert"))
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

    // « Suivre d'abord » (lot 4) : ce que deviennent d'anciens réglages, où le suivi et la cloche étaient indépendants.
    private val depart = setOf("fillols", "catllar", "cc-conflent-canigo")

    @Test
    fun repriseSansRienAChanger() {
        // Rien d'écrit : les trois sources de départ étaient suivies et à cloche, elles le restent.
        assertEquals(RepriseDuSuivi(emptySet(), emptySet(), emptySet()), repriseDuSuivi(mapOf("theme" to "sombre"), depart))
        // Suivie, cloche coupée à la main : elle reste suivie, sans notifications.
        assertEquals(
            RepriseDuSuivi(emptySet(), emptySet(), emptySet()),
            repriseDuSuivi(mapOf("suivie_prades" to true, "cloche_prades" to false, "cloche_fillols" to false), depart),
        )
    }

    @Test
    fun repriseCeQuiEtaitNotifieSansEtreSuiviEstSuivi() {
        val reprise = repriseDuSuivi(mapOf("suivie_catllar" to false, "cloche_crues-tet" to true, "suivie_crues-tet" to false), depart)
        assertEquals(setOf("catllar", "crues-tet"), reprise.aSuivre)
        assertEquals(emptySet<String>(), reprise.sansNotifications)
    }

    @Test
    fun repriseCeQuiEtaitSuiviSansClocheResteSilencieux() {
        // Suivie par l'interrupteur, cloche jamais touchée (elle était éteinte d'office) : pas de notifications surprises.
        val reprise = repriseDuSuivi(mapOf("suivie_prades" to true), depart)
        assertEquals(setOf("prades"), reprise.sansNotifications)
        assertEquals(emptySet<String>(), reprise.aSuivre)
    }

    @Test
    fun repriseLaClocheEteinteDeCeQuiNEstPasSuiviEstOubliee() {
        // « Ta commune ? » écrivait « non » partout : sans cet oubli, « Suivre » n'allumerait pas les notifications.
        val reprise = repriseDuSuivi(mapOf("suivie_codalet" to false, "cloche_codalet" to false, "cloche_catllar" to false, "suivie_catllar" to false), depart)
        assertEquals(setOf("codalet", "catllar"), reprise.clochesAOublier)
        assertEquals(emptySet<String>(), reprise.aSuivre)
    }
}
