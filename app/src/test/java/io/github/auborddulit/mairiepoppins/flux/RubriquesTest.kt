package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les titres et catégories viennent des vrais flux de flux-conflent (relevés le 18 décembre 2026). */
class RubriquesTest {
    @Test
    fun `annonces de Fillols`() {
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(listOf("Calendrier"), "Rifla del curs de català"))
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(listOf("Calendrier"), "vide grenier 11 octobre 2026"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Calendrier"), "Conseil municipal 15 décembre 2026"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Calendrier"), "conseil municipal"))
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(listOf("Comptes rendus du conseil municipal"), "Séance du 6 octobre"))
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(listOf("Actualités"), "Achats groupés"))
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(emptyList(), "Coupure d'eau mardi"))
    }

    @Test
    fun `documents de Fillols`() {
        assertEquals(Rubrique.CONSEIL, Rubriques.document(listOf("Comptes rendus du conseil municipal"), "Pv conseil municipal du 09 juin 2026 à 17h30"))
        assertEquals(Rubrique.ACTES, Rubriques.document(listOf("Documents officiels et arrêtés"), "019-2026 arrete permanent limitation 30km_h 12.08.2026"))
        assertEquals(Rubrique.ACTES, Rubriques.document(listOf("Documents officiels et arrêtés"), "Fillols rapport sydeel 2024"))
        assertEquals(Rubrique.BULLETIN, Rubriques.document(listOf("La Fulla"), "La Fulla n° 31"))
        // Sans catégorie : le titre suffit.
        assertEquals(Rubrique.CONSEIL, Rubriques.document(emptyList(), "Procès-verbal du conseil"))
        assertEquals(Rubrique.ACTES, Rubriques.document(emptyList(), "Délibération n° 12"))
    }

    @Test
    fun `une source à une seule rubrique range tout dans ses annonces`() {
        val a = Annonce(id = "cc:1", source = Sources.CONFLENT_CANIGO.id, titre = "Conseil communautaire : ordre du jour", lien = "", date = 0, vueLe = 0)
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(Sources.CONFLENT_CANIGO, a))
        assertEquals(listOf(Rubrique.ANNONCES), Sources.CATLLAR.rubriques)
    }

    @Test
    fun `seuls les arrêtés et délibérations ne préviennent pas au départ`() {
        assertFalse(Rubrique.ACTES.prevenirParDefaut)
        assertTrue(Rubrique.entries.filter { it != Rubrique.ACTES }.all { it.prevenirParDefaut })
    }

    @Test
    fun `ce que dit le flux passe avant ce qu'on devine`() {
        // Le type d'abord : une séance du conseil au calendrier.
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(Reperes(rubrique = "agenda", type = "conseil"), listOf("Calendrier"), "Séance publique"))
        // Puis la rubrique, même quand les mots du titre diraient autre chose.
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(Reperes(rubrique = "agenda"), listOf("Divers"), "Veillée des contes"))
        assertEquals(Rubrique.ANNONCES, Rubriques.annonce(Reperes(rubrique = "annonces"), listOf("Calendrier"), "Collecte des encombrants"))
        // Une entrée « documents » sans type, dans un flux d'annonces : devinée comme un document.
        assertEquals(Rubrique.BULLETIN, Rubriques.annonce(Reperes(rubrique = "documents"), listOf("Bulletin municipal"), "Bulletin n° 7"))
        // Sans repères, rien ne change.
        assertEquals(Rubrique.CONSEIL, Rubriques.annonce(Reperes(), listOf("Calendrier"), "Conseil municipal 15 décembre 2026"))
        // Une valeur inconnue est ignorée.
        assertEquals(Rubrique.AGENDA, Rubriques.annonce(Reperes(rubrique = "fetes", type = "divers"), listOf("Calendrier"), "Rifla"))
    }

    @Test
    fun `le type d'un document vient du flux, autres n'est sous aucune puce`() {
        assertEquals(Rubrique.CONSEIL, Rubriques.document(Reperes(type = "conseil"), listOf("Divers"), "Plan du village"))
        assertEquals(Rubrique.ACTES, Rubriques.document(Reperes(type = "deliberations"), emptyList(), "Liste du 19/11/2026"))
        assertEquals(Rubrique.ACTES, Rubriques.document(Reperes(type = "arretes"), emptyList(), "Décision n° 3"))
        assertEquals(Rubrique.BULLETIN, Rubriques.document(Reperes(type = "bulletins"), emptyList(), "Codalet Infos"))
        assertEquals(Rubrique.ACTES, Rubriques.document(Reperes(type = "autres"), listOf("La Fulla"), "Plan du village"))
        assertEquals(null, Rubriques.typeDeDocument(Reperes(type = "autres"), listOf("La Fulla"), "Plan du village"))
        assertEquals(Rubrique.BULLETIN, Rubriques.typeDeDocument(Reperes(), listOf("La Fulla"), "La Fulla n° 31"))
    }
}
