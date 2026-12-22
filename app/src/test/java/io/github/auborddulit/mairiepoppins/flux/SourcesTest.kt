package io.github.auborddulit.mairiepoppins.flux

import io.github.auborddulit.mairiepoppins.adresseALire
import io.github.auborddulit.mairiepoppins.choixDeDepart
import io.github.auborddulit.mairiepoppins.choixRevus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourcesTest {
    @Test
    fun adressesDuCahierDesCharges() {
        assertEquals("https://auborddulit.github.io/flux-conflent/fillols.xml", Sources.FILLOLS.adresseFlux)
        assertEquals("https://catllar.fr/feed/", Sources.CATLLAR.adresseFlux)
        assertEquals("https://www.conflentcanigo.fr/blog-feed.xml", Sources.CONFLENT_CANIGO.adresseFlux)
        assertEquals("https://auborddulit.github.io/flux-conflent/crues-tet.xml", Sources.CRUES_TET.adresseFlux)
        assertEquals("https://auborddulit.github.io/flux-conflent/feux-66.xml", Sources.FEUX_66.adresseFlux)
        assertEquals("https://auborddulit.github.io/flux-conflent/vigilance-66.xml", Sources.VIGILANCE_66.adresseFlux)
        assertTrue(Sources.FILLOLS.pageOrigine)
        assertEquals(6, Sources.ECRITES.map { it.id }.distinct().size)
        assertEquals(Sources.CATLLAR, Sources.parId("catllar"))
    }

    @Test
    fun adresseChoisieOuDOrigine() {
        assertEquals(Sources.CATLLAR.adresseFlux, adresseALire(null, Sources.CATLLAR))
        assertEquals(Sources.CATLLAR.adresseFlux, adresseALire("  ", Sources.CATLLAR))
        assertEquals("https://exemple.fr/flux", adresseALire(" https://exemple.fr/flux ", Sources.CATLLAR))
        // Une source qui ne publie que des documents n'a pas de flux d'annonces, même avec une adresse gardée.
        val documents = Sources.CATLLAR.copy(adresseFlux = null, adressesDocuments = listOf("https://exemple.fr/docs.xml"))
        assertNull(adresseALire("https://exemple.fr/flux", documents))
    }

    @Test
    fun sitesPourAPropos() {
        assertEquals(
            "auborddulit.github.io, catllar.fr, www.conflentcanigo.fr",
            sitesDesSources(Sources.ECRITES.mapNotNull { it.adresseFlux } + "https://catllar.fr/autre/" + "pas une adresse"),
        )
    }
}

class SourcesAVerifierTest {
    @Test
    fun chaqueSourceASaFicheDansLAnnuaire() {
        // Les mairies et l'intercommunalité ont leur fiche ; les alertes (crues) n'en ont pas.
        assertTrue(Sources.ECRITES.filter { it.genre != Genre.ALERTE }.all { !it.annuaire.isNullOrEmpty() })
        assertTrue(Sources.ECRITES.filter { it.genre == Genre.ALERTE }.all { it.annuaire == null && it.alerte != null })
        assertEquals(listOf("https://auborddulit.github.io/flux-conflent/fillols-documents.xml"), Sources.FILLOLS.adressesDocuments)
    }

    @Test
    fun lesSourcesDeDepartSontSuiviesAvecLaCloche() {
        // Les trois sources de la première version : sur l'accueil et avec la cloche au départ.
        assertTrue(listOf(Sources.FILLOLS, Sources.CATLLAR, Sources.CONFLENT_CANIGO).all { it.parDefaut })
        // Les alertes arrivent après : à choisir soi-même. Seule Fillols a sa page d'origine lue.
        listOf(Sources.CRUES_TET, Sources.FEUX_66, Sources.VIGILANCE_66).forEach {
            assertFalse(it.parDefaut)
            assertFalse(it.pageOrigine)
        }
        assertFalse(Sources.CATLLAR.pageOrigine)
    }

    @Test
    fun lesGroupesDeLEcranSourcesVontDesAlertesAuxMairies() {
        assertEquals(listOf(Genre.ALERTE, Genre.INTERCOMMUNALITE, Genre.TERRITOIRE, Genre.MAIRIE), Genre.entries.toList())
    }
}

class ChoixDeDepartTest {
    private val parc = Sources.CATLLAR.copy(id = "parc", genre = Genre.TERRITOIRE)
    private val prades = Sources.CATLLAR.copy(id = "prades", parDefaut = false)
    private val sources = Sources.ECRITES + parc + prades

    @Test
    fun `les communes choisies, la CC et les alertes sont suivies, rien d'autre`() {
        val choix = choixDeDepart(sources, setOf("prades"))
        assertEquals(setOf("prades", "cc-conflent-canigo", "vigilance-66", "feux-66", "crues-tet"), choix.filterValues { it }.keys)
        // Les sources de départ non choisies, et le territoire, ne le sont pas.
        assertEquals(false, choix["fillols"])
        assertEquals(false, choix["catllar"])
        assertEquals(false, choix["parc"])
    }

    @Test
    fun `passer ne suit que la CC et les alertes`() {
        assertEquals(setOf("cc-conflent-canigo", "vigilance-66", "feux-66", "crues-tet"), choixDeDepart(sources, emptySet()).filterValues { it }.keys)
    }

    @Test
    fun `une alerte éteinte au départ n'est pas suivie`() {
        val choix = choixDeDepart(sources, setOf("fillols"), alertesEteintes = setOf("feux-66"))
        assertEquals(setOf("fillols", "cc-conflent-canigo", "vigilance-66", "crues-tet"), choix.filterValues { it }.keys)
    }

    @Test
    fun `revoir ses choix ne change que ce qui a une autre réponse`() {
        val suivies = setOf("fillols", "parc", "vigilance-66")
        fun revus(choix: Map<String, Boolean>) = choixRevus(sources, choix) { it.id in suivies }.mapKeys { it.key.id }
        // Rien touché, ou touché puis remis comme avant : rien ne change (la CC, qu'on ne suivait plus, non plus).
        assertEquals(emptyMap<String, Boolean>(), revus(emptyMap()))
        assertEquals(emptyMap<String, Boolean>(), revus(mapOf("fillols" to true, "prades" to false)))
        assertEquals(
            mapOf("fillols" to false, "prades" to true, "crues-tet" to true),
            revus(mapOf("fillols" to false, "prades" to true, "crues-tet" to true, "vigilance-66" to true, "disparue" to true)),
        )
    }
}
