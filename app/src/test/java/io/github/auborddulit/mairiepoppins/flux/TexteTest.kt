package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TexteTest {
    @Test
    fun entites() {
        assertEquals("L’été & « l'hiver » …", Texte.decoderEntites("L&#8217;&eacute;t&eacute; &amp; &laquo; l&#x27;hiver &raquo; &hellip;"))
        assertEquals("&inconnue;", Texte.decoderEntites("&inconnue;"))
    }

    @Test
    fun htmlVersTexte() {
        assertEquals(
            "Titre Premier paragraphe. Second, en gras.",
            Texte.depuisHtml("<h2>Titre</h2><p>Premier   paragraphe.</p>\n<p>Second, <b>en gras</b>.</p><script>alert(1)</script>"),
        )
    }

    @Test
    fun suiteWordPress() {
        assertEquals("Le début…", Texte.depuisHtml("Le début [&hellip;]"))
        assertEquals("Le début…", Texte.depuisHtml("Le début [...]"))
    }

    @Test
    fun espacesInsecablesGardees() {
        assertEquals("10\u00A0h", Texte.depuisHtml("10&nbsp;h"))
    }

    @Test
    fun caracteresInvisiblesRetires() {
        assertEquals("Programme", Texte.depuisHtml("\uFEFF\uFEFF Programme"))
    }

    @Test
    fun piedDeWordPressRetire() {
        assertEquals("Texte.", Texte.depuisHtml("<p>Texte.</p>\n<p>The post <a href=\"https://a.fr/x\">X</a> first appeared on <a href=\"https://a.fr\">A</a>.</p>"))
        assertEquals("Texte.", Texte.depuisHtml("Texte. The post X first appeared on A."))
    }

    @Test
    fun extraitCoupeAUnMot() {
        val long = "mot ".repeat(100).trim()
        val e = Texte.extrait(long, 50)
        assertTrue(e.length <= 51)
        assertTrue(e.endsWith("mot…"))
        assertEquals("court", Texte.extrait("court", 50))
    }

    @Test
    fun premiereImage() {
        assertEquals("https://a.fr/i.jpg?x=1&y=2", Texte.premiereImage("""<p><img class="a" src="https://a.fr/i.jpg?x=1&amp;y=2" /></p>"""))
        assertNull(Texte.premiereImage("<p>rien</p>"))
        assertEquals(
            "https://a.fr/vraie.jpg",
            Texte.premiereImage("""<img src="https://s.w.org/images/core/emoji/17.0.2/72x72/26a0.png" alt="⚠" class="wp-smiley" /><img src="https://a.fr/vraie.jpg">"""),
        )
    }
}
