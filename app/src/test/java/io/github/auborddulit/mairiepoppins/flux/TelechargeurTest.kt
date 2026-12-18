package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelechargeurTest {
    private val telechargeur = Telechargeur(userAgent("0.1.42"), delaiMs = 5_000)

    @Test
    fun userAgentDeLAppli() {
        assertEquals("MairiePoppins/0.1.42", userAgent("0.1.42"))
    }

    @Test
    fun chaqueRequetePorteLeUserAgent() = ServeurDEssai().use { s ->
        val corps = "<rss/>".toByteArray()
        s.reponses["/flux.xml"] = { ServeurDEssai.Reponse(200, corps, mapOf("ETag" to "\"v1\"", "Last-Modified" to "Fri, 18 Dec 2026 10:00:00 GMT")) }
        val r = telechargeur.telecharger(s.adresse("/flux.xml"))
        assertTrue(r is Reponse.Recue)
        r as Reponse.Recue
        assertArrayEquals(corps, r.octets)
        assertEquals("\"v1\"", r.etag)
        assertEquals("Fri, 18 Dec 2026 10:00:00 GMT", r.dernierChangement)
        assertEquals("MairiePoppins/0.1.42", s.requetes.single().userAgent)
    }

    @Test
    fun rienDeNeufAvecLesEntetesDeLaDerniereFois() = ServeurDEssai().use { s ->
        s.reponses["/flux.xml"] = { req ->
            if (req.siAucunChangement == "\"v1\"") ServeurDEssai.Reponse(304) else ServeurDEssai.Reponse(200, "<rss/>".toByteArray())
        }
        assertEquals(Reponse.Inchangee, telechargeur.telecharger(s.adresse("/flux.xml"), "\"v1\"", "Fri, 18 Dec 2026 10:00:00 GMT"))
        assertEquals("Fri, 18 Dec 2026 10:00:00 GMT", s.requetes.single().siModifieDepuis)
    }

    @Test
    fun erreurDuSite() = ServeurDEssai().use { s ->
        s.reponses["/flux.xml"] = { ServeurDEssai.Reponse(500, "panne".toByteArray()) }
        assertEquals(Reponse.Ratee("HTTP 500"), telechargeur.telecharger(s.adresse("/flux.xml")))
        assertEquals(Reponse.Ratee("HTTP 404"), telechargeur.telecharger(s.adresse("/ailleurs.xml")))
    }

    @Test
    fun siteInjoignable() {
        val port = java.net.ServerSocket(0).use { it.localPort }
        assertTrue(telechargeur.telecharger("http://127.0.0.1:$port/flux.xml") is Reponse.Ratee)
    }

    @Test
    fun tropGros() = ServeurDEssai().use { s ->
        s.reponses["/gros"] = { ServeurDEssai.Reponse(200, ByteArray(2_000)) }
        assertEquals(Reponse.Ratee("trop gros"), telechargeur.telecharger(s.adresse("/gros"), tailleMax = 1_000))
    }

    @Test
    fun adresseNonPriseEnCharge() {
        assertTrue(telechargeur.telecharger("file:///etc/passwd") is Reponse.Ratee)
        assertTrue(telechargeur.telecharger("pas une adresse") is Reponse.Ratee)
    }
}
