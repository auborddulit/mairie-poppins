package io.github.auborddulit.mairiepoppins

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class JournalDesChangementsTest {
    private val exemple = """
        # Journal des changements

        ## 0.2 — 2027-01-10
        ### Français
        - Lit les flux RSS.
        - Ajoute les puces de filtre.
        ### English
        - Reads RSS feeds.
        - Adds filter chips.

        ## 0.1 — 2026-12-18
        ### Français
        - Premier squelette.
        ### English
        - First skeleton.
    """.trimIndent()

    @Test
    fun litLesVersionsDansLOrdre() {
        val versions = JournalDesChangements.lire(exemple)
        assertEquals(listOf("0.2", "0.1"), versions.map { it.version })
        assertEquals(LocalDate.of(2027, 1, 10), versions[0].date)
        assertEquals(listOf("Lit les flux RSS.", "Ajoute les puces de filtre."), versions[0].francais)
        assertEquals(listOf("Reads RSS feeds.", "Adds filter chips."), versions[0].anglais)
        assertEquals(listOf("First skeleton."), versions[1].anglais)
    }

    @Test
    fun dateIllisibleOuAbsente() {
        val versions = JournalDesChangements.lire("## 0.3 — bientôt\n### English\n- Soon.\n## 0.4\n")
        assertNull(versions[0].date)
        assertEquals(listOf("Soon."), versions[0].anglais)
        assertEquals("0.4", versions[1].version)
    }

    @Test
    fun texteVide() {
        assertTrue(JournalDesChangements.lire("").isEmpty())
    }

    /** Le vrai CHANGELOG.md : chaque version a une date, autant de lignes en français qu'en anglais. */
    @Test
    fun leVraiJournalEstBienForme() {
        val versions = JournalDesChangements.lire(File("../CHANGELOG.md").readText())
        assertTrue("CHANGELOG.md ne contient aucune version", versions.isNotEmpty())
        versions.forEach { v ->
            assertTrue("Version ${v.version} : date absente ou illisible (attendu AAAA-MM-JJ)", v.date != null)
            assertTrue("Version ${v.version} : aucune ligne en français", v.francais.isNotEmpty())
            assertEquals("Version ${v.version} : pas autant de lignes en français qu'en anglais", v.francais.size, v.anglais.size)
        }
    }
}
