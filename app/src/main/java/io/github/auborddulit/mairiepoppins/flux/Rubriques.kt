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
 * Range une annonce ou un document dans une rubrique. D'abord d'après ce que le flux en dit lui-même, avec des mots
 * fixes ([Reperes] : type, puis rubrique) ; sinon d'après les catégories du flux et le titre : les sites ne nomment
 * pas leurs catégories de la même façon, on y cherche des mots, sans accents ni majuscules.
 * Une rubrique que la source ne publie pas devient sa première (« Les annonces »).
 */
object Rubriques {
    private val CONSEIL = Regex("""\b(conseils? municipa(l|ux)|comptes? rendus? du conseil|proces[- ]verba(l|ux)|pv|ordres? du jour|convocations?)\b""")
    private val BULLETIN = Regex("""\b(bulletins?|fulla|journal municipal|lettre d'information)\b""")
    private val ACTES = Regex("""\b(arretes?|deliberations?|actes?|documents officiels|recueils?)\b""")
    private val AGENDA = Regex("""\b(calendriers?|agendas?|evenements?|sorties|manifestations?)\b""")

    fun annonce(source: Source, a: Annonce): Rubrique = dansLaSource(source, annonce(a.reperes, a.categories, a.titre))

    fun document(source: Source, d: Document): Rubrique = dansLaSource(source, document(d.reperes, d.categories, d.titre))

    /** Le type du flux d'abord ; sinon sa rubrique ; sinon ce qu'on devine. Une entrée « documents » sans type se devine en document. */
    fun annonce(r: Reperes, categories: List<String>, titre: String): Rubrique =
        duType(r.type) ?: when (r.rubrique) {
            "agenda" -> Rubrique.AGENDA
            "annonces", "alertes" -> Rubrique.ANNONCES
            "documents" -> document(categories, titre)
            else -> null
        } ?: annonce(categories, titre)

    /** Le type du flux d'abord (« autres » : un acte, comme ce qu'on ne sait pas ranger) ; sinon ce qu'on devine. */
    fun document(r: Reperes, categories: List<String>, titre: String): Rubrique =
        duType(r.type) ?: if (r.type == "autres") Rubrique.ACTES else document(categories, titre)

    /** Le type pour les puces de l'onglet Documents : celui du flux (« autres » : sous « Tous » seulement), sinon deviné. */
    fun typeDeDocument(r: Reperes, categories: List<String>, titre: String): Rubrique? =
        duType(r.type) ?: if (r.type == "autres") null else typeDeDocument(categories, titre)

    private fun duType(type: String?): Rubrique? = when (type) {
        "conseil" -> Rubrique.CONSEIL
        "deliberations", "arretes" -> Rubrique.ACTES
        "bulletins" -> Rubrique.BULLETIN
        else -> null
    }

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
