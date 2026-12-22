package io.github.auborddulit.mairiepoppins.maj

import io.github.auborddulit.mairiepoppins.flux.ServeurDEssai
import io.github.auborddulit.mairiepoppins.flux.Telechargeur
import io.github.auborddulit.mairiepoppins.flux.userAgent
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Les échanges avec GitHub, joués avec un petit serveur local : jamais avec le vrai site. */
class RecuperateurTest {
    @get:Rule
    val dossier = TemporaryFolder()

    private val abis = listOf("arm64-v8a")
    private val installee = NumeroDeVersion(0, 1, 62)
    private val apk = ByteArray(200_000) { (it % 251).toByte() }
    private val cache by lazy { File(dossier.root, "maj") }

    private fun recuperateur(s: ServeurDEssai, place: Long = Long.MAX_VALUE) = Recuperateur(
        Telechargeur(userAgent("0.1.62"), 5_000), cache, s.adresse("/versions"), s.adresse("/fichiers/"), placeLibre = { place },
    )

    private fun publier(s: ServeurDEssai, contenu: ByteArray = apk, empreinte: String? = null): NouvelleVersion {
        val attendue = empreinte ?: File(dossier.root, "original").apply { writeBytes(apk) }.let(Controles::empreinte)
        s.reponses["/fichiers/v0.1.64/MairiePoppins.apk"] = { ServeurDEssai.Reponse(200, contenu) }
        s.reponses["/fichiers/v0.1.64/MairiePoppins.apk.sha256"] = { ServeurDEssai.Reponse(200, "$attendue  MairiePoppins.apk\n".toByteArray()) }
        return NouvelleVersion(
            "0.1.64", null, "", "MairiePoppins.apk", s.adresse("/fichiers/v0.1.64/MairiePoppins.apk"), apk.size.toLong(),
            s.adresse("/fichiers/v0.1.64/MairiePoppins.apk.sha256"),
        )
    }

    private fun rienNeReste() = assertFalse("rien ne reste dans le cache", cache.exists())

    @Test
    fun chercheUneVersion() = ServeurDEssai().use { s ->
        val json = """[{"tag_name":"v0.1.64","assets":[
            {"name":"MairiePoppins.apk","size":9,"browser_download_url":"${s.adresse("/fichiers/v0.1.64/MairiePoppins.apk")}"},
            {"name":"MairiePoppins.apk.sha256","size":84,"browser_download_url":"${s.adresse("/fichiers/v0.1.64/MairiePoppins.apk.sha256")}"}]}]"""
        s.reponses["/versions"] = { ServeurDEssai.Reponse(200, json.toByteArray()) }
        val r = recuperateur(s).chercher(installee, abis)
        assertEquals("0.1.64", (r as Recherche.Trouvee).version.numero)
        assertEquals(Recherche.AJour, recuperateur(s).chercher(NumeroDeVersion(0, 1, 64), abis))
        assertEquals("MairiePoppins/0.1.62", s.requetes.first().userAgent)
        assertEquals("chercher ne télécharge rien d'autre", listOf("/versions", "/versions"), s.requetes.map { it.chemin })
    }

    @Test
    fun rechercheImpossible() = ServeurDEssai().use { s ->
        for ((code, ennui) in listOf(403 to Ennui.LIMITE, 429 to Ennui.LIMITE, 404 to Ennui.SITE_MUET, 500 to Ennui.SITE_MUET)) {
            s.reponses["/versions"] = { ServeurDEssai.Reponse(code, "{}".toByteArray()) }
            assertEquals("HTTP $code", Recherche.Ratee(ennui), recuperateur(s).chercher(installee, abis))
        }
        s.reponses["/versions"] = { ServeurDEssai.Reponse(200, "<html>".toByteArray()) }
        assertEquals(Recherche.Ratee(Ennui.SITE_MUET), recuperateur(s).chercher(installee, abis))
    }

    @Test
    fun telechargeEtControle() = ServeurDEssai().use { s ->
        val recus = mutableListOf<Long>()
        val r = recuperateur(s).telecharger(publier(s), progres = { recus += it })
        assertArrayEquals(apk, (r as Recuperation.Prete).apk.readBytes())
        assertEquals("la progression monte", recus.sorted(), recus)
        assertEquals("jusqu'au bout", apk.size.toLong(), recus.last())
        recuperateur(s).nettoyer()
        rienNeReste()
    }

    @Test
    fun unFichierModifieEstRefuseEtEfface() = ServeurDEssai().use { s ->
        val modifie = apk.copyOf().also { it[1000] = (it[1000] + 1).toByte() }
        assertEquals(Recuperation.Ratee(Ennui.FICHIER_REFUSE), recuperateur(s).telecharger(publier(s, modifie)))
        rienNeReste()
        assertEquals("plus gros que prévu", Recuperation.Ratee(Ennui.FICHIER_REFUSE), recuperateur(s).telecharger(publier(s, apk + 1)))
        rienNeReste()
    }

    @Test
    fun sansEmpreinteLisibleLApkNEstMemePasDemande() = ServeurDEssai().use { s ->
        assertEquals(Recuperation.Ratee(Ennui.FICHIER_REFUSE), recuperateur(s).telecharger(publier(s, empreinte = "pas une empreinte")))
        assertTrue(s.requetes.none { it.chemin.endsWith(".apk") })
    }

    @Test
    fun annulerArreteEtEfface() = ServeurDEssai().use { s ->
        var recus = 0L
        val r = recuperateur(s).telecharger(publier(s), progres = { recus = it }, continuer = { recus == 0L })
        assertEquals(Recuperation.Arretee, r)
        assertTrue(recus < apk.size)
        rienNeReste()
    }

    @Test
    fun pasAssezDePlace() = ServeurDEssai().use { s ->
        assertEquals(Recuperation.Ratee(Ennui.PLACE), recuperateur(s, place = 1_000_000).telecharger(publier(s)))
        assertTrue("rien n'est demandé", s.requetes.isEmpty())
    }

    @Test
    fun fichierAbsentOuLimite() = ServeurDEssai().use { s ->
        val v = publier(s)
        s.reponses["/fichiers/v0.1.64/MairiePoppins.apk"] = { ServeurDEssai.Reponse(404) }
        assertEquals(Recuperation.Ratee(Ennui.SITE_MUET), recuperateur(s).telecharger(v))
        s.reponses["/fichiers/v0.1.64/MairiePoppins.apk"] = { ServeurDEssai.Reponse(429) }
        assertEquals(Recuperation.Ratee(Ennui.LIMITE), recuperateur(s).telecharger(v))
        rienNeReste()
    }
}
