package io.github.auborddulit.mairiepoppins.flux

import java.text.Normalizer

/**
 * Les rubriques d'une source, pour « Me prévenir pour » (choix du 18 décembre 2026, après l'analyse de la navigation).
 * Les arrêtés et délibérations ne préviennent pas au départ : ce sont eux qui feraient « trop de notifications ».
 */
enum class Rubrique {
    ANNONCES, AGENDA, CONSEIL, ACTES, BULLETIN;

    val prevenirParDefaut: Boolean get() = this != ACTES
}

/**
 * Range une annonce ou un document dans une rubrique, d'après les catégories du flux et, à défaut, le titre.
 * Les sites ne nomment pas leurs catégories de la même façon : on cherche des mots, sans accents ni majuscules.
 * Une rubrique que la source ne publie pas devient sa première (« Les annonces »).
 */
object Rubriques {
    private val CONSEIL = Regex("""\b(conseils? municipa(l|ux)|comptes? rendus? du conseil|proces[- ]verba(l|ux)|pv|ordres? du jour|convocations?)\b""")
    private val BULLETIN = Regex("""\b(bulletins?|fulla|journal municipal|lettre d'information)\b""")
    private val ACTES = Regex("""\b(arretes?|deliberations?|actes?|documents officiels|recueils?)\b""")
    private val AGENDA = Regex("""\b(calendriers?|agendas?|evenements?|sorties|manifestations?)\b""")

    fun annonce(source: Source, a: Annonce): Rubrique = dansLaSource(source, annonce(a.categories, a.titre))

    fun document(source: Source, d: Document): Rubrique = dansLaSource(source, document(d.categories, d.titre))

    /** Une annonce : le conseil municipal d'abord (convocation au calendrier), puis ce que disent les catégories. */
    fun annonce(categories: List<String>, titre: String): Rubrique {
        val cats = categories.map(::simplifier)
        return when {
            CONSEIL.containsMatchIn(simplifier(titre)) || cats.any { CONSEIL.containsMatchIn(it) } -> Rubrique.CONSEIL
            cats.any { BULLETIN.containsMatchIn(it) } -> Rubrique.BULLETIN
            cats.any { ACTES.containsMatchIn(it) } -> Rubrique.ACTES
            cats.any { AGENDA.containsMatchIn(it) } -> Rubrique.AGENDA
            else -> Rubrique.ANNONCES
        }
    }

    /** Un document publié : conseil, bulletin, ou à défaut un acte officiel (arrêté, délibération, rapport…). */
    fun document(categories: List<String>, titre: String): Rubrique {
        val mots = (categories + titre).map(::simplifier)
        return when {
            mots.any { CONSEIL.containsMatchIn(it) } -> Rubrique.CONSEIL
            mots.any { BULLETIN.containsMatchIn(it) } -> Rubrique.BULLETIN
            else -> Rubrique.ACTES
        }
    }

    /**
     * Le type d'un document pour les puces de l'onglet Documents (Conseil, Actes, Bulletins), quelle que soit sa
     * source. Null quand rien ne le dit (une affiche jointe à une annonce) : il n'est alors que sous « Tous ».
     */
    fun typeDeDocument(categories: List<String>, titre: String): Rubrique? {
        val mots = (categories + titre).map(::simplifier)
        return when {
            mots.any { CONSEIL.containsMatchIn(it) } -> Rubrique.CONSEIL
            mots.any { BULLETIN.containsMatchIn(it) } -> Rubrique.BULLETIN
            mots.any { ACTES.containsMatchIn(it) } -> Rubrique.ACTES
            else -> null
        }
    }

    private fun dansLaSource(source: Source, r: Rubrique): Rubrique = if (r in source.rubriques) r else source.rubriques.first()

    /** « Arrêtés » → « arretes » ; « 019-2026_arrete » → « 019 2026 arrete ». */
    internal fun simplifier(texte: String): String =
        Normalizer.normalize(texte, Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "")
            .lowercase().replace('’', '\'').replace('_', ' ')
}
