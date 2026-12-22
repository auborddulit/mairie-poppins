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

    private fun annonceDe(source: Source, guid: String, titre: String = "") =
        Annonce(id = source.id + ":" + guid, source = source.id, titre = titre, lien = "", date = 0, vueLe = 0)

    @Test
    fun `seules les alertes orange et rouge ont une notification forte`() {
        val meteo = Sources.VIGILANCE_66
        assertEquals(Niveau.ORANGE, niveauDe(meteo, annonceDe(meteo, "vigilance-66-2026-12-18-1-orange")))
        assertTrue(notificationForte(meteo, annonceDe(meteo, "vigilance-66-2026-12-18-1-orange")))
        assertTrue(notificationForte(meteo, annonceDe(meteo, "vigilance-66-2026-12-18-2-rouge")))
        assertFalse("le jaune reste discret", notificationForte(meteo, annonceDe(meteo, "vigilance-66-2026-12-18-2-jaune")))

        val crues = Sources.CRUES_TET
        assertTrue(notificationForte(crues, annonceDe(crues, "crues-tet-orange-202612181000")))
        assertTrue(notificationForte(crues, annonceDe(crues, "crues-tet-rouge-202612181000")))
        assertFalse(notificationForte(crues, annonceDe(crues, "crues-tet-jaune-202612181000")))
        assertFalse("la fin d'une vigilance reste discrète", notificationForte(crues, annonceDe(crues, "crues-tet-vert-202612181000")))
        assertNull(niveauDe(crues, annonceDe(crues, "crues-tet-vert-202612181000")))

        val feux = Sources.FEUX_66
        assertTrue("massif en orange", notificationForte(feux, annonceDe(feux, "feux-66-massif-2-20260718")))
        assertTrue("massif en rouge", notificationForte(feux, annonceDe(feux, "feux-66-massif-3-20260718")))
        assertTrue("danger élevé", notificationForte(feux, annonceDe(feux, "feux-66-danger-3-20260718")))
        assertFalse("danger modéré", notificationForte(feux, annonceDe(feux, "feux-66-danger-2-20260718")))
    }

    @Test
    fun `une annonce ordinaire n'est jamais forte, même si son titre parle d'orange`() {
        val mairie = Sources.FILLOLS
        val a = annonceDe(mairie, "vigilance-66-2026-12-18-1-rouge", titre = "Vigilance rouge : fermeture de la mairie")
        assertNull(niveauDe(mairie, a))
        assertFalse(notificationForte(mairie, a))
        // Une entrée d'alerte qu'on ne sait pas lire reste discrète, plutôt que de sonner pour rien.
        assertFalse(notificationForte(Sources.VIGILANCE_66, annonceDe(Sources.VIGILANCE_66, "autre-chose")))
    }
}
