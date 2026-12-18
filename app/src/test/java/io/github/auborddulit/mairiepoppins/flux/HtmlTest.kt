package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlTest {
    private val base = "https://catllar.fr/article/"

    @Test
    fun paragraphesEtEspaces() {
        val p = Html.paragraphes("<p>Premier   paragraphe,\n sur deux lignes.</p><p>Second <br> avec un retour.</p><p> </p>", base)
        assertEquals(listOf("Premier paragraphe, sur deux lignes.", "Second\navec un retour."), p.map { it.texte })
        // Deux retours à la ligne de suite : un nouveau paragraphe (pages de fillols.fr).
        assertEquals(listOf("Un", "Deux"), Html.paragraphes("Un<br /><br />Deux<br />", base).map { it.texte })
        assertEquals("Un Deux", Html.enLigne(Html.paragraphes("Un<br>Deux", base)))
    }

    @Test
    fun espacesInsecablesGardees() {
        assertEquals("10\u00A0h", Html.paragraphes("<p>10&nbsp;h</p>", base).single().texte)
    }

    @Test
    fun liensCompletesEtPlaces() {
        val p = Html.paragraphes("""<p>Voir <a href="/doc">le   document</a> et <a href="javascript:x()">rien</a>.</p>""", base).single()
        assertEquals("Voir le document et rien.", p.texte)
        assertEquals(listOf(Lien(5, 16, "https://catllar.fr/doc")), p.liens)
        assertEquals("le document", p.texte.substring(p.liens[0].debut, p.liens[0].fin))
    }

    @Test
    fun listes() {
        val p = Html.paragraphes("<p>Interdits :</p><ul><li>feu</li><li><p>barbecue</p></li></ul>", base)
        assertEquals(listOf("Interdits :" to false, "feu" to true, "barbecue" to true), p.map { it.texte to it.puce })
    }

    @Test
    fun wordPress() {
        val html = """<p class="wp-block-paragraph"><img src="https://s.w.org/images/core/emoji/17.0.2/72x72/26a0.png" alt="⚠" class="wp-smiley" /> Rue barrée</p>
            <figure><img src="https://catllar.fr/photo.jpg" alt="Photo"></figure>
            <p>The post <a href="https://catllar.fr/x">X</a> first appeared on <a href="https://catllar.fr">Mairie</a>.</p>"""
        assertEquals(listOf("⚠ Rue barrée"), Html.paragraphes(html, base).map { it.texte })
        assertEquals("Le début…", Html.paragraphes("<p>Le début [&hellip;]</p>", base).single().texte)
    }

    @Test
    fun rienDeCache() {
        val p = Html.paragraphes("<script>alert(1)</script><style>p{}</style><p>Texte\uFEFF</p>", base)
        assertEquals(listOf("Texte"), p.map { it.texte })
        assertTrue(Html.paragraphes("", base).isEmpty())
    }
}
