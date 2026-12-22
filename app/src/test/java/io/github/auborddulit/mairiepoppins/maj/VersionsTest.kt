package io.github.auborddulit.mairiepoppins.maj

import io.github.auborddulit.mairiepoppins.Adresses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {
    private val reponse = VersionsTest::class.java.getResource("/maj/versions.json")!!.readText()
    private val publiees = Versions.lire(reponse)!!
    private val pixel = listOf("arm64-v8a", "armeabi-v7a", "armeabi")

    private fun plusRecente(installee: String, liste: List<VersionPubliee> = publiees) =
        Versions.plusRecente(liste, NumeroDeVersion.lire(installee)!!, pixel, Adresses.FICHIERS_DES_VERSIONS)

    @Test
    fun litLaReponseDeGitHub() {
        assertEquals(8, publiees.size)
        val v = plusRecente("0.1.62")!!
        // Ni le brouillon (101), ni la version d'essai (100), ni celles sans APK (99) ou sans empreinte (98), ni « latest ».
        assertEquals("0.1.64", v.numero)
        assertEquals("https://github.com/auborddulit/mairie-poppins/releases/download/v0.1.64/MairiePoppins.apk", v.adresseApk)
        assertEquals("https://github.com/auborddulit/mairie-poppins/releases/download/v0.1.64/MairiePoppins.apk.sha256", v.adresseEmpreinte)
        assertEquals(2_376_890L, v.taille)
        assertEquals(1_797_945_538_000L, v.publieeLe)
    }

    @Test
    fun rienDePlusRecent() {
        assertNull("la même version", plusRecente("0.1.64"))
        assertNull("une version plus récente que la publiée", plusRecente("0.2.1"))
        assertNull("aucune version publiée", plusRecente("0.1.1", emptyList()))
    }

    @Test
    fun reponsesInattendues() {
        assertNull(Versions.lire("""{"message":"API rate limit exceeded"}"""))
        assertNull(Versions.lire("<html>panne</html>"))
        assertNull(Versions.lire(""))
        assertEquals(emptyList<VersionPubliee>(), Versions.lire("[]"))
        // Des champs vides ou absents ne font rien planter.
        val incompletes = Versions.lire("""[{}, {"tag_name":"v0.1.70","body":null,"assets":null,"published_at":"hier"}]""")!!
        assertNull(plusRecente("0.1.1", incompletes))
    }

    @Test
    fun unFichierVenuDAilleursNEstPasPropose() {
        val ailleurs = publiees.map { v -> v.copy(fichiers = v.fichiers.map { it.copy(adresse = it.adresse.replace("github.com", "exemple.fr")) }) }
        assertNull(plusRecente("0.1.1", ailleurs))
        val sansChiffrement = publiees.map { v -> v.copy(fichiers = v.fichiers.map { it.copy(adresse = it.adresse.replace("https:", "http:")) }) }
        assertNull(plusRecente("0.1.1", sansChiffrement))
    }

    @Test
    fun lesAdressesSontEnHttps() {
        assertTrue(Adresses.VERSIONS.startsWith("https://api.github.com/"))
        assertTrue(Adresses.FICHIERS_DES_VERSIONS.startsWith("https://github.com/"))
    }

    private fun apk(nom: String) = FichierPublie(nom, "https://exemple.fr/$nom", 10)

    @Test
    fun unSeulApkVaPartout() {
        val seul = listOf(apk("MairiePoppins.apk.sha256"), apk("MairiePoppins.apk"))
        assertEquals("MairiePoppins.apk", Versions.choisirApk(seul, pixel)?.nom)
        assertEquals("MairiePoppins.apk", Versions.choisirApk(seul, emptyList())?.nom)
    }

    @Test
    fun lApkDuProcesseurDuTelephone() {
        val tous = listOf("x86", "x86_64", "armeabi-v7a", "arm64-v8a").map { apk("App-$it.apk") }
        val avecUniversel = tous + apk("App.apk")
        assertEquals("App-arm64-v8a.apk", Versions.choisirApk(avecUniversel, pixel)?.nom)
        assertEquals("App-armeabi-v7a.apk", Versions.choisirApk(avecUniversel, listOf("armeabi-v7a", "armeabi"))?.nom)
        // « x86 » est aussi dans « x86_64 » : ne pas les confondre.
        assertEquals("App-x86.apk", Versions.choisirApk(tous.reversed(), listOf("x86"))?.nom)
        assertEquals("App-x86_64.apk", Versions.choisirApk(tous, listOf("x86_64", "x86"))?.nom)
        // Un processeur sans APK à lui prend celui qui va partout, jamais celui d'un autre.
        assertEquals("App.apk", Versions.choisirApk(avecUniversel, listOf("riscv64"))?.nom)
        assertNull(Versions.choisirApk(tous, listOf("riscv64")))
        assertNull(Versions.choisirApk(listOf(apk("notes.txt")), pixel))
        assertNull("fichier vide", Versions.choisirApk(listOf(apk("App.apk").copy(taille = 0)), pixel))
    }

    @Test
    fun seulesLesLignesNouvellesSontMontrees() {
        val journal = "# Journal\n\n## 0.1 — 2026-12-18\n### Français\n- Ligne déjà connue.\n### English\n- Known line.\n"
        val notes = plusRecente("0.1.62")!!.notes
        // Ni ce que le téléphone a déjà, ni la liste des commits qui suit.
        assertEquals(listOf("Nouvelle ligne."), Versions.nouveautes(notes, journal, enFrancais = true))
        assertEquals(listOf("New line."), Versions.nouveautes(notes, journal, enFrancais = false))
        assertEquals(emptyList<String>(), Versions.nouveautes("", journal, enFrancais = true))
    }
}
