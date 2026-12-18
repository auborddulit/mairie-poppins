package io.github.auborddulit.mairiepoppins.flux

import androidx.annotation.StringRes
import java.net.URI
import io.github.auborddulit.mairiepoppins.R

/**
 * Genre de source : il choisit l'icône, le rond de la source sur les cartes, et son groupe dans l'écran
 * « Sources » (dans l'ordre : alertes, intercommunalité, puis les mairies, les plus nombreuses, en dernier).
 */
enum class Genre { ALERTE, INTERCOMMUNALITE, MAIRIE }

/** Pour une source d'alerte (genre ALERTE) : ce qu'elle annonce, qui choisit son icône et son écran. */
enum class TypeAlerte { CRUES, FEUX, METEO }

/**
 * Une source d'annonces. [adresseFlux] est l'adresse d'origine ; on peut la remplacer dans
 * l'appli (voir Reglages.adresseFlux), et la rétablir.
 * [fluxFabrique] : flux fabriqué par auborddulit/flux-conflent (le texte entier se lit sur la page d'origine).
 * [adresseDocuments] : flux des PDF publiés sur le site (« Documents publiés »), s'il y en a un.
 * [annuaire] : identifiant de la fiche dans l'annuaire du service public (infos pratiques).
 * [alerte] : pour une source d'alerte, ce qu'elle annonce (crues, feux).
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
    val alerte: TypeAlerte? = null,
    val parDefaut: Boolean = false,
    /**
     * Ce que la source publie, dans l'ordre de « Me prévenir pour ». Avec une seule rubrique, la cloche suffit
     * (pas de liste sur l'écran de la source).
     */
    val rubriques: List<Rubrique> = listOf(Rubrique.ANNONCES),
    /** Le nom du bulletin de la commune, s'il en a un (sous « Le bulletin »). */
    @StringRes val bulletin: Int? = null,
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
        rubriques = Rubrique.entries.toList(), bulletin = R.string.bulletin_fillols,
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
        site = "https://www.vigicrues.gouv.fr/territoire/21", fluxFabrique = false, alerte = TypeAlerte.CRUES,
    )

    /**
     * Feux de forêt : flux fabriqué par flux-conflent, en saison (juin à septembre). Le danger de feux du département
     * (Météo-France, Météo des forêts, dès « modéré ») et l'accès au massif du Conflent (carte des préfectures,
     * orange et rouge). Une entrée = des jours qui se suivent au même niveau. Vide hors saison.
     */
    val FEUX_66 = Source(
        id = "feux-66", nom = R.string.source_feux, nomCourt = R.string.source_feux_court, genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/feux-66.xml",
        site = "https://www.risque-prevention-incendie.fr/pyrenees-orientales", fluxFabrique = false, alerte = TypeAlerte.FEUX,
    )

    /**
     * Vigilance Météo-France des Pyrénées-Orientales : flux fabriqué par flux-conflent avec sa clé (gardée dans ses
     * secrets), aujourd'hui et demain, dès le jaune. Une entrée par jour, phénomène et couleur ; vide quand tout est vert.
     */
    val VIGILANCE_66 = Source(
        id = "vigilance-66", nom = R.string.source_meteo, nomCourt = R.string.source_meteo_court, genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/vigilance-66.xml",
        site = "https://vigilance.meteofrance.fr/fr/pyrenees-orientales", fluxFabrique = false, alerte = TypeAlerte.METEO,
    )

    /** Dans l'ordre des puces de l'accueil : les alertes d'abord. */
    val TOUTES = listOf(VIGILANCE_66, FEUX_66, CRUES_TET, FILLOLS, CATLLAR, CONFLENT_CANIGO)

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
