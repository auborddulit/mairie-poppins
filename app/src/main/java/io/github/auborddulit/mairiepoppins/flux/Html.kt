package io.github.auborddulit.mairiepoppins.flux

import kotlinx.serialization.Serializable
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.net.URI

/** Un lien dans un paragraphe : de [debut] (inclus) à [fin] (exclu). */
@Serializable
data class Lien(val debut: Int, val fin: Int, val adresse: String)

/** Un paragraphe du texte d'une annonce, avec ses liens. [puce] : élément de liste. Un « \n » : retour à la ligne. */
@Serializable
data class Paragraphe(val texte: String, val liens: List<Lien> = emptyList(), val puce: Boolean = false)

/**
 * Du HTML (flux ou page d'origine) au texte d'une annonce : des paragraphes simples, avec leurs liens.
 * Aucune image, aucun style, aucun script : seulement le texte.
 */
object Html {
    private val blocs = setOf(
        "p", "div", "section", "article", "header", "footer", "main", "aside", "blockquote", "figure", "figcaption",
        "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "li", "table", "tr", "dl", "dt", "dd", "pre", "address", "hr",
    )
    private val ignores = setOf("script", "style", "noscript", "template", "iframe", "svg", "button", "form", "nav")
    private val emoji = Regex("""wp-smiley|/images/core/emoji/""", RegexOption.IGNORE_CASE)
    private val piedWordPress = Regex("""^The post\s.+\sfirst appeared on\s.+$""")
    private val suiteWordPress = Regex("""\s*\[(…|\.\.\.)]\s*$""")
    private val invisibles = Regex("""[\uFEFF\u200B]""")

    /** [adresse] sert à compléter les liens relatifs. */
    fun paragraphes(html: String, adresse: String): List<Paragraphe> {
        if (html.isBlank()) return emptyList()
        return depuis(Jsoup.parseBodyFragment(html, adresse).body(), adresse)
    }

    /** Les paragraphes d'un élément déjà lu (page d'origine). */
    fun depuis(racine: Element, adresse: String): List<Paragraphe> {
        val sortie = mutableListOf<Paragraphe>()
        val courant = Morceau()
        fun finir(puce: Boolean = false) {
            courant.versParagraphe(puce)?.let { p ->
                if (!piedWordPress.matches(p.texte)) sortie += p
            }
            courant.vider()
        }

        fun parcourir(n: Node, dansPuce: Boolean) {
            when (n) {
                is TextNode -> courant.ajouter(n.wholeText)
                is Element -> {
                    val nom = n.normalName()
                    when {
                        nom in ignores -> return
                        nom == "br" -> {
                            // Un retour à la ligne ; deux de suite (ligne vide) : un nouveau paragraphe.
                            if (courant.finitParUnRetour()) finir(dansPuce) else courant.retour()
                            return
                        }
                        nom == "img" -> {
                            if (emoji.containsMatchIn(n.outerHtml())) courant.ajouter(n.attr("alt"))
                            return
                        }
                        nom == "a" && cible(n, adresse) != null -> {
                            courant.debutLien(cible(n, adresse)!!)
                            n.childNodes().forEach { parcourir(it, dansPuce) }
                            courant.finLien()
                            return
                        }
                    }
                    val bloc = nom in blocs
                    val puce = nom == "li"
                    if (bloc) finir(dansPuce)
                    n.childNodes().forEach { parcourir(it, dansPuce || puce) }
                    if (bloc) finir(dansPuce || puce)
                }
            }
        }
        racine.childNodes().forEach { parcourir(it, false) }
        finir()
        // Coupe un « [...] » de WordPress au bout du dernier paragraphe.
        if (sortie.isNotEmpty()) {
            val d = sortie.last()
            val t = suiteWordPress.replace(d.texte, "…")
            if (t != d.texte) sortie[sortie.lastIndex] = d.copy(texte = t, liens = d.liens.filter { it.fin <= t.length })
        }
        return sortie
    }

    /** Le texte simple de paragraphes, sur une ligne (pour l'extrait des cartes). */
    fun enLigne(paragraphes: List<Paragraphe>): String = paragraphes.joinToString(" ") { it.texte.replace('\n', ' ') }

    private fun cible(a: Element, base: String): String? =
        lienValable(a.absUrl("href").ifEmpty { absolue(base, a.attr("href")) })

    private fun lienValable(adresse: String?): String? {
        val a = adresse?.trim().orEmpty()
        return a.takeIf { it.startsWith("https://") || it.startsWith("http://") || it.startsWith("mailto:") || it.startsWith("tel:") }
    }

    private fun absolue(base: String, lien: String): String? = try {
        if (lien.isBlank()) null else URI(base).resolve(lien.trim().replace(" ", "%20")).toString()
    } catch (_: Exception) {
        null
    }

    /** Le paragraphe en cours d'écriture : le texte, les espaces à fusionner, et les liens. */
    private class Morceau {
        private val sb = StringBuilder()
        private val liens = mutableListOf<Lien>()
        private var lienOuvert: Pair<Int, String>? = null

        /** Ajoute du texte ; tout blanc (espace, tabulation, retour à la ligne) devient une seule espace. */
        fun ajouter(brut: String) {
            for (ch in invisibles.replace(brut, "")) {
                if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r' || ch == '\u000C') espace() else sb.append(ch)
            }
        }

        private fun espace() {
            if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\u00A0' && sb.last() != '\n') sb.append(' ')
        }

        fun retour() {
            while (sb.isNotEmpty() && sb.last() == ' ') sb.setLength(sb.length - 1)
            if (sb.isNotEmpty()) sb.append('\n')
        }

        fun finitParUnRetour(): Boolean = sb.isNotEmpty() && sb.last() == '\n' 

        fun debutLien(adresse: String) {
            lienOuvert = sb.length to adresse
        }

        fun finLien() {
            val (debut, adresse) = lienOuvert ?: return
            lienOuvert = null
            var d = debut
            while (d < sb.length && sb[d] == ' ') d++
            var f = sb.length
            while (f > d && sb[f - 1] == ' ') f--
            if (f > d) liens += Lien(d, f, adresse)
        }

        fun versParagraphe(puce: Boolean): Paragraphe? {
            var debut = 0
            while (debut < sb.length && sb[debut].let { it == ' ' || it == '\u00A0' || it == '\n' }) debut++
            var fin = sb.length
            while (fin > debut && sb[fin - 1].let { it == ' ' || it == '\u00A0' || it == '\n' }) fin--
            if (fin <= debut) return null
            val texte = sb.substring(debut, fin)
            val l = liens.mapNotNull { x ->
                val d = (x.debut - debut).coerceAtLeast(0)
                val f = (x.fin - debut).coerceAtMost(texte.length)
                if (f > d) Lien(d, f, x.adresse) else null
            }
            return Paragraphe(texte, l, puce)
        }

        fun vider() {
            sb.setLength(0); liens.clear(); lienOuvert = null
        }
    }
}
