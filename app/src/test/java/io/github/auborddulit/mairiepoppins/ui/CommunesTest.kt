package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Lot 7 : tenir à 20 communes (la puce « Commune »), et une seule carte de service à la fois en haut du Fil. */
class CommunesTest {
    private fun mairie(id: String) = Sources.FILLOLS.copy(id = id)
    private val alertes = listOf(Sources.VIGILANCE_66, Sources.FEUX_66, Sources.CRUES_TET)

    @Test
    fun `le Fil garde ses puces jusqu'à 4 communes, puis passe à la puce Commune`() {
        val quatre = listOf(Sources.FILLOLS, Sources.CATLLAR, Sources.CONFLENT_CANIGO, mairie("prades"))
        // Les alertes ont leur propre puce : elles ne comptent pas.
        assertFalse(puceCommuneAuFil(quatre + alertes))
        assertTrue(puceCommuneAuFil(quatre + mairie("codalet") + alertes))
        assertFalse(puceCommuneAuFil(emptyList()))
    }

    @Test
    fun `la liste ne propose que les communes suivies qui ont quelque chose`() {
        val suivies = listOf(Sources.FILLOLS, Sources.CATLLAR, Sources.CONFLENT_CANIGO, Sources.VIGILANCE_66)
        // Catllar n'a rien dans cet onglet ; une alerte n'est jamais proposée ; une source qu'on ne suit plus non plus.
        val proposees = communesAyant(suivies, listOf("fillols", "fillols", Sources.CONFLENT_CANIGO.id, Sources.VIGILANCE_66.id, "prades"))
        assertEquals(listOf(Sources.FILLOLS, Sources.CONFLENT_CANIGO), proposees)
        assertEquals(emptyList<Any>(), communesAyant(suivies, emptyList()))
    }

    @Test
    fun `un choix qui n'est plus proposé revient à toutes les communes`() {
        val proposees = listOf(Sources.FILLOLS, Sources.CONFLENT_CANIGO)
        assertEquals(Sources.FILLOLS, communeChoisie("fillols", proposees))
        assertNull(communeChoisie("catllar", proposees))
        assertNull(communeChoisie(null, proposees))
        // Sur le Fil, « Alertes » n'est pas une commune.
        assertNull(communeChoisie(FILTRE_ALERTES, proposees))
    }

    @Test
    fun `les communes sont rangées par nom, sans tenir compte des accents ni des majuscules`() {
        val noms = listOf("Fillols", "Évol", "catllar", "Codalet", "Escaro")
        assertEquals(listOf("catllar", "Codalet", "Escaro", "Évol", "Fillols"), parNom(noms, Locale.FRENCH) { it })
    }

    @Test
    fun `une seule carte de service à la fois, la plus utile d'abord`() {
        assertEquals(CarteDeService.HORS_LIGNE, carteDeService(horsLigne = true, notifications = true, nouvelleVersion = true, sansMairie = true))
        assertEquals(CarteDeService.NOTIFICATIONS, carteDeService(horsLigne = false, notifications = true, nouvelleVersion = true, sansMairie = true))
        assertEquals(CarteDeService.NOUVELLE_VERSION, carteDeService(horsLigne = false, notifications = false, nouvelleVersion = true, sansMairie = true))
        assertEquals(CarteDeService.SANS_MAIRIE, carteDeService(horsLigne = false, notifications = false, nouvelleVersion = false, sansMairie = true))
        assertNull(carteDeService(horsLigne = false, notifications = false, nouvelleVersion = false, sansMairie = false))
    }

    @Test
    fun `un groupe dessiné ligne par ligne garde les coins d'une carte`() {
        val rien = 0.dp
        assertEquals(RoundedCornerShape(16.dp), formeDeLigne(0, 1))
        assertEquals(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = rien, bottomStart = rien), formeDeLigne(0, 3))
        assertEquals(RoundedCornerShape(rien), formeDeLigne(1, 3))
        assertEquals(RoundedCornerShape(topStart = rien, topEnd = rien, bottomEnd = 16.dp, bottomStart = 16.dp), formeDeLigne(2, 3))
    }

    @Test
    fun `les alertes ne sont pas des communes`() {
        assertTrue(alertes.all { it.genre == Genre.ALERTE })
        assertEquals(emptyList<Any>(), communesAyant(alertes, alertes.map { it.id }))
    }
}
