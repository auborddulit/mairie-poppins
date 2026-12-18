package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.time.Instant

class LecteurFluxTest {
    private fun lire(fichier: String, adresse: String): List<EntreeLue> =
        LecteurFlux.lire(KXmlParser(), javaClass.getResourceAsStream("/flux/$fichier")!!, adresse)

    private fun ms(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test
    fun fluxFabriqueDeFillols() {
        val e = lire("fillols.xml", Sources.FILLOLS.adresseFlux!!)
        assertEquals(3, e.size)
        assertEquals("Coupure d'eau mardi 22 décembre, de 9 h à 12 h", e[0].titre)
        assertEquals("fillols-actualite-coupure-d-eau", e[0].guid)
        assertEquals(ms("2026-12-18T10:20:00Z"), e[0].date)
        assertEquals("Travaux sur le réseau, route du Col. Pensez à faire des réserves.", e[0].extrait)
        assertNull(e[0].image)
        assertEquals(listOf("https://www.fillols.fr/medias/affiche-loto.pdf"), e[1].pdfs)
        // Liens relatifs : complétés avec l'adresse du flux.
        assertEquals("https://auborddulit.github.io/comptes-rendus-du-conseil-municipal/la-mairie/fr", e[2].lien)
        assertEquals(listOf("https://auborddulit.github.io/medias/cr-2026-10-06.pdf"), e[2].pdfs)
        assertEquals("", e[2].extrait)
    }

    @Test
    fun fluxWixDuConflentCanigo() {
        val e = lire("conflentcanigo.xml", Sources.CONFLENT_CANIGO.adresseFlux!!)
        assertEquals(2, e.size)
        assertEquals("Médiathèque fermée pendant les fêtes, réouverture le 5 janvier", e[0].titre)
        assertEquals("https://www.conflentcanigo.fr/single-post/mediatheque-fermee-pendant-les-fetes", e[0].lien)
        assertEquals(ms("2026-12-17T09:15:00Z"), e[0].date)
        assertTrue(e[0].image!!.startsWith("https://static.wixstatic.com/media/a1b2c3_d4e5f6"))
        assertTrue(e[0].pdfs.isEmpty())
        assertFalse("le flux de la CC ne donne qu'un résumé", e[0].complet)
        // Sans description : la carte n'aura que le titre.
        assertEquals("", e[1].extrait)
    }

    @Test
    fun fluxWordPressDeCatllar() {
        val e = lire("catllar.xml", Sources.CATLLAR.adresseFlux!!)
        assertEquals(2, e.size)
        assertEquals("https://catllar.fr/?p=1234", e[0].guid)
        assertEquals(
            "Vin chaud et artisans du village, de 10\u00A0h à 18\u00A0h. L’association des parents d’élèves tiendra un stand de crêpes…",
            e[0].extrait,
        )
        assertEquals("https://catllar.fr/wp-content/uploads/2026/12/marche-noel.jpg", e[0].image)
        // Le texte entier vient de content:encoded, en paragraphes.
        assertTrue(e[0].complet)
        assertEquals(
            listOf("Vin chaud et artisans du village, de 10\u00A0h à 18\u00A0h.", "L’association des parents d’élèves tiendra un stand."),
            e[0].texte.map { it.texte },
        )
        assertFalse(e[1].complet)
        assertEquals("Fermeture du secrétariat de mairie – vacances", e[1].titre)
        assertEquals(ms("2026-12-07T09:05:00Z"), e[1].date)
        // L'émoji reste, sa petite image n'est pas une vignette ; la phrase « The post… » de WordPress disparaît.
        assertEquals("Le secrétariat sera fermé ⚠ du 28 au 31 décembre.", e[1].extrait)
        assertNull(e[1].image)
    }

    @Test
    fun fluxAtom() {
        val e = lire("atom.xml", "https://exemple.fr/flux.atom")
        assertEquals(1, e.size)
        assertEquals("Travaux & déviation", e[0].titre)
        assertEquals("https://exemple.fr/travaux", e[0].lien)
        assertEquals("urn:exemple:travaux", e[0].guid)
        assertEquals(ms("2026-12-18T09:00:00Z"), e[0].date)
        assertEquals("Route barrée lundi.", e[0].extrait)
        assertEquals(listOf("https://exemple.fr/plan.pdf"), e[0].pdfs)
    }

    @Test(expected = FluxIllisible::class)
    fun unePageWebNEstPasUnFlux() {
        lire("pas-un-flux.html", "https://exemple.fr/")
    }

    @Test(expected = FluxIllisible::class)
    fun unXmlCasseEstIllisible() {
        LecteurFlux.lire(KXmlParser(), "<rss><channel><item><title>Coupé".byteInputStream(), "https://exemple.fr/")
    }

    @Test
    fun dates() {
        assertEquals(ms("2026-12-07T09:05:00Z"), LecteurFlux.lireDate("Mon, 7 Dec 2026 09:05:00 +0000"))
        assertEquals(ms("2026-12-17T08:15:00Z"), LecteurFlux.lireDate("Thu, 17 Dec 2026 09:15:00 +0100"))
        assertEquals(ms("2026-12-18T09:00:00Z"), LecteurFlux.lireDate("2026-12-18T10:00:00+01:00"))
        assertNull(LecteurFlux.lireDate("bientôt"))
        assertNull(LecteurFlux.lireDate(""))
    }

    @Test
    fun `les catégories sont lues`() {
        val e = lire("fillols-documents.xml", Sources.FILLOLS.adressesDocuments.first())
        assertEquals(listOf(listOf("Comptes rendus du conseil municipal"), listOf("La Fulla"), listOf("Arrêtés")), e.map { it.categories })
    }

    @Test
    fun `les balises de flux-conflent vont dans les repères, pas dans les catégories du site`() {
        val e = lire("fillols-balises.xml", Sources.FILLOLS.adresseFlux!!)
        assertEquals(listOf(listOf("Calendrier"), listOf("Calendrier"), listOf("Calendrier"), listOf("Actualités")), e.map { it.categories })
        assertEquals(Reperes(rubrique = "agenda", commune = "66078", debut = "2026-12-29T18:00:00+01:00", lieu = "Salle des fêtes"), e[0].reperes)
        assertEquals(Reperes(rubrique = "agenda", type = "conseil", commune = "66078", debut = "2027-01-14"), e[1].reperes)
        assertEquals(Reperes(rubrique = "agenda", debut = "2026-12-20", fin = "2027-01-03"), e[2].reperes)
        assertEquals(Reperes(rubrique = "annonces", commune = "66078"), e[3].reperes)
        // Un flux sans ces balises n'a pas de repères.
        assertTrue(lire("fillols.xml", Sources.FILLOLS.adresseFlux!!).all { it.reperes == Reperes() })
    }

    @Test
    fun `dc date sans heure est la date du document, avec l'heure la date de publication`() {
        val e = lire("documents-balises.xml", Sources.FILLOLS.adressesDocuments.first())
        assertEquals(listOf("2026-06-09", "2025-06", null), e.map { it.reperes.date })
        assertEquals(listOf("conseil", "bulletins", "autres"), e.map { it.reperes.type })
        // La date de publication reste celle de pubDate, même quand dc:date a une heure.
        assertTrue(e.all { it.date == ms("2026-12-18T13:26:08Z") })
    }
}
