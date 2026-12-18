package io.github.auborddulit.mairiepoppins.flux

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/** Ce que donne la lecture de la page d'origine d'une annonce. */
sealed interface LecturePage {
    data class Lue(val paragraphes: List<Paragraphe>) : LecturePage
    /** Pas de réponse du site (ou erreur du site). */
    data object SiteMuet : LecturePage
    /** La page a répondu, mais le texte de l'annonce n'y est pas (la page a changé). */
    data object Illisible : LecturePage
}

/**
 * Lit le texte entier d'une annonce sur sa page d'origine, au moment où on l'ouvre.
 * Seulement pour les flux fabriqués par `flux-conflent` (pour l'instant : fillols.fr), dont on
 * connaît la forme des pages (voir `lecteurs.py` de la fabrique).
 */
class PageOrigine(private val telechargeur: Telechargeur) {
    fun lire(annonce: Annonce): LecturePage {
        val r = telechargeur.telecharger(annonce.lien, accepte = "text/html, application/xhtml+xml;q=0.9, */*;q=0.5")
        val octets = (r as? Reponse.Recue)?.octets ?: return LecturePage.SiteMuet
        val doc = try {
            Jsoup.parse(octets.inputStream(), null, annonce.lien)
        } catch (_: Exception) {
            return LecturePage.Illisible
        }
        return extraire(doc, annonce)?.let { LecturePage.Lue(it) } ?: LecturePage.Illisible
    }

    companion object {
        private val calendrier = Regex("""/([^/]+)/calendrier/[a-z]{2}/?$""")
        private val dateEvenement = Regex("""^Le \d{2}/\d{2}/\d{4}\.""")

        /**
         * Le texte de l'annonce dans la page, ou null s'il n'y est pas.
         * Calendrier de fillols.fr : le bloc `div#item<nom>` ; Actualités : la zone `#divContent .content`.
         * Garde-fou : la page doit parler de la même annonce (son titre y figure), sinon on ne montre rien.
         */
        fun extraire(doc: Document, annonce: Annonce): List<Paragraphe>? {
            val nom = calendrier.find(annonce.lien.substringBefore('?').substringBefore('#'))?.groupValues?.get(1)
            val bloc: Element? = if (nom != null) doc.getElementById("item$nom") else null
            val zone: Element = bloc ?: doc.selectFirst("#divContent .content") ?: doc.selectFirst("#divContent") ?: return null
            if (bloc == null && !contient(zone.text(), annonce.titre)) return null
            var p = Html.depuis(zone, annonce.lien)
            // Le titre en tête du texte ferait doublon avec celui de l'écran.
            while (p.isNotEmpty() && (normal(p.first().texte) == normal(annonce.titre) || normal(p.first().texte) == "actualites")) p = p.drop(1)
            if (p.isEmpty()) return null
            // La date d'un événement (« Le 26/12/2026. ») vient du flux : on la garde en tête.
            val date = annonce.texte.firstOrNull()?.texte?.let { dateEvenement.find(it)?.value }
            if (date != null && !p.first().texte.startsWith(date)) p = listOf(Paragraphe(date)) + p
            return p
        }

        private fun contient(texte: String, titre: String) = normal(texte).contains(normal(titre))

        /** Minuscules, sans accents ni ponctuation, espaces simples : pour comparer deux textes. */
        fun normal(t: String): String = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
            .replace(Regex("""\p{M}+"""), "").lowercase()
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
    }
}
