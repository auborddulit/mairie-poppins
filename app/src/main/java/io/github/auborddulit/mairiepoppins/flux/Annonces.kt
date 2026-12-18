package io.github.auborddulit.mairiepoppins.flux

import kotlinx.serialization.Serializable

/** Une annonce rangée sur le téléphone. */
@Serializable
data class Annonce(
    /** Identifiant stable : la source, puis l'identifiant de l'entrée dans le flux. */
    val id: String,
    val source: String,
    val titre: String,
    val lien: String,
    /** Date de publication, ou à défaut la date où l'appli l'a vue pour la première fois (millisecondes). */
    val date: Long,
    /** Date où l'appli l'a vue pour la première fois. */
    val vueLe: Long,
    val extrait: String = "",
    val image: String? = null,
    val pdfs: List<String> = emptyList(),
    /** Ouverte au moins une fois : plus de pastille « Nouveau ». */
    val lue: Boolean = false,
    /** Le texte donné par le flux, en paragraphes. */
    val texte: List<Paragraphe> = emptyList(),
    /** Le flux donne le texte entier (sinon : un résumé, peut-être coupé). */
    val texteComplet: Boolean = false,
    /** Le texte entier lu sur la page d'origine (flux fabriqués), gardé pour le relire sans réseau. */
    val textePage: List<Paragraphe>? = null,
    /** Plus dans le flux à la dernière lecture (gardée en mémoire) : pour une vigilance, elle est levée. */
    val horsFlux: Boolean = false,
    /** Les catégories données par le flux : elles servent à ranger l'annonce dans une rubrique. */
    val categories: List<String> = emptyList(),
    /** Ce que le flux dit lui-même de l'annonce (rubrique, type, dates de l'événement…) : il passe avant les catégories. */
    val reperes: Reperes = Reperes(),
    /** Déjà publiée quand on s'est mis à suivre la source : elle ne va dans le Fil que si elle a moins de 30 jours. */
    val deDepart: Boolean = false,
)

/** Pourquoi la dernière lecture d'une source a échoué. */
@Serializable
enum class Echec { SITE_MUET, FLUX_ILLISIBLE }

/** Ce que l'appli sait d'une source : dernières lectures et en-têtes pour ne rien retélécharger d'inchangé. */
@Serializable
data class EtatSource(
    val derniereReussite: Long? = null,
    val derniereTentative: Long? = null,
    val echec: Echec? = null,
    /** Adresse lue la dernière fois : si elle change, on repart de zéro (pas de « Nouveau » sur l'existant). */
    val adresseLue: String? = null,
    val etag: String? = null,
    val dernierChangement: String? = null,
)

/** Un PDF publié par une source : lu dans son flux de documents, ou joint à une annonce. */
@Serializable
data class Document(
    val titre: String,
    val adresse: String,
    val date: Long,
    val categories: List<String> = emptyList(),
    /** Vu pour la première fois par l'appli, flux déjà lu avant ; null à la première lecture du flux (rien de « nouveau »). */
    val nouveauLe: Long? = null,
    /** Ce que le flux dit lui-même du document (type, date de la séance) : il passe avant les catégories et le titre. */
    val reperes: Reperes = Reperes(),
)

/** Tout ce qui est rangé dans annonces.json. */
@Serializable
data class Memoire(
    val annonces: List<Annonce> = emptyList(),
    val sources: Map<String, EtatSource> = emptyMap(),
    /** Dernière vérification faite avec du réseau. */
    val derniereVerification: Long? = null,
    /** Les documents lus dans le flux de documents de chaque source (Fillols), par source. */
    val documents: Map<String, List<Document>> = emptyMap(),
) {
    /**
     * Les documents publiés par une source, du plus récent au plus ancien : ceux de son flux de documents,
     * puis les PDF joints à ses annonces (un même PDF n'apparaît qu'une fois, avec le titre du flux).
     */
    fun documentsDe(source: String): List<Document> {
        val duFlux = documents[source].orEmpty()
        val connus = duFlux.map { it.adresse }.toMutableSet()
        val desAnnonces = annonces.filter { it.source == source }.flatMap { a ->
            a.pdfs.filter { connus.add(it) }.map { Document(Pdfs.nom(it), it, a.date) }
        }
        return (duFlux + desAnnonces).sortedByDescending { it.date }
    }
}
