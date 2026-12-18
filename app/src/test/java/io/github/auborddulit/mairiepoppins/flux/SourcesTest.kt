package io.github.auborddulit.mairiepoppins.flux

import io.github.auborddulit.mairiepoppins.adresseALire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertTrue(Sources.FILLOLS.fluxFabrique)
        assertEquals(6, Sources.TOUTES.map { it.id }.distinct().size)
        assertEquals(Sources.CATLLAR, Sources.parId("catllar"))
    }

    @Test
    fun adresseChoisieOuDOrigine() {
        assertEquals(Sources.CATLLAR.adresseFlux, adresseALire(null, Sources.CATLLAR))
        assertEquals(Sources.CATLLAR.adresseFlux, adresseALire("  ", Sources.CATLLAR))
        assertEquals("https://exemple.fr/flux", adresseALire(" https://exemple.fr/flux ", Sources.CATLLAR))
    }

    @Test
    fun sitesPourAPropos() {
        assertEquals(
            "auborddulit.github.io, catllar.fr, www.conflentcanigo.fr",
            sitesDesSources(Sources.TOUTES.map { it.adresseFlux } + "https://catllar.fr/autre/" + "pas une adresse"),
        )
    }
}

class SourcesAVerifierTest {
    @Test
    fun suivieOuCloche() {
        val suivies = setOf("fillols")
        val cloches = setOf("catllar")
        assertEquals(
            listOf(Sources.FILLOLS, Sources.CATLLAR),
            sourcesAVerifier(Sources.TOUTES, { it.id in suivies }, { it.id in cloches }),
        )
        assertEquals(emptyList<Source>(), sourcesAVerifier(Sources.TOUTES, { false }, { false }))
    }

    @Test
    fun chaqueSourceASaFicheDansLAnnuaire() {
        // Les mairies et l'intercommunalité ont leur fiche ; les alertes (crues) n'en ont pas.
        assertTrue(Sources.TOUTES.filter { it.genre != Genre.ALERTE }.all { !it.annuaire.isNullOrEmpty() })
        assertTrue(Sources.TOUTES.filter { it.genre == Genre.ALERTE }.all { it.annuaire == null && it.alerte != null })
        assertEquals("https://auborddulit.github.io/flux-conflent/fillols-documents.xml", Sources.FILLOLS.adresseDocuments)
    }

    @Test
    fun lesSourcesDeDepartSontSuiviesAvecLaCloche() {
        // Les trois sources de la première version : sur l'accueil et avec la cloche au départ.
        assertTrue(listOf(Sources.FILLOLS, Sources.CATLLAR, Sources.CONFLENT_CANIGO).all { it.parDefaut })
        // Les crues arrivent après : à choisir soi-même.
        assertFalse(Sources.CRUES_TET.parDefaut)
        assertFalse(Sources.CRUES_TET.fluxFabrique)
        assertFalse(Sources.FEUX_66.parDefaut)
        assertFalse(Sources.FEUX_66.fluxFabrique)
        assertFalse(Sources.VIGILANCE_66.parDefaut)
        assertFalse(Sources.VIGILANCE_66.fluxFabrique)
    }

    @Test
    fun lesGroupesDeLEcranSourcesVontDesAlertesAuxMairies() {
        assertEquals(listOf(Genre.ALERTE, Genre.INTERCOMMUNALITE, Genre.MAIRIE), Genre.entries.toList())
    }
}
