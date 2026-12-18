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
        private val dateEvenement = Regex("""^Le \d{2}/\d{2}/\d{4}\.""")

        /**
         * Le texte de l'annonce dans la page, ou null s'il n'y est pas.
         * fillols.fr : chaque annonce a sa page ; le texte est dans `#divContent .content`, après le titre.
         * Garde-fou : la page doit parler de la même annonce (son titre y figure), sinon on ne montre rien.
         */
        fun extraire(doc: Document, annonce: Annonce): List<Paragraphe>? {
            val zone: Element = doc.selectFirst("#divContent .content") ?: doc.selectFirst("#divContent") ?: return null
            if (!contient(zone.text(), annonce.titre)) return null
            var p = Html.depuis(zone, annonce.lien)
            // En tête, « actualités » et le titre feraient doublon avec l'écran.
            while (p.isNotEmpty()) {
                val premiere = p.first().texte.substringBefore('\n')
                if (normal(premiere) != normal(annonce.titre) && normal(premiere) != "actualites") break
                val reste = p.first().texte.substringAfter('\n', "")
                p = if (reste.isBlank()) p.drop(1) else listOf(sansPremiereLigne(p.first())) + p.drop(1)
            }
            if (p.isEmpty()) return null
            // La date d'un événement (« Le 26/12/2026. ») vient du flux : on la garde en tête.
            val date = annonce.texte.firstOrNull()?.texte?.let { dateEvenement.find(it)?.value }
            if (date != null && !p.first().texte.startsWith(date)) p = listOf(Paragraphe(date)) + p
            return p
        }

        /** Le paragraphe sans sa première ligne, liens décalés d'autant. */
        private fun sansPremiereLigne(p: Paragraphe): Paragraphe {
            val coupe = p.texte.indexOf('\n') + 1
            return Paragraphe(
                p.texte.substring(coupe),
                p.liens.filter { it.debut >= coupe }.map { it.copy(debut = it.debut - coupe, fin = it.fin - coupe) },
                p.puce,
            )
        }

        private fun contient(texte: String, titre: String) = normal(texte).contains(normal(titre))

        /** Minuscules, sans accents ni ponctuation, espaces simples : pour comparer deux textes. */
        fun normal(t: String): String = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
            .replace(Regex("""\p{M}+"""), "").lowercase()
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
    }
}
