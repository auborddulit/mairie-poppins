package io.github.auborddulit.mairiepoppins

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Les textes de l'appli : tous en anglais et en français, et le français tutoie. */
class TextesTest {
    private fun lire(dossier: String): Map<String, Pair<String, Boolean>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$dossier/strings.xml"))
        val noeuds = doc.getElementsByTagName("string")
        return (0 until noeuds.length).associate { i ->
            val e = noeuds.item(i) as Element
            e.getAttribute("name") to (e.textContent to (e.getAttribute("translatable") != "false"))
        }
    }

    private val anglais = lire("values")
    private val francais = lire("values-fr")

    @Test
    fun chaqueTexteATraduireExisteEnFrancais() {
        val manquants = anglais.filter { it.value.second }.keys - francais.keys
        assertEquals("Textes sans version française : $manquants", emptySet<String>(), manquants)
    }

    @Test
    fun aucunTexteFrancaisEnTrop() {
        val enTrop = francais.keys - anglais.filter { it.value.second }.keys
        assertEquals("Textes français sans version anglaise (ou non traduisibles) : $enTrop", emptySet<String>(), enTrop)
    }

    @Test
    fun leFrancaisTutoie() {
        val vouvoiement = Regex("""\b(vous|votre|vos)\b""", RegexOption.IGNORE_CASE)
        val fautifs = francais.filter { vouvoiement.containsMatchIn(it.value.first) }.keys
        assertTrue("Vouvoiement dans : $fautifs", fautifs.isEmpty())
    }
}
