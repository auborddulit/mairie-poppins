package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NiveauTest {
    private val jour = LocalDate.of(2026, 7, 18)
    private val annonce = Annonce(id = "a", source = Sources.FEUX_66.id, titre = "", lien = "", date = 0, vueLe = 0)
    private fun feux(serie: SerieFeux, niveau: Int) = AlerteFeux(serie, niveau, jour, jour, annonce)

    @Test
    fun leJauneEstDiscretLOrangeEtLeRougeSontForts() {
        assertFalse(Niveau.JAUNE.fort)
        assertTrue(Niveau.ORANGE.fort)
        assertTrue(Niveau.ROUGE.fort)
        // L'ordre sert à ranger la carte « Alertes en cours » : la plus forte d'abord.
        assertEquals(listOf(Niveau.ROUGE, Niveau.ORANGE, Niveau.JAUNE), listOf(Niveau.JAUNE, Niveau.ROUGE, Niveau.ORANGE).sortedDescending())
    }

    @Test
    fun laMeteoEtLesCruesGardentLeurCouleur() {
        assertEquals(Niveau.JAUNE, CouleurMeteo.JAUNE.niveau)
        assertEquals(Niveau.ORANGE, CouleurMeteo.ORANGE.niveau)
        assertEquals(Niveau.ROUGE, CouleurMeteo.ROUGE.niveau)
        assertNull(CouleurCrues.VERT.niveau)
        assertEquals(Niveau.JAUNE, CouleurCrues.JAUNE.niveau)
        assertEquals(Niveau.ORANGE, CouleurCrues.ORANGE.niveau)
        assertEquals(Niveau.ROUGE, CouleurCrues.ROUGE.niveau)
    }

    @Test
    fun lesFeuxSuiventLesCouleursOfficielles() {
        // Massif : orange (2), rouge (3). Danger de feux : modéré en jaune, élevé en orange, très élevé en rouge.
        assertEquals(Niveau.ORANGE, feux(SerieFeux.MASSIF, 2).niveauDAlerte)
        assertEquals(Niveau.ROUGE, feux(SerieFeux.MASSIF, 3).niveauDAlerte)
        assertEquals(Niveau.JAUNE, feux(SerieFeux.DANGER, 2).niveauDAlerte)
        assertEquals(Niveau.ORANGE, feux(SerieFeux.DANGER, 3).niveauDAlerte)
        assertEquals(Niveau.ROUGE, feux(SerieFeux.DANGER, 4).niveauDAlerte)
    }

    @Test
    fun lesFeuxDuFilSontOrangeOuRouge() {
        // Ce que le Fil montre pour les feux (« forte ») est toujours orange ou rouge.
        for (serie in SerieFeux.entries) for (n in 2..4) {
            val a = feux(serie, n)
            if (a.forte) assertTrue(a.niveauDAlerte.fort)
        }
    }
}
