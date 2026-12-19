package io.github.auborddulit.mairiepoppins.flux

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CatalogueTest {
    @get:Rule
    val dossier = TemporaryFolder()

    @After
    fun revenirAuxSourcesEcrites() = Sources.oublierCatalogue()

    private fun lu(): List<Source> = Catalogue.lire(ressource("catalogue.json").decodeToString())!!

    @Test
    fun `les sources lisibles sont gardees, les autres ignorees`() {
        val ids = lu().map { it.id }
        assertEquals(listOf("vigilance-66", "cc-conflent-canigo", "fillols", "village-du-haut", "eglise-sur-tet", "parc-exemple"), ids)
    }

    @Test
    fun `une autre version ou un texte illisible ne donnent rien`() {
        assertNull(Catalogue.lire(ressource("catalogue.json").decodeToString().replace("\"version\": 1", "\"version\": 2")))
        assertNull(Catalogue.lire("pas du json"))
        assertNull(Catalogue.lire("""{"version": 1, "sources": []}"""))
    }

    @Test
    fun `une source ecrite garde son nom traduit et prend les flux du catalogue`() {
        val fillols = lu().first { it.id == "fillols" }
        assertEquals(Sources.FILLOLS.nom, fillols.nom)
        assertTrue(fillols.pageOrigine)
        assertEquals("https://exemple.fr/flux/fillols.xml", fillols.adresseFlux)
        assertEquals(listOf("https://exemple.fr/flux/fillols-documents.xml"), fillols.adressesDocuments)
        assertEquals(Rubrique.entries.toList(), fillols.rubriques)
        assertTrue(fillols.parDefaut)
        // La CC : le blog donne les annonces, les actes vont dans « Documents publiés ».
        val cc = lu().first { it.id == "cc-conflent-canigo" }
        assertEquals("https://exemple.fr/flux/cc-blog.xml", cc.adresseFlux)
        assertEquals(listOf("https://exemple.fr/flux/cc-actes.xml"), cc.adressesDocuments)
        assertEquals(Genre.INTERCOMMUNALITE, cc.genre)
        // Une alerte n'a qu'une rubrique, et garde son type.
        val meteo = lu().first { it.id == "vigilance-66" }
        assertEquals(listOf(Rubrique.ANNONCES), meteo.rubriques)
        assertEquals(TypeAlerte.METEO, meteo.alerte)
    }

    @Test
    fun `une nouvelle commune arrive avec son nom, ses flux et ses rubriques`() {
        val docs = lu().first { it.id == "village-du-haut" }
        assertEquals(Libelle.Brut("Village-du-Haut"), docs.nomCourt)
        assertEquals(Libelle.Brut("Mairie du Village-du-Haut"), docs.nom)
        assertEquals(Genre.MAIRIE, docs.genre)
        assertEquals("66999", docs.insee)
        assertNull("que des documents : pas de flux d'annonces", docs.adresseFlux)
        assertEquals(listOf("https://exemple.fr/flux/village-du-haut.xml"), docs.adressesDocuments)
        assertEquals(listOf(Rubrique.CONSEIL, Rubrique.ACTES, Rubrique.BULLETIN), docs.rubriques)
        assertFalse(docs.parDefaut)
        assertFalse(docs.pageOrigine)

        // Deux flux d'annonces : le premier se change dans l'appli, l'autre suit.
        val eglise = lu().first { it.id == "eglise-sur-tet" }
        assertEquals("https://exemple.fr/flux/eglise.xml", eglise.adresseFlux)
        assertEquals(listOf("https://exemple.fr/flux/eglise-lettre.xml"), eglise.autresFlux)
        assertTrue(eglise.adressesDocuments.isEmpty())
        assertEquals(listOf(Rubrique.ANNONCES, Rubrique.CONSEIL, Rubrique.ACTES, Rubrique.BULLETIN), eglise.rubriques)
        assertNull(eglise.site)

        val parc = lu().first { it.id == "parc-exemple" }
        assertEquals(Genre.TERRITOIRE, parc.genre)
        assertEquals(listOf(Rubrique.AGENDA), parc.rubriques)
    }

    @Test
    fun `les sources ecrites absentes du catalogue restent, et tout est range`() {
        Sources.utiliser(lu())
        assertTrue(Sources.catalogueLu)
        val ids = Sources.toutes.map { it.id }
        // Les alertes dans l'ordre écrit, puis les mairies, l'intercommunalité et le territoire, par ordre alphabétique.
        assertEquals(
            listOf("vigilance-66", "feux-66", "crues-tet", "catllar", "eglise-sur-tet", "fillols", "village-du-haut", "cc-conflent-canigo", "parc-exemple"),
            ids,
        )
        assertEquals("https://exemple.fr/flux/fillols.xml", Sources.parId("fillols")!!.adresseFlux)
        assertEquals(Sources.CATLLAR, Sources.parId("catllar"))
        Sources.oublierCatalogue()
        assertFalse(Sources.catalogueLu)
        assertEquals(Sources.ECRITES, Sources.toutes)
    }

    @Test
    fun `le catalogue est garde sur le telephone et relu au plus une fois par semaine`() = ServeurDEssai().use { s ->
        s.reponses["/catalogue.json"] = { ServeurDEssai.Reponse(200, ressource("catalogue.json")) }
        var maintenant = 1_800_000_000_000L
        val fichier = File(dossier.root, "catalogue.json")
        val catalogue = CatalogueLocal(fichier, Telechargeur(userAgent("0.1.1"), delaiMs = 5_000), s.adresse("/catalogue.json")) { maintenant }
        assertEquals(EtatCatalogue.JAMAIS_ESSAYE, catalogue.etat)

        assertTrue(catalogue.mettreAJour())
        assertEquals(EtatCatalogue.LU, catalogue.etat)
        assertTrue(fichier.exists())
        assertTrue(Sources.parId("village-du-haut") != null)
        assertEquals("MairiePoppins/0.1.1", s.requetes.single().userAgent)

        // Trois jours plus tard : pas relu.
        maintenant += 3L * 24 * 3600 * 1000
        assertTrue(catalogue.mettreAJour())
        assertEquals(1, s.requetes.size)

        // Au lancement suivant, il est repris du téléphone, sans réseau.
        Sources.oublierCatalogue()
        CatalogueLocal(fichier, Telechargeur(userAgent("0.1.1")), s.adresse("/catalogue.json")) { maintenant }.charger()
        assertTrue(Sources.parId("village-du-haut") != null)
        assertEquals(1, s.requetes.size)

        // Huit jours après : relu ; le site ne répond pas, l'ancien catalogue reste.
        maintenant += 5L * 24 * 3600 * 1000
        s.reponses["/catalogue.json"] = { ServeurDEssai.Reponse(500) }
        assertFalse(catalogue.mettreAJour())
        assertEquals(EtatCatalogue.INJOIGNABLE, catalogue.etat)
        assertTrue(Sources.parId("village-du-haut") != null)
        assertTrue(fichier.readText().contains("village-du-haut"))
    }

    @Test
    fun `deux demandes en meme temps ne lisent le catalogue qu'une fois`() = ServeurDEssai().use { s ->
        s.reponses["/catalogue.json"] = { Thread.sleep(300); ServeurDEssai.Reponse(200, ressource("catalogue.json")) }
        val catalogue = CatalogueLocal(File(dossier.root, "catalogue.json"), Telechargeur(userAgent("0.1.1"), delaiMs = 5_000), s.adresse("/catalogue.json"))
        // L'ouverture de l'appli et l'écran Sources, ensemble.
        val fils = List(2) { Thread { catalogue.mettreAJour() } }
        fils.forEach { it.start() }
        fils.forEach { it.join() }
        assertEquals(1, s.requetes.size)
        assertEquals(EtatCatalogue.LU, catalogue.etat)
    }

    @Test
    fun `un catalogue illisible en ligne ne remplace pas celui du telephone`() = ServeurDEssai().use { s ->
        s.reponses["/catalogue.json"] = { ServeurDEssai.Reponse(200, "<html>Page introuvable</html>".toByteArray()) }
        val fichier = File(dossier.root, "catalogue.json")
        val catalogue = CatalogueLocal(fichier, Telechargeur(userAgent("0.1.1"), delaiMs = 5_000), s.adresse("/catalogue.json"))
        assertFalse(catalogue.mettreAJour(force = true))
        assertEquals(EtatCatalogue.INJOIGNABLE, catalogue.etat)
        assertFalse(fichier.exists())
        assertFalse(Sources.catalogueLu)
    }
}
