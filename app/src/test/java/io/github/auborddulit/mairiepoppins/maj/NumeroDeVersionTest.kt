package io.github.auborddulit.mairiepoppins.maj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumeroDeVersionTest {
    private fun v(texte: String) = NumeroDeVersion.lire(texte)!!

    @Test
    fun compareNombreParNombre() {
        assertTrue("comme un texte, 0.1.100 viendrait avant 0.1.99", v("0.1.100") > v("0.1.99"))
        assertTrue(v("0.1.64") > v("0.1.9"))
        assertTrue(v("0.2.1") > v("0.1.500"))
        assertTrue(v("0.10.0") > v("0.9.9"))
        assertTrue(v("1.0.0") > v("0.99.99"))
        assertEquals(0, v("0.1.62").compareTo(v("0.1.62")))
        assertEquals(v("0.1.62"), v("0.1.062"))
    }

    @Test
    fun litLesEtiquettes() {
        assertEquals(NumeroDeVersion(0, 1, 62), NumeroDeVersion.deLEtiquette("v0.1.62"))
        assertEquals("0.1.62", NumeroDeVersion.deLEtiquette("v0.1.62").toString())
        for (autre in listOf("latest", "0.1.62", "v0.1", "v0.1.62-essai", "v0.1.62.1", "v0.1.x", "version 0.1.62", "v", "", "v0.1.99999999999")) {
            assertNull("« $autre » n'est pas une version", NumeroDeVersion.deLEtiquette(autre))
        }
    }
}
