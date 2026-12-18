package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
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
}
