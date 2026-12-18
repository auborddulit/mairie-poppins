package io.github.auborddulit.mairiepoppins.notif

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Memoire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CreneauxTest {
    private val zone = ZoneId.of("Europe/Paris")
    private fun t(jour: Int, heure: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, jour, heure, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `le dernier créneau est le plus récent de 8 h, 12 h, 18 h et 21 h`() {
        assertEquals(t(18, 8), Creneaux.dernier(t(18, 8), zone))
        assertEquals(t(18, 8), Creneaux.dernier(t(18, 11, 59), zone))
        assertEquals(t(18, 12), Creneaux.dernier(t(18, 12, 30), zone))
        assertEquals(t(18, 21), Creneaux.dernier(t(18, 23, 50), zone))
    }

    @Test
    fun `avant 8 h, le dernier créneau est celui de 21 h la veille`() {
        assertEquals(t(17, 21), Creneaux.dernier(t(18, 7, 59), zone))
        assertEquals(t(31, 21), Creneaux.dernier(LocalDateTime.of(2027, 1, 1, 3, 0).atZone(zone).toInstant().toEpochMilli(), zone))
    }

    @Test
    fun `vérifier seulement si rien n'a été vu depuis le dernier créneau`() {
        assertTrue(Creneaux.aVerifier(null, t(18, 9), zone))
        assertTrue(Creneaux.aVerifier(t(18, 7, 50), t(18, 8, 10), zone))
        assertFalse(Creneaux.aVerifier(t(18, 8, 5), t(18, 9), zone))
        // Une vérification faite en ouvrant l'appli compte aussi.
        assertFalse(Creneaux.aVerifier(t(18, 12, 40), t(18, 17, 59), zone))
        assertTrue(Creneaux.aVerifier(t(18, 12, 40), t(18, 18, 1), zone))
    }

    @Test
    fun `une heure du téléphone revenue en arrière fait vérifier`() {
        assertTrue(Creneaux.aVerifier(t(19, 9), t(18, 9), zone))
    }

    @Test
    fun `le passage à l'heure d'été ne casse rien`() {
        val avant = LocalDateTime.of(2027, 3, 28, 1, 30).atZone(zone).toInstant().toEpochMilli()
        val apres = LocalDateTime.of(2027, 3, 28, 9, 0).atZone(zone).toInstant().toEpochMilli()
        assertTrue(Creneaux.aVerifier(avant, apres, zone))
    }
}

class AnnoncesANotifierTest {
    private fun annonce(id: String, source: String = "fillols", lue: Boolean = false) =
        Annonce(id = id, source = source, titre = "Titre $id", lien = "https://exemple.fr/$id", date = 0, vueLe = 0, lue = lue)

    @Test
    fun `seules les nouvelles annonces non lues des sources à cloche sont notifiées`() {
        val avant = Memoire(annonces = listOf(annonce("fillols:1")))
        val apres = Memoire(
            annonces = listOf(
                annonce("fillols:1"),
                annonce("fillols:2"),
                annonce("fillols:3", lue = true),
                annonce("catllar:1", source = "catllar"),
            ),
        )
        val ids = annoncesANotifier(avant, apres) { it == "fillols" }.map { it.id }
        assertEquals(listOf("fillols:2"), ids)
    }

    @Test
    fun `rien au premier lancement`() {
        // À la première lecture d'une source, la fusion range ses annonces comme lues.
        val apres = Memoire(annonces = listOf(annonce("fillols:1", lue = true), annonce("fillols:2", lue = true)))
        assertTrue(annoncesANotifier(Memoire(), apres) { true }.isEmpty())
    }

    @Test
    fun `une annonce déjà connue n'est pas notifiée deux fois`() {
        val m = Memoire(annonces = listOf(annonce("fillols:1")))
        assertTrue(annoncesANotifier(m, m) { true }.isEmpty())
    }
}
