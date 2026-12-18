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

    /** Flux de documents : aucun, sauf ceux qu'un essai donne (jamais le vrai site). */
    private val documents = mutableMapOf<String, String>()

    private fun verificateur(depot: Depot) = Verificateur(
        depot = depot,
        telechargeur = Telechargeur(userAgent("0.1.1"), delaiMs = 5_000),
        nouveauLecteurXml = { KXmlParser() },
        adresse = { adresses[it.id] },
        adressesDocuments = { listOfNotNull(documents[it.id]) },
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

    @Test
    fun documentsDuFluxEtDesAnnonces() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/fillols.xml", "fillols.xml")
            s.sert("/documents.xml", "fillols-documents.xml")
            adresses["fillols"] = s.adresse("/fillols.xml")
            documents["fillols"] = s.adresse("/documents.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            val m = v.verifier(listOf(Sources.FILLOLS))
            assertEquals(3, m.documents.getValue("fillols").size)
            val tous = m.documentsDe("fillols")
            // Les 3 du flux de documents, et les 2 PDF joints aux annonces (loto, compte rendu).
            assertEquals(5, tous.size)
            assertEquals("Pv conseil municipal du 09 juin 2026", tous.first { it.adresse.contains("09%20juin") }.titre)
            assertTrue(tous.any { it.adresse == "https://www.fillols.fr/medias/affiche-loto.pdf" && it.titre == "Affiche loto" })
            assertTrue(tous.any { it.adresse.endsWith("/medias/cr-2026-10-06.pdf") })
            assertEquals(tous.sortedByDescending { it.date }, tous)

            // Le flux de documents ne répond plus : on garde ceux d'avant.
            s.reponses.remove("/documents.xml")
            maintenant += 4 * heure
            assertEquals(3, v.verifier(listOf(Sources.FILLOLS)).documents.getValue("fillols").size)
        }
    }

    @Test
    fun unDocumentArriveApresLaPremiereLectureEstNouveau() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/fillols.xml", "fillols.xml")
            s.sert("/documents.xml", "fillols-documents.xml")
            adresses["fillols"] = s.adresse("/fillols.xml")
            documents["fillols"] = s.adresse("/documents.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            val m1 = v.verifier(listOf(Sources.FILLOLS))
            assertTrue("rien de nouveau à la première lecture", m1.documents.getValue("fillols").all { it.nouveauLe == null })

            val nouveau = "<item><title>La Fulla n° 32</title><guid>fillols-document-ddd444</guid><category>La Fulla</category>" +
                "<media:content url=\"https://www.fillols.fr/userdata/files/la%20fulla%2032.pdf\" type=\"application/pdf\" /></item>"
            val flux = String(ressource("fillols-documents.xml")).replaceFirst("<item>", nouveau + "<item>")
            s.reponses["/documents.xml"] = { ServeurDEssai.Reponse(200, flux.toByteArray()) }
            maintenant += 4 * heure
            val docs = v.verifier(listOf(Sources.FILLOLS)).documents.getValue("fillols")
            assertEquals(listOf("La Fulla n° 32"), docs.filter { it.nouveauLe == maintenant }.map { it.titre })
            assertEquals(listOf("La Fulla"), docs.first { it.titre == "La Fulla n° 32" }.categories)
            assertEquals(3, docs.count { it.nouveauLe == null })
        }
    }

    @Test
    fun plusieursFluxDAnnoncesPourUneSource() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/catllar.xml", "catllar.xml")
            s.sert("/lettre.xml", "fillols.xml")
            val source = Sources.CATLLAR.copy(id = "eglise", autresFlux = listOf(s.adresse("/lettre.xml")))
            adresses["eglise"] = s.adresse("/catllar.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            val m1 = v.verifier(listOf(source))
            // Les 2 annonces du premier flux et les 3 du second, sous la même source.
            assertEquals(5, m1.annonces.count { it.source == "eglise" })
            assertNull(m1.sources.getValue("eglise").echec)

            // Le second flux ne répond plus : la source reste lue, ses annonces restent.
            s.reponses.remove("/lettre.xml")
            maintenant += 4 * heure
            val m2 = v.verifier(listOf(source))
            assertNull(m2.sources.getValue("eglise").echec)
            assertTrue(m2.annonces.count { it.source == "eglise" } >= 2)

            // Aucun ne répond : c'est un échec.
            s.reponses.remove("/catllar.xml")
            maintenant += 4 * heure
            assertTrue(v.verifier(listOf(source)).sources.getValue("eglise").echec != null)
        }
    }

    @Test
    fun uneSourceQuiNePublieQueDesDocuments() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/documents.xml", "fillols-documents.xml")
            val source = Sources.CATLLAR.copy(id = "village", adresseFlux = null)
            documents["village"] = s.adresse("/documents.xml")
            val v = verificateur(Depot(File(dossier.root, "annonces.json")))
            val m = v.verifier(listOf(source))
            assertEquals(3, m.documents.getValue("village").size)
            assertTrue(m.annonces.none { it.source == "village" })
            assertNull(m.sources.getValue("village").echec)
            assertTrue(s.requetes.all { it.chemin == "/documents.xml" })

            s.reponses.remove("/documents.xml")
            maintenant += 4 * heure
            assertTrue(v.verifier(listOf(source)).sources.getValue("village").echec != null)
        }
    }

    @Test
    fun unPdfNApparaitQuUneFois() {
        val pdf = "https://exemple.fr/a.pdf"
        val annonce = Annonce("fillols:1", "fillols", "Annonce", "https://exemple.fr/1", date = 5, vueLe = 5, pdfs = listOf(pdf, "https://exemple.fr/b.pdf"))
        val m = Memoire(annonces = listOf(annonce), documents = mapOf("fillols" to listOf(Document("Titre du flux", pdf, 1))))
        assertEquals(listOf("B", "Titre du flux"), m.documentsDe("fillols").map { it.titre })
        assertEquals(emptyList<Document>(), m.documentsDe("catllar"))
    }

    @Test
    fun nouvelleAdresseEssayee() = runTest {
        ServeurDEssai().use { s ->
            s.sert("/fillols.xml", "fillols.xml")
            s.sert("/catllar.xml", "catllar.xml")
            s.sert("/page.html", "pas-un-flux.html")
            adresses["fillols"] = s.adresse("/fillols.xml")
            val depot = Depot(File(dossier.root, "annonces.json"))
            val v = verificateur(depot)
            v.verifier(listOf(Sources.FILLOLS))
            val enregistrees = mutableListOf<String>()

            // Pas un flux, rien à cette adresse, ou pas une adresse : rien n'est enregistré, rien ne change.
            assertEquals(Essai.PasUnFlux, v.essayer(Sources.FILLOLS, s.adresse("/page.html")) { enregistrees += it })
            assertEquals(Essai.SiteMuet, v.essayer(Sources.FILLOLS, s.adresse("/absent.xml")) { enregistrees += it })
            assertEquals(Essai.AdresseIncorrecte, v.essayer(Sources.FILLOLS, "pas une adresse") { enregistrees += it })
            assertEquals(emptyList<String>(), enregistrees)
            assertTrue(depot.lire().annonces.all { it.id.startsWith("fillols:fillols-") })

            // Un vrai flux : enregistré, et la source repart de zéro avec ses annonces, sans « Nouveau ».
            maintenant += heure
            val r = v.essayer(Sources.FILLOLS, "  " + s.adresse("/catllar.xml") + " ") { enregistrees += it; adresses["fillols"] = it }
            assertEquals(Essai.Reussi(s.adresse("/catllar.xml"), 2), r)
            assertEquals(listOf(s.adresse("/catllar.xml")), enregistrees)
            val m = depot.lire()
            assertEquals(2, m.annonces.size)
            assertTrue(m.annonces.all { it.lue && it.id.startsWith("fillols:https://catllar.fr/") })
            assertEquals(s.adresse("/catllar.xml"), m.sources.getValue("fillols").adresseLue)
        }
    }

    @Test
    fun adresseSaisie() {
        assertEquals("https://exemple.fr/flux.xml", Verificateur.normaliser(" exemple.fr/flux.xml "))
        assertEquals("http://exemple.fr/flux", Verificateur.normaliser("http://exemple.fr/flux"))
        assertNull(Verificateur.normaliser(""))
        assertNull(Verificateur.normaliser("ftp://exemple.fr/flux"))
        assertNull(Verificateur.normaliser("exemple"))
        assertNull(Verificateur.normaliser("exemple .fr"))
    }
}
