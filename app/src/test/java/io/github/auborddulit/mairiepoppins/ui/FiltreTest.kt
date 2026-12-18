package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Libelle
import io.github.auborddulit.mairiepoppins.flux.Reperes
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltreTest {
    private fun annonce(source: String) = Annonce(id = "$source:1", source = source, titre = "", lien = "", date = 0, vueLe = 0)

    private val annonces = listOf(
        annonce(Sources.FILLOLS.id), annonce(Sources.VIGILANCE_66.id), annonce(Sources.CONFLENT_CANIGO.id),
        annonce(Sources.FEUX_66.id), annonce(Sources.CRUES_TET.id),
    )

    @Test
    fun toutSansLesAlertes() {
        assertEquals(listOf(Sources.FILLOLS.id, Sources.CONFLENT_CANIGO.id), filtrer(annonces, null).map { it.source })
    }

    @Test
    fun lesAlertesEnsemble() {
        assertEquals(listOf(Sources.VIGILANCE_66.id, Sources.FEUX_66.id, Sources.CRUES_TET.id), filtrer(annonces, FILTRE_ALERTES).map { it.source })
    }

    @Test
    fun uneSource() {
        assertEquals(listOf(Sources.FEUX_66.id), filtrer(annonces, Sources.FEUX_66.id).map { it.source })
    }

    @Test
    fun `le Fil laisse les vieilles annonces de depart et les documents aux autres onglets`() {
        val jour = 24L * 3600 * 1000
        val maintenant = 1_800_000_000_000L
        val recente = Annonce("a:1", Sources.FILLOLS.id, "Coupure d'eau", "", maintenant - 3 * jour, maintenant, deDepart = true)
        val vieille = recente.copy(id = "a:2", date = maintenant - 40 * jour)
        val vieilleSuivie = vieille.copy(id = "a:3", deDepart = false)
        val document = recente.copy(id = "a:4", reperes = Reperes(rubrique = "documents"), pdfs = listOf("https://exemple.fr/pv.pdf"))
        val evenement = recente.copy(id = "a:5", reperes = Reperes(rubrique = "agenda", debut = "2026-12-29"))
        assertEquals(listOf("a:1", "a:3"), auFil(listOf(recente, vieille, vieilleSuivie, document, evenement), maintenant).map { it.id })
    }
}

class RechercheTest {
    @Test
    fun `chaque mot cherche commence un mot du nom, sans accents ni majuscules`() {
        assertTrue(nomTrouve("Villefranche-de-Conflent", "ville"))
        assertTrue(nomTrouve("Villefranche-de-Conflent", "villefranche conf"))
        assertTrue(nomTrouve("Los Masos", "masos"))
        assertTrue(nomTrouve("Fontpédrouse", "FONTPED"))
        assertTrue(nomTrouve("Campôme", "campo"))
        assertTrue(nomTrouve("Office de tourisme Conflent Canigó", "canigo"))
        assertTrue(nomTrouve("Fillols", "  "))
        assertFalse(nomTrouve("Fillols", "llols"))
        assertFalse(nomTrouve("Fillols", "fillols prades"))
    }

    @Test
    fun `ta commune propose les mairies par ordre alphabetique`() {
        val mairie = { id: String, nom: String -> Sources.CATLLAR.copy(id = id, nomCourt = Libelle.Brut(nom)) }
        val sources = Sources.ECRITES + mairie("prades", "Prades") + mairie("eglise", "Église-sur-Têt") +
            Sources.CATLLAR.copy(id = "parc", genre = Genre.TERRITOIRE, nomCourt = Libelle.Brut("Parc"))
        val nom = { s: io.github.auborddulit.mairiepoppins.flux.Source -> (s.nomCourt as? Libelle.Brut)?.texte ?: s.id.replaceFirstChar { it.uppercase() } }
        assertEquals(listOf("Catllar", "Église-sur-Têt", "Fillols", "Prades"), communesProposees(sources, nom, "").map(nom))
        assertEquals(listOf("Église-sur-Têt"), communesProposees(sources, nom, "eglise").map(nom))
        assertEquals(emptyList<String>(), communesProposees(sources, nom, "parc").map(nom))
    }
}
