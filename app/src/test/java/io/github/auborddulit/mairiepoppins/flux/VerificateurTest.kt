package io.github.auborddulit.mairiepoppins.flux

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.kxml2.io.KXmlParser
import java.io.File

class VerificateurTest {
    @get:Rule
    val dossier = TemporaryFolder()

    private val heure = 3600_000L
    private var maintenant = 1_800_000_000_000L
    private val adresses = mutableMapOf<String, String>()

    private fun verificateur(depot: Depot) = Verificateur(
        depot = depot,
        telechargeur = Telechargeur(userAgent("0.1.1"), delaiMs = 5_000),
        nouveauLecteurXml = { KXmlParser() },
        adresse = { adresses.getValue(it.id) },
        horloge = { maintenant },
    )

    private fun ServeurDEssai.sert(chemin: String, fichier: String) {
        reponses[chemin] = { ServeurDEssai.Reponse(200, ressource(fichier)) }
    }

    @Test
    fun premiereLecturePuisNouvelleAnnonce() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/fillols.xml", "fillols.xml")
            s.sert("/cc.xml", "conflentcanigo.xml")
            adresses["fillols"] = s.adresse("/fillols.xml")
            adresses["cc-conflent-canigo"] = s.adresse("/cc.xml")
            val depot = Depot(File(dossier.root, "annonces.json"))
            val v = verificateur(depot)
            val sources = listOf(Sources.FILLOLS, Sources.CONFLENT_CANIGO)

            val m1 = v.verifier(sources)
            assertEquals(5, m1.annonces.size)
            assertTrue("rien n'est « Nouveau » à la première lecture", m1.annonces.all { it.lue })
            assertEquals(maintenant, m1.derniereVerification)
            assertNull(m1.sources.getValue("fillols").echec)
            assertTrue(s.requetes.all { it.userAgent == "MairiePoppins/0.1.1" })

            // Une annonce de plus côté Fillols.
            val nouvelle = "<item><title>Nouvelle annonce</title><link>https://www.fillols.fr/n</link>" +
                "<guid>fillols-n</guid><pubDate>Fri, 18 Dec 2026 12:00:00 +0000</pubDate></item>"
            val flux = String(ressource("fillols.xml")).replaceFirst("<item>", nouvelle + "<item>")
            s.reponses["/fillols.xml"] = { ServeurDEssai.Reponse(200, flux.toByteArray()) }
            maintenant += 4 * heure
            val m2 = v.verifier(sources)
            assertEquals(6, m2.annonces.size)
            assertEquals(listOf("fillols:fillols-n"), m2.annonces.filter { !it.lue }.map { it.id })
            // Rangé sur le téléphone : relu tel quel.
            assertEquals(m2, Depot(File(dossier.root, "annonces.json")).lire())
            // Les écrans qui suivent la mémoire voient la même chose.
            assertEquals(m2, depot.memoire.value)
        }
    }

    @Test
    fun siteMuetOuFluxIllisible() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/fillols.xml", "fillols.xml")
            s.sert("/catllar.xml", "catllar.xml")
            adresses["fillols"] = s.adresse("/fillols.xml")
            adresses["catllar"] = s.adresse("/catllar.xml")
            val depot = Depot(File(dossier.root, "annonces.json"))
            val v = verificateur(depot)
            val sources = listOf(Sources.FILLOLS, Sources.CATLLAR)
            val avant = maintenant
            v.verifier(sources)

            s.reponses["/fillols.xml"] = { ServeurDEssai.Reponse(503) }
            s.reponses["/catllar.xml"] = { ServeurDEssai.Reponse(200, ressource("pas-un-flux.html")) }
            maintenant += 4 * heure
            val m = v.verifier(sources)
            assertEquals("ce qui était là reste là", 5, m.annonces.size)
            assertEquals(Echec.SITE_MUET, m.sources.getValue("fillols").echec)
            assertEquals(Echec.FLUX_ILLISIBLE, m.sources.getValue("catllar").echec)
            assertEquals(avant, m.sources.getValue("fillols").derniereReussite)
            assertEquals(maintenant, m.sources.getValue("fillols").derniereTentative)
            assertEquals("aucune source n'a répondu : l'heure ne bouge pas", avant, m.derniereVerification)

            // Le site revient.
            s.sert("/fillols.xml", "fillols.xml")
            maintenant += heure
            val m3 = v.verifier(listOf(Sources.FILLOLS))
            assertNull(m3.sources.getValue("fillols").echec)
            assertEquals(maintenant, m3.derniereVerification)
        }
    }

    @Test
    fun rienDeNeufGraceALETag() = runTest {
        ServeurDEssai().use { s ->
            s.reponses["/fillols.xml"] = { req ->
                if (req.siAucunChangement == "\"a1\"") ServeurDEssai.Reponse(304)
                else ServeurDEssai.Reponse(200, ressource("fillols.xml"), mapOf("ETag" to "\"a1\""))
            }
            adresses["fillols"] = s.adresse("/fillols.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            v.verifier(listOf(Sources.FILLOLS))
            maintenant += 4 * heure
            val m = v.verifier(listOf(Sources.FILLOLS))
            assertEquals(3, m.annonces.size)
            assertEquals(maintenant, m.sources.getValue("fillols").derniereReussite)
            assertEquals("\"a1\"", s.requetes.last().siAucunChangement)
        }
    }

    @Test
    fun nouvelleAdresseRepartDeZero() = runTest {
        ServeurDEssai().use { s ->
            s.reponses["/ancien.xml"] = { ServeurDEssai.Reponse(200, ressource("fillols.xml"), mapOf("ETag" to "\"a1\"")) }
            s.sert("/nouveau.xml", "catllar.xml")
            adresses["fillols"] = s.adresse("/ancien.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            v.verifier(listOf(Sources.FILLOLS))

            adresses["fillols"] = s.adresse("/nouveau.xml")
            maintenant += 4 * heure
            val m = v.verifier(listOf(Sources.FILLOLS))
            assertEquals(2, m.annonces.size)
            assertTrue(m.annonces.all { it.lue && it.id.startsWith("fillols:https://catllar.fr/") })
            assertNull("pas d'ETag de l'ancienne adresse", s.requetes.last().siAucunChangement)
            assertEquals(s.adresse("/nouveau.xml"), m.sources.getValue("fillols").adresseLue)
        }
    }

    @Test
    fun fichierAbimeOublie() = runTest {
        val f = File(dossier.root, "annonces.json")
        f.writeText("{ pas du json")
        assertEquals(Memoire(), Depot(f).lire())
        assertFalse(Fusion.doitVerifierALOuverture(maintenant, maintenant))
    }
}
