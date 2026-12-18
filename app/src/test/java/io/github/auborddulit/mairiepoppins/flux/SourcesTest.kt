package io.github.auborddulit.mairiepoppins.flux

import io.github.auborddulit.mairiepoppins.adresseALire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourcesTest {
    @Test
    fun adressesDuCahierDesCharges() {
        assertEquals("https://auborddulit.github.io/flux-conflent/fillols.xml", Sources.FILLOLS.adresseFlux)
        assertEquals("https://catllar.fr/feed/", Sources.CATLLAR.adresseFlux)
        assertEquals("https://www.conflentcanigo.fr/blog-feed.xml", Sources.CONFLENT_CANIGO.adresseFlux)
        assertTrue(Sources.FILLOLS.fluxFabrique)
        assertEquals(3, Sources.TOUTES.map { it.id }.distinct().size)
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
