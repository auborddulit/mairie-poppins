package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AussiTest {
    private val maintenant = LocalDate.of(2026, 12, 18).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val jour = 24L * 3600 * 1000

    @Test
    fun `les événements de la semaine et les documents arrivés ces 7 jours`() {
        val m = Memoire(
            annonces = listOf(
                Annonce(id = "fillols:1", source = "fillols", titre = "Concert", lien = "", date = 0, vueLe = 0, extrait = "Le 19/12/2026. x", categories = listOf("Calendrier")),
                Annonce(id = "fillols:2", source = "fillols", titre = "Vœux", lien = "", date = 0, vueLe = 0, extrait = "Le 09/01/2027. x", categories = listOf("Calendrier")),
            ),
            documents = mapOf(
                "fillols" to listOf(
                    Document("Pv récent", "https://exemple.fr/a.pdf", maintenant, nouveauLe = maintenant - jour),
                    Document("Pv ancien", "https://exemple.fr/b.pdf", maintenant, nouveauLe = maintenant - 9 * jour),
                    Document("Pv de la première lecture", "https://exemple.fr/c.pdf", maintenant, nouveauLe = null),
                ),
            ),
        )
        val aussi = aussiCetteSemaine(m, listOf(Sources.FILLOLS), maintenant)!!
        assertEquals(listOf("Concert"), aussi.evenements.map { it.annonce.titre })
        assertEquals(listOf("Pv récent"), aussi.documents.map { it.document.titre })
        // Une source qui n'est pas suivie ne compte pas.
        assertNull(aussiCetteSemaine(m, listOf(Sources.CATLLAR), maintenant))
    }
}
