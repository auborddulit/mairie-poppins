package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Images
import io.github.auborddulit.mairiepoppins.flux.Paragraphe
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lot 6 : l'affiche en grand, et le gros bouton vers le site seulement quand le texte manque. */
class ImageTest {
    @Test
    fun `une grande image est réduite pour tenir en mémoire, une petite reste entière`() {
        assertEquals(1, Images.echantillon(720, 1018))
        assertEquals(1, Images.echantillon(2048, 1448))
        assertEquals(2, Images.echantillon(2480, 3508))
        assertEquals(4, Images.echantillon(6000, 4000))
        // Le résultat tient toujours dans le côté voulu.
        listOf(1 to 1, 2049 to 10, 10 to 9999, 12000 to 12000).forEach { (l, h) ->
            assertTrue(maxOf(l, h) / Images.echantillon(l, h) <= Images.COTE_MAX)
        }
    }

    @Test
    fun `l'image agrandie ne glisse pas plus loin que son bord`() {
        // Image entière : elle ne bouge pas.
        assertEquals(0f, glissementMax(1f, 380), 0.001f)
        // Deux fois plus grande dans un cadre de 380 : elle dépasse de 190 de chaque côté.
        assertEquals(190f, glissementMax(2f, 380), 0.001f)
        assertEquals(760f, glissementMax(ZOOM_MAX, 380), 0.001f)
        assertEquals(0f, glissementMax(0.5f, 380), 0.001f)
    }

    private fun annonce(source: String, texte: String, complet: Boolean = false, page: List<Paragraphe>? = null) = Annonce(
        id = "$source:1", source = source, titre = "Titre", lien = "https://exemple.fr/1", date = 0, vueLe = 0,
        texte = listOf(Paragraphe(texte)), texteComplet = complet, textePage = page,
    )

    @Test
    fun `le gros bouton vers le site ne reste que si le texte manque ou est coupé`() {
        // La CC ne donne que le début : « La suite se lit sur… » et le gros bouton.
        assertTrue(texteCoupe(annonce("cc-conflent-canigo", "Des ajustements ont été apportés aux jours de collecte…"), Sources.CONFLENT_CANIGO))
        assertTrue(texteCoupe(annonce("cc-conflent-canigo", "Des ajustements ont été apportés..."), Sources.CONFLENT_CANIGO))
        // Un texte qui finit par un point est entier : un simple lien en fin d'écran.
        assertFalse(texteCoupe(annonce("catllar", "Le marché de Noël se tient dimanche."), Sources.CATLLAR))
        // Le flux dit que le texte est entier, même s'il finit par des points de suspension.
        assertFalse(texteCoupe(annonce("catllar", "À suivre…", complet = true), Sources.CATLLAR))
        // Fillols : le texte entier se lit sur la page d'origine, l'extrait coupé n'y change rien.
        assertFalse(texteCoupe(annonce("fillols", "Travaux sur le réseau…"), Sources.FILLOLS))

        assertTrue(texteManque(LecturePageEtat.HORS_LIGNE))
        assertTrue(texteManque(LecturePageEtat.SITE_MUET))
        assertTrue(texteManque(LecturePageEtat.ILLISIBLE))
        assertFalse(texteManque(LecturePageEtat.EN_COURS))
        assertFalse(texteManque(LecturePageEtat.LUE))
        assertFalse(texteManque(LecturePageEtat.INUTILE))
    }
}
