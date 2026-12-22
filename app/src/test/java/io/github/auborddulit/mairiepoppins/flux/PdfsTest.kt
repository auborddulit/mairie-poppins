package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PdfsTest {
    @get:Rule
    val dossier = TemporaryFolder()

    @Test
    fun noms() {
        assertEquals("Affiche loto", Pdfs.nom("https://www.fillols.fr/medias/affiche-loto.pdf"))
        assertEquals(
            "Pv conseil municipal du 09 juin 2026 à 17h30 (1)",
            Pdfs.nom("https://www.fillols.fr/userdata/files/pv%20conseil%20municipal%20du%2009%20juin%202026%20%C3%A0%2017h30%20(1).pdf"),
        )
        assertEquals("Calendrier 2027", Pdfs.nom("https://exemple.fr/calendrier_2027.PDF?v=2"))
    }

    @Test
    fun reconnaitUnPdf() {
        assertTrue(Pdfs.estUnPdf("%PDF-1.7\n...".toByteArray()))
        assertFalse(Pdfs.estUnPdf("<!DOCTYPE html><html>".toByteArray()))
    }

    @Test
    fun telechargeAuToucherEtGarde() = ServeurDEssai().use { s ->
        s.reponses["/a.pdf"] = { ServeurDEssai.Reponse(200, "%PDF-1.4 essai".toByteArray()) }
        s.reponses["/page.pdf"] = { ServeurDEssai.Reponse(200, "<html>erreur</html>".toByteArray()) }
        val pdfs = Pdfs(dossier.root, Telechargeur(userAgent("0.1.1"), 5_000))
        val f = pdfs.telecharger(s.adresse("/a.pdf"))!!
        assertEquals("%PDF-1.4 essai", f.readText())
        pdfs.telecharger(s.adresse("/a.pdf"))
        assertEquals("déjà là : pas de seconde demande", 1, s.requetes.size)
        assertNull("une page d'erreur n'est pas un PDF", pdfs.telecharger(s.adresse("/page.pdf")))
        assertNull(pdfs.telecharger(s.adresse("/absent.pdf")))
    }

    @Test
    fun `un PDF téléchargé est marqué gardé pendant une semaine`() = ServeurDEssai().use { s ->
        s.reponses["/a.pdf"] = { ServeurDEssai.Reponse(200, "%PDF-1.4 essai".toByteArray()) }
        s.reponses["/page.pdf"] = { ServeurDEssai.Reponse(200, "<html>erreur</html>".toByteArray()) }
        val pdfs = Pdfs(dossier.root, Telechargeur(userAgent("0.1.1"), 5_000))
        val a = s.adresse("/a.pdf")
        val autre = s.adresse("/b.pdf")
        // Rien n'est gardé tant que rien n'a été téléchargé.
        pdfs.relire()
        assertFalse(pdfs.estGarde(a, pdfs.gardes.value))
        pdfs.telecharger(a)
        assertTrue("la coche vient dès la fin du téléchargement", pdfs.estGarde(a, pdfs.gardes.value))
        assertFalse(pdfs.estGarde(autre, pdfs.gardes.value))
        // Ce qui n'est pas un PDF n'est pas gardé.
        pdfs.telecharger(s.adresse("/page.pdf"))
        assertFalse(pdfs.estGarde(s.adresse("/page.pdf"), pdfs.gardes.value))
        // Une autre copie de l'appli (un autre écran) retrouve la coche en relisant le dossier.
        val relu = Pdfs(dossier.root, Telechargeur(userAgent("0.1.1"), 5_000))
        assertFalse("pas avant d'avoir regardé le dossier", relu.estGarde(a, relu.gardes.value))
        relu.relire()
        assertTrue(relu.estGarde(a, relu.gardes.value))
        // Après une semaine, le PDF sera effacé au prochain téléchargement : plus de coche.
        relu.relire(System.currentTimeMillis() + 8L * 24 * 3600 * 1000)
        assertFalse(relu.estGarde(a, relu.gardes.value))
    }
}
