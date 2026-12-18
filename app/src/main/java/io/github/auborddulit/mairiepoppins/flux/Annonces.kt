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

/** Tout ce qui est rangé dans annonces.json. */
@Serializable
data class Memoire(
    val annonces: List<Annonce> = emptyList(),
    val sources: Map<String, EtatSource> = emptyMap(),
    /** Dernière vérification faite avec du réseau. */
    val derniereVerification: Long? = null,
)
