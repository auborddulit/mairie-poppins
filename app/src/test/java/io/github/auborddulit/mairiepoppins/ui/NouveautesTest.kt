package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.Visite
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Lot 5 : le point des onglets et « Nouveau » sur les documents, d'après les visites de l'onglet. */
class NouveautesTest {
    private val aujourdhui = LocalDate.of(2026, 12, 18)

    private fun document(titre: String, nouveauLe: Long?) = Document(titre, "https://exemple.fr/$titre.pdf", 0, nouveauLe = nouveauLe)

    private val documents = Memoire(
        documents = mapOf(
            "fillols" to listOf(document("arrivé à 150", 150), document("arrivé à 250", 250), document("de la première lecture", null)),
        ),
    )

    @Test
    fun `une visite éteint le point et garde Nouveau jusqu'à la suivante`() {
        val avant = Visite(vuLe = 100, vuAvant = 50)
        val pendant = avant.ouvrir(300)
        assertEquals(Visite(vuLe = 300, vuAvant = 100), pendant)
        // Quitter l'onglet : ce qui est arrivé pendant qu'on le regardait est vu, sans toucher à « Nouveau ».
        assertEquals(Visite(vuLe = 400, vuAvant = 100), pendant.quitter(400))
        // Avant toute visite, rien n'est nouveau ; la première ne marque rien non plus.
        val jamais = Visite(Long.MAX_VALUE, Long.MAX_VALUE)
        assertEquals(Visite(vuLe = 300, vuAvant = 300), jamais.ouvrir(300))
    }

    @Test
    fun `le point de Documents s'allume pour un document arrivé depuis la dernière visite`() {
        val suivies = listOf(Sources.FILLOLS)
        assertTrue(pointDocuments(documents, suivies, Visite(vuLe = 200, vuAvant = 100)))
        assertFalse(pointDocuments(documents, suivies, Visite(vuLe = 300, vuAvant = 200)))
        // Une source qui n'est pas suivie ne compte pas ; avant toute visite, rien ne s'allume.
        assertFalse(pointDocuments(documents, listOf(Sources.CATLLAR), Visite(vuLe = 0, vuAvant = 0)))
        assertFalse(pointDocuments(documents, suivies, Visite(Long.MAX_VALUE, Long.MAX_VALUE)))
    }

    @Test
    fun `Nouveau marque ce qui est arrivé depuis la visite d'avant, le dernier arrivé en tête`() {
        val tous = documentsSuivis(documents, listOf(Sources.FILLOLS))
        val visite = Visite(vuLe = 300, vuAvant = 100)
        assertEquals(listOf("arrivé à 250", "arrivé à 150"), documentsNouveaux(tous, visite).map { it.document.titre })
        // À la visite suivante, plus rien n'est nouveau.
        assertEquals(emptyList<DocumentDe>(), documentsNouveaux(tous, visite.ouvrir(500)))
        // Un document de la première lecture d'un flux n'est jamais nouveau.
        assertFalse(document("x", null).estNouveau(Visite(0, 0)))
    }

    @Test
    fun `les nouveaux documents sont en tête, sauf pendant une recherche`() {
        val tous = documentsSuivis(documents, listOf(Sources.FILLOLS))
        val visite = Visite(vuLe = 300, vuAvant = 200)
        val (enTete, parAnnee) = enTeteEtParAnnee(tous, visite, "")
        assertEquals(listOf("arrivé à 250"), enTete.map { it.document.titre })
        // Il n'est pas répété plus bas, dans son année.
        assertEquals(setOf("arrivé à 150", "de la première lecture"), parAnnee.flatMap { it.second }.map { it.document.titre }.toSet())
        // Pendant une recherche, chacun reste à sa place.
        val (enTeteCherche, parAnneeCherche) = enTeteEtParAnnee(tous, visite, "arrivé")
        assertEquals(emptyList<DocumentDe>(), enTeteCherche)
        assertEquals(3, parAnneeCherche.sumOf { it.second.size })
    }

    @Test
    fun `le point de l'Agenda s'allume pour un événement à venir arrivé depuis la dernière visite`() {
        fun evenement(id: String, vueLe: Long, lue: Boolean = false, deDepart: Boolean = false, jour: String = "19/12/2026") = Annonce(
            id = "fillols:$id", source = "fillols", titre = id, lien = "", date = 0, vueLe = vueLe, extrait = "Le $jour. x",
            categories = listOf("Calendrier"), lue = lue, deDepart = deDepart,
        )
        val suivies = listOf(Sources.FILLOLS)
        val visite = Visite(vuLe = 200, vuAvant = 100)
        fun point(vararg annonces: Annonce) = pointAgenda(Memoire(annonces = annonces.toList()), suivies, visite, aujourdhui)
        assertTrue(point(evenement("concert", vueLe = 250)))
        // Déjà là à la dernière visite, déjà ouvert, déjà publié quand on s'est mis à suivre, ou passé : pas de point.
        assertFalse(point(evenement("ancien", vueLe = 150)))
        assertFalse(point(evenement("ouvert", vueLe = 250, lue = true)))
        assertFalse(point(evenement("de départ", vueLe = 250, deDepart = true)))
        assertFalse(point(evenement("passé", vueLe = 250, jour = "06/12/2026")))
        // Une source qui n'est pas suivie ne compte pas.
        assertFalse(pointAgenda(Memoire(annonces = listOf(evenement("concert", vueLe = 250))), listOf(Sources.CATLLAR), visite, aujourdhui))
    }
}
