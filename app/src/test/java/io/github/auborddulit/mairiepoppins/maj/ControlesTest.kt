package io.github.auborddulit.mairiepoppins.maj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ControlesTest {
    @get:Rule
    val dossier = TemporaryFolder()

    private val a = "4fe25c562c0bb8446b7cd01ec2776283228a8a1931ee6eb03bc07d598c798fa9"
    private val b = "f86fb8d354ee566d8ef6500e3ebc5c53166d81ced02bf35351cf98db2d847067"

    @Test
    fun litLeFichierSha256() {
        assertEquals(a, Controles.empreintePubliee("$a  MairiePoppins.apk\n", "MairiePoppins.apk"))
        assertEquals("forme binaire", a, Controles.empreintePubliee("$a *MairiePoppins.apk", "MairiePoppins.apk"))
        assertEquals("majuscules, fin de ligne de Windows", a, Controles.empreintePubliee("${a.uppercase()}  MairiePoppins.apk\r\n", "MairiePoppins.apk"))
        assertEquals("plusieurs fichiers", b, Controles.empreintePubliee("$a  Autre.apk\n$b  MairiePoppins.apk\n", "MairiePoppins.apk"))
    }

    @Test
    fun refuseUnFichierSha256Inattendu() {
        assertNull(Controles.empreintePubliee("$a  Autre.apk", "MairiePoppins.apk"))
        assertNull("empreinte sans nom", Controles.empreintePubliee(a, "MairiePoppins.apk"))
        assertNull("trop courte", Controles.empreintePubliee("${a.drop(1)}  MairiePoppins.apk", "MairiePoppins.apk"))
        assertNull(Controles.empreintePubliee("<html>Not Found</html>", "MairiePoppins.apk"))
        assertNull(Controles.empreintePubliee("", "MairiePoppins.apk"))
    }

    @Test
    fun calculeLEmpreinteDUnFichier() {
        val f = dossier.newFile().apply { writeText("abc") }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Controles.empreinte(f))
    }

    private val installee = IdentiteAppli("io.github.auborddulit.mairiepoppins", 62, setOf("notre-certificat"))

    @Test
    fun accepteLaVersionSuivante() {
        assertNull(Controles.refus(installee.copy(numero = 63), installee))
    }

    @Test
    fun refuseToutLeReste() {
        val suivante = installee.copy(numero = 63)
        assertEquals(Refus.ILLISIBLE, Controles.refus(null, installee))
        assertEquals(Refus.AUTRE_APPLI, Controles.refus(suivante.copy(identifiant = "io.github.auborddulit.mairiepoppins.essai"), installee))
        assertEquals("la même version", Refus.PAS_PLUS_RECENT, Controles.refus(installee, installee))
        assertEquals("une version plus ancienne", Refus.PAS_PLUS_RECENT, Controles.refus(installee.copy(numero = 61), installee))
        assertEquals(Refus.AUTRE_SIGNATURE, Controles.refus(suivante.copy(certificats = setOf("autre")), installee))
        assertEquals("un certificat en trop", Refus.AUTRE_SIGNATURE, Controles.refus(suivante.copy(certificats = setOf("notre-certificat", "autre")), installee))
        assertEquals("certificat illisible", Refus.AUTRE_SIGNATURE, Controles.refus(suivante.copy(certificats = emptySet()), installee.copy(certificats = emptySet())))
    }
}
