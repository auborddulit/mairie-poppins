package io.github.auborddulit.mairiepoppins.flux

import androidx.annotation.StringRes
import java.net.URI
import io.github.auborddulit.mairiepoppins.R

/**
 * Genre de source : il choisit l'icône, le rond de la source sur les cartes, et son groupe dans l'écran
 * « Sources » (dans l'ordre : alertes, intercommunalité, puis les mairies, les plus nombreuses, en dernier).
 */
enum class Genre { ALERTE, INTERCOMMUNALITE, MAIRIE }

/**
 * Une source d'annonces. [adresseFlux] est l'adresse d'origine ; on peut la remplacer dans
 * l'appli (voir Reglages.adresseFlux), et la rétablir.
 * [fluxFabrique] : flux fabriqué par auborddulit/flux-conflent (le texte entier se lit sur la page d'origine).
 * [adresseDocuments] : flux des PDF publiés sur le site (« Documents publiés »), s'il y en a un.
 * [annuaire] : identifiant de la fiche dans l'annuaire du service public (infos pratiques).
 * [parDefaut] : suivie sur l'accueil et à cloche dès l'installation. Une source ajoutée plus tard arrive
 * sans (choix de l'étape 5) : on la choisit soi-même.
 */
data class Source(
    val id: String,
    @StringRes val nom: Int,
    @StringRes val nomCourt: Int,
    val genre: Genre,
    val adresseFlux: String,
    val site: String,
    val fluxFabrique: Boolean,
    val adresseDocuments: String? = null,
    val annuaire: String? = null,
    val parDefaut: Boolean = false,
)

/** Les sources de la première version. **Leurs adresses ne sont écrites qu'ici.** */
object Sources {
    val FILLOLS = Source(
        id = "fillols", nom = R.string.source_fillols, nomCourt = R.string.source_fillols_court, genre = Genre.MAIRIE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/fillols.xml",
        site = "https://www.fillols.fr/", fluxFabrique = true,
        adresseDocuments = "https://auborddulit.github.io/flux-conflent/fillols-documents.xml",
        annuaire = "d39cfe09-fbf4-471d-aab3-a36fd32fa4d7",
        parDefaut = true,
    )
    val CATLLAR = Source(
        id = "catllar", nom = R.string.source_catllar, nomCourt = R.string.source_catllar_court, genre = Genre.MAIRIE,
        adresseFlux = "https://catllar.fr/feed/",
        site = "https://catllar.fr/", fluxFabrique = false,
        annuaire = "91b461da-3bfb-42f8-aaa2-14284eab40a1",
        parDefaut = true,
    )
    val CONFLENT_CANIGO = Source(
        id = "cc-conflent-canigo", nom = R.string.source_cc, nomCourt = R.string.source_cc_court, genre = Genre.INTERCOMMUNALITE,
        adresseFlux = "https://www.conflentcanigo.fr/blog-feed.xml",
        site = "https://www.conflentcanigo.fr/", fluxFabrique = false,
        annuaire = "512d8839-1409-4986-93ea-0235d973b571",
        parDefaut = true,
    )

    /**
     * Crues de la Têt : flux fabriqué par flux-conflent, une entrée à chaque changement de couleur de la vigilance
     * crues du tronçon « Têt » (Vigicrues, code MO12), avec la hauteur d'eau à Marquixanes (Hub'Eau, Y044401001).
     * Pas de page d'origine à lire, pas de fiche dans l'annuaire. Pas suivie au départ (choix de l'étape 5).
     */
    val CRUES_TET = Source(
        id = "crues-tet", nom = R.string.source_crues_tet, nomCourt = R.string.source_crues_tet_court, genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/crues-tet.xml",
        site = "https://www.vigicrues.gouv.fr/territoire/21", fluxFabrique = false,
    )

    /** Dans l'ordre des puces de l'accueil : les alertes d'abord. */
    val TOUTES = listOf(CRUES_TET, FILLOLS, CATLLAR, CONFLENT_CANIGO)

    fun parId(id: String): Source? = TOUTES.firstOrNull { it.id == id }
}

/**
 * Les sources que l'appli va voir : celles suivies sur l'accueil, et celles dont la cloche est active
 * (une source ni suivie ni à cloche n'est plus interrogée).
 */
fun sourcesAVerifier(sources: List<Source>, suivie: (Source) -> Boolean, cloche: (Source) -> Boolean): List<Source> =
    sources.filter { suivie(it) || cloche(it) }

/** Les sites que l'appli interroge, pour « À propos » : « auborddulit.github.io, catllar.fr… ». */
fun sitesDesSources(adresses: List<String>): String =
    adresses.mapNotNull { runCatching { URI(it).host }.getOrNull() }.distinct().sorted().joinToString(", ")
