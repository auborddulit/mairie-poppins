package io.github.auborddulit.mairiepoppins.flux

/** Petits outils de texte pour les flux : du HTML au texte simple, et l'extrait des cartes. */
object Texte {
    private val blocsCaches = Regex("""<(script|style)\b[^>]*>.*?</\1\s*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val coupures = Regex("""<\s*(br|/p|/div|/li|/h[1-6])\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val balises = Regex("""<[^>]*>""")
    private val entites = Regex("""&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);""")
    private val espaces = Regex("""[ \t]+""")
    private val image = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val src = Regex("""\bsrc\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val alt = Regex("""\balt\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    /** Sur Catllar (WordPress), les émojis sont de petites images : on garde l'émoji, pas l'image. */
    private val emoji = Regex("""wp-smiley|/images/core/emoji/""", RegexOption.IGNORE_CASE)
    /** Phrase ajoutée par WordPress à la fin des flux : « The post … first appeared on … ». */
    private val piedWordPress = Regex("""<p>\s*The post\s.*?\sfirst appeared on\s.*?</p>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val piedWordPressTexte = Regex("""\s*The post\s.+\sfirst appeared on\s.+$""")
    /** Caractères invisibles laissés au début de certains titres (Wix). */
    private val invisibles = Regex("""[\uFEFF\u200B]""")
    private val suiteWordPress = Regex("""\s*\[(…|\.\.\.)]\s*$""")

    private val nommees = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to "\u00A0",
        "laquo" to "«", "raquo" to "»", "hellip" to "…", "rsquo" to "’", "lsquo" to "‘", "ldquo" to "“",
        "rdquo" to "”", "ndash" to "–", "mdash" to "—", "euro" to "€", "eacute" to "é", "egrave" to "è",
        "ecirc" to "ê", "agrave" to "à", "acirc" to "â", "ccedil" to "ç", "ocirc" to "ô", "ucirc" to "û",
        "ugrave" to "ù", "icirc" to "î", "iuml" to "ï", "euml" to "ë", "Eacute" to "É", "Agrave" to "À",
        "deg" to "°", "middot" to "·", "oelig" to "œ",
    )

    /** Remplace &amp;, &#8217;, &#x2019;… par leur caractère. Une entité inconnue reste telle quelle. */
    fun decoderEntites(texte: String): String = entites.replace(texte) { m ->
        val e = m.groupValues[1]
        val code = when {
            e.startsWith("#x") || e.startsWith("#X") -> e.substring(2).toIntOrNull(16)
            e.startsWith("#") -> e.substring(1).toIntOrNull()
            else -> null
        }
        when {
            code != null && Character.isValidCodePoint(code) -> String(Character.toChars(code))
            code == null -> nommees[e] ?: m.value
            else -> m.value
        }
    }

    /** Du HTML (ou du texte) au texte simple, sur une seule ligne. Les espaces insécables restent. */
    fun depuisHtml(html: String): String {
        var t = blocsCaches.replace(html, " ")
        t = piedWordPress.replace(t, " ")
        t = image.replace(t) { m -> if (emoji.containsMatchIn(m.value)) alt.find(m.value)?.groupValues?.get(1).orEmpty() else " " }
        t = coupures.replace(t, " ")
        t = balises.replace(t, "")
        t = decoderEntites(t)
        t = invisibles.replace(t, "")
        t = espaces.replace(t.replace('\n', ' ').replace('\r', ' '), " ").trim()
        t = piedWordPressTexte.replace(t, "")
        return suiteWordPress.replace(t, "…").trim()
    }

    /** L'extrait d'une carte : au plus [longueur] caractères, coupé à la fin d'un mot. */
    fun extrait(texte: String, longueur: Int = 280): String {
        if (texte.length <= longueur) return texte
        val coupe = texte.substring(0, longueur)
        val fin = coupe.lastIndexOf(' ').takeIf { it > longueur / 2 } ?: longueur
        return coupe.substring(0, fin).trimEnd(' ', ',', ';', ':', '.') + "…"
    }

    /** La première image d'un morceau de HTML, s'il y en a une. */
    fun premiereImage(html: String): String? = image.findAll(html)
        .filterNot { emoji.containsMatchIn(it.value) }
        .firstNotNullOfOrNull { src.find(it.value)?.groupValues?.get(1) }
        ?.let(::decoderEntites)
}
