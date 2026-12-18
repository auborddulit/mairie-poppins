package io.github.auborddulit.mairiepoppins.flux

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.InputStream
import java.net.URI
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Une entrée telle que lue dans un flux, avant d'être rangée sur le téléphone. */
data class EntreeLue(
    val guid: String,
    val titre: String,
    val lien: String,
    /** Date de publication (millisecondes), si le flux la donne. */
    val date: Long?,
    val extrait: String,
    val image: String?,
    val pdfs: List<String>,
    /** Le texte de l'annonce tel que le flux le donne, en paragraphes. */
    val texte: List<Paragraphe> = emptyList(),
    /** Le flux donne le texte entier (content:encoded, contenu Atom), pas seulement un résumé. */
    val complet: Boolean = false,
    /** Les catégories de l'entrée (`category`), telles que le site les nomme. */
    val categories: List<String> = emptyList(),
    /** Ce que le flux dit lui-même de l'entrée, avec des mots fixes (flux-conflent). */
    val reperes: Reperes = Reperes(),
)

/** Le flux n'est pas un flux RSS ou Atom lisible. */
class FluxIllisible(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Lit un flux RSS 2.0 (ou Atom). Le lecteur XML est donné de l'extérieur : celui d'Android
 * dans l'appli (`Xml.newPullParser()`), kxml2 dans les essais. Il ne charge aucune ressource
 * extérieure (pas d'entité ni de DTD distante).
 */
object LecteurFlux {
    private const val ATOM = "http://www.w3.org/2005/Atom"
    private const val MEDIA = "http://search.yahoo.com/mrss/"
    private const val CONTENT = "http://purl.org/rss/1.0/modules/content/"
    private const val DC = "http://purl.org/dc/elements/1.1/"
    private const val EV = "http://purl.org/rss/1.0/modules/event/"

    /** Les catégories à mots fixes de flux-conflent : elles vont dans les repères, pas dans les catégories du site. */
    private val DOMAINES = setOf(Reperes.RUBRIQUE, Reperes.TYPE, Reperes.COMMUNE)

    fun lire(parser: XmlPullParser, entree: InputStream, adresse: String): List<EntreeLue> {
        try {
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(entree, null)
            var evenement = parser.next()
            while (evenement != XmlPullParser.START_TAG && evenement != XmlPullParser.END_DOCUMENT) evenement = parser.next()
            if (evenement == XmlPullParser.END_DOCUMENT) throw FluxIllisible("document vide")
            val racine = parser.name
            if (racine != "rss" && racine != "feed" && racine != "RDF") throw FluxIllisible("ce n'est pas un flux : <$racine>")

            val entrees = mutableListOf<EntreeLue>()
            var complet = false
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && (parser.name == "item" || parser.name == "entry")) {
                    lireEntree(parser, adresse)?.let(entrees::add)
                }
                if (parser.eventType == XmlPullParser.END_TAG && parser.depth == 1) complet = true
            }
            // Un flux coupé en route (téléchargement interrompu) n'est pas lu à moitié.
            if (!complet) throw FluxIllisible("flux incomplet")
            return entrees
        } catch (e: XmlPullParserException) {
            throw FluxIllisible("XML illisible", e)
        }
    }

    private fun lireEntree(p: XmlPullParser, adresse: String): EntreeLue? {
        val profondeur = p.depth
        var titre = ""
        var lien = ""
        var guid = ""
        var date: Long? = null
        var description = ""
        var contenu = ""
        var image: String? = null
        val pdfs = mutableListOf<String>()
        val categories = mutableListOf<String>()
        val domaines = mutableMapOf<String, String>()
        var debut: String? = null
        var fin: String? = null
        var lieu: String? = null
        var dateDocument: String? = null

        while (true) {
            val ev = p.next()
            if (ev == XmlPullParser.END_DOCUMENT) break
            if (ev == XmlPullParser.END_TAG && p.depth == profondeur) break
            if (ev != XmlPullParser.START_TAG || p.depth != profondeur + 1) continue
            val ns = p.namespace.orEmpty()
            when (p.name) {
                "title" -> titre = Texte.depuisHtml(texte(p))
                "link" -> if (ns == ATOM) {
                    val rel = p.getAttributeValue(null, "rel")
                    val href = p.getAttributeValue(null, "href")
                    if (href != null && (rel == null || rel == "alternate") && lien.isEmpty()) lien = href
                    if (href != null && rel == "enclosure") {
                        media(href, p.getAttributeValue(null, "type"), null, pdfs)?.let { if (image == null) image = it }
                    }
                    sauter(p)
                } else {
                    lien = texte(p).trim()
                }
                "guid", "id" -> guid = texte(p).trim()
                "pubDate", "published", "issued" -> date = lireDate(texte(p)) ?: date
                "date" -> {
                    val t = texte(p).trim()
                    // dc:date sans heure (flux-conflent) : la date de la séance ou de l'acte, pas celle de publication.
                    if (ns == DC && Reperes.estDateSeule(t)) dateDocument = dateDocument ?: t
                    else lireDate(t)?.let { if (date == null) date = it }
                }
                "updated", "modified" -> lireDate(texte(p))?.let { if (date == null) date = it }
                "startdate" -> if (ns == EV) debut = texte(p).trim().ifEmpty { null } ?: debut else sauter(p)
                "enddate" -> if (ns == EV) fin = texte(p).trim().ifEmpty { null } ?: fin else sauter(p)
                "location" -> if (ns == EV) lieu = Texte.depuisHtml(texte(p)).trim().ifEmpty { null } ?: lieu else sauter(p)
                "description", "summary" -> description = texte(p)
                "encoded" -> if (ns == CONTENT) contenu = texte(p) else sauter(p)
                "content" -> if (ns == MEDIA) {
                    media(p.getAttributeValue(null, "url"), p.getAttributeValue(null, "type"), p.getAttributeValue(null, "medium"), pdfs)
                        ?.let { if (image == null) image = it }
                    sauter(p)
                } else {
                    contenu = texte(p)
                }
                "category" -> if (ns == ATOM) {
                    p.getAttributeValue(null, "term")?.trim()?.takeIf { it.isNotEmpty() }?.let(categories::add)
                    sauter(p)
                } else {
                    val domaine = p.getAttributeValue(null, "domain")?.trim()?.lowercase()
                    val valeur = Texte.depuisHtml(texte(p)).trim()
                    when {
                        valeur.isEmpty() -> Unit
                        domaine in DOMAINES -> domaines.putIfAbsent(domaine!!, valeur.lowercase())
                        else -> categories += valeur
                    }
                }
                "thumbnail" -> {
                    if (ns == MEDIA && image == null) image = p.getAttributeValue(null, "url")
                    sauter(p)
                }
                "enclosure" -> {
                    media(p.getAttributeValue(null, "url"), p.getAttributeValue(null, "type"), null, pdfs)
                        ?.let { if (image == null) image = it }
                    sauter(p)
                }
                else -> sauter(p)
            }
        }

        val lienAbsolu = absolue(adresse, lien) ?: ""
        if (titre.isEmpty() && lienAbsolu.isEmpty()) return null
        val texteHtml = description.ifBlank { contenu }
        val complet = contenu.isNotBlank()
        if (image == null) image = Texte.premiereImage(description) ?: Texte.premiereImage(contenu)
        return EntreeLue(
            guid = guid.ifEmpty { lienAbsolu }.ifEmpty { titre },
            titre = titre,
            lien = lienAbsolu,
            date = date,
            extrait = Texte.extrait(Texte.depuisHtml(texteHtml)),
            image = image?.let { absolue(adresse, it) }?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
            pdfs = pdfs.mapNotNull { absolue(adresse, it) }.distinct(),
            texte = Html.paragraphes(if (complet) contenu else description, lienAbsolu.ifEmpty { adresse }),
            complet = complet,
            categories = categories.distinct(),
            reperes = Reperes(
                rubrique = domaines[Reperes.RUBRIQUE], type = domaines[Reperes.TYPE], commune = domaines[Reperes.COMMUNE],
                debut = debut, fin = fin, lieu = lieu, date = dateDocument,
            ),
        )
    }

    /** Une pièce jointe : rangée dans [pdfs] si c'est un PDF ; renvoyée si c'est une image. */
    private fun media(url: String?, type: String?, medium: String?, pdfs: MutableList<String>): String? {
        if (url.isNullOrBlank()) return null
        val t = type.orEmpty().lowercase()
        return when {
            t == "application/pdf" || url.lowercase().substringBefore('?').endsWith(".pdf") -> { pdfs += url; null }
            t.startsWith("image/") || medium == "image" -> url
            else -> null
        }
    }

    /** Le texte d'un élément, y compris celui de ses sous-éléments (contenu Atom en XHTML). */
    private fun texte(p: XmlPullParser): String {
        val sb = StringBuilder()
        var niveau = 1
        while (niveau > 0) {
            when (p.next()) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF -> sb.append(p.text)
                XmlPullParser.START_TAG -> niveau++
                XmlPullParser.END_TAG -> niveau--
                XmlPullParser.END_DOCUMENT -> niveau = 0
            }
        }
        return sb.toString()
    }

    private fun sauter(p: XmlPullParser) {
        var niveau = 1
        while (niveau > 0) {
            when (p.next()) {
                XmlPullParser.START_TAG -> niveau++
                XmlPullParser.END_TAG -> niveau--
                XmlPullParser.END_DOCUMENT -> niveau = 0
            }
        }
    }

    private fun absolue(base: String, lien: String): String? = try {
        if (lien.isBlank()) null else URI(base).resolve(lien.trim().replace(" ", "%20")).toString()
    } catch (_: Exception) {
        null
    }

    /** Date RSS (« Thu, 17 Dec 2026 09:15:00 GMT ») ou Atom (« 2026-12-17T09:15:00+01:00 ») → millisecondes. */
    fun lireDate(texte: String): Long? {
        val t = texte.trim()
        if (t.isEmpty()) return null
        return try {
            ZonedDateTime.parse(t, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            try {
                OffsetDateTime.parse(t).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
