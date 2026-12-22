package io.github.auborddulit.mairiepoppins.maj

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MiseAJourTest {
    private val paris = ZoneId.of("Europe/Paris")
    private fun a(jour: Int, heure: Int) = LocalDateTime.of(2026, 12, jour, heure, 0).atZone(paris).toInstant().toEpochMilli()
    private val version = NouvelleVersion("0.1.64", null, "", "MairiePoppins.apk", "", 1, "")

    @Test
    fun uneRechercheParVingtQuatreHeures() {
        assertTrue("jamais cherchée", rechercheDue(0, a(22, 10)))
        assertFalse(rechercheDue(a(22, 10), a(22, 11)))
        assertFalse(rechercheDue(a(22, 10), a(23, 9)))
        assertTrue(rechercheDue(a(22, 10), a(23, 10)))
        assertTrue("l'horloge du téléphone a reculé", rechercheDue(a(25, 10), a(22, 10)))
    }

    @Test
    fun laCarteDuFil() {
        val etat = EtatMiseAJour(automatique = true, nouvelle = version)
        assertTrue(etat.carteAMontrer(a(22, 10), paris))
        assertFalse("rien de nouveau", etat.copy(nouvelle = null).carteAMontrer(a(22, 10), paris))
        assertFalse("recherche automatique coupée", etat.copy(automatique = false).carteAMontrer(a(22, 10), paris))
    }

    @Test
    fun plusTardVautJusquAuLendemain() {
        val etat = EtatMiseAJour(automatique = true, nouvelle = version, reporteeLe = a(22, 23))
        assertFalse(etat.carteAMontrer(a(22, 23), paris))
        assertTrue(etat.carteAMontrer(a(23, 7), paris))
    }

    @Test
    fun ignorerNeVautQuePourCetteVersion() {
        val etat = EtatMiseAJour(automatique = true, nouvelle = version, ignoree = "0.1.64")
        assertFalse(etat.carteAMontrer(a(22, 10), paris))
        assertTrue(etat.copy(nouvelle = version.copy(numero = "0.1.65")).carteAMontrer(a(22, 10), paris))
    }

    @Test
    fun provenance() {
        val moi = "io.github.auborddulit.mairiepoppins"
        assertEquals(Provenance.Magasin("Obtainium"), Provenance.de("dev.imranr.obtainium", false, moi))
        assertEquals(Provenance.Magasin("Obtainium"), Provenance.de("dev.imranr.obtainium.fdroid", false, moi))
        assertEquals(Provenance.Magasin("F-Droid"), Provenance.de("org.fdroid.fdroid", true, moi))
        assertEquals("un magasin inconnu", Provenance.Magasin(null), Provenance.de("org.exemple.magasin", true, moi))
        assertEquals("un APK touché dans le navigateur", Provenance.ALaMain, Provenance.de("com.google.android.packageinstaller", false, moi))
        assertEquals(Provenance.ALaMain, Provenance.de("com.android.packageinstaller", false, moi))
        assertEquals("l'appli s'est mise à jour elle-même", Provenance.ALaMain, Provenance.de(moi, false, moi))
        assertEquals(Provenance.ALaMain, Provenance.de(null, false, moi))
    }
}
