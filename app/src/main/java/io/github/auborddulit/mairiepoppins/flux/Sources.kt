package io.github.auborddulit.mairiepoppins.flux

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.URI
import io.github.auborddulit.mairiepoppins.R

/**
 * Genre de source : il choisit l'icône, le rond de la source sur les cartes, et son groupe dans l'écran
 * « Sources » (dans l'ordre : alertes, intercommunalité, territoire, puis les mairies, les plus nombreuses, en dernier).
 */
enum class Genre { ALERTE, INTERCOMMUNALITE, TERRITOIRE, MAIRIE }

/** Le nom d'une source : traduit (sources écrites dans l'appli) ou tel que le donne le catalogue (en français). */
sealed interface Libelle {
    fun texte(res: Resources): String

    data class Ressource(@StringRes val id: Int) : Libelle {
        override fun texte(res: Resources): String = res.getString(id)
    }

    data class Brut(val texte: String) : Libelle {
        override fun texte(res: Resources): String = texte
    }
}

/** Pour une source d'alerte (genre ALERTE) : ce qu'elle annonce, qui choisit son icône et son écran. */
enum class TypeAlerte { CRUES, FEUX, METEO }

/**
 * Une source : ce que l'habitant suit (une mairie, la CC, une alerte). Elle réunit un ou plusieurs flux.
 * [adresseFlux] : son premier flux d'annonces, à l'adresse d'origine ; on peut la remplacer dans l'appli (voir
 * Reglages.adresseFlux), et la rétablir. Null pour une source qui ne publie que des documents.
 * [autresFlux] : ses autres flux d'annonces (l'agenda de Ria-Sirach…), lus avec le premier.
 * [pageOrigine] : le texte entier se lit sur la page d'origine en ouvrant l'annonce (seulement fillols.fr).
 * [adressesDocuments] : ses flux de PDF publiés (« Documents publiés »).
 * [annuaire] : identifiant de la fiche dans l'annuaire du service public (infos pratiques).
 * [alerte] : pour une source d'alerte, ce qu'elle annonce (crues, feux).
 * [parDefaut] : suivie sur l'accueil et à cloche dès l'installation. Une source ajoutée plus tard arrive
 * sans (choix de l'étape 5) : on la choisit soi-même.
 * [insee] : le code de la commune, pour une mairie du catalogue.
 */
data class Source(
    val id: String,
    val nom: Libelle,
    val nomCourt: Libelle,
    val genre: Genre,
    val adresseFlux: String?,
    val site: String?,
    val pageOrigine: Boolean = false,
    val autresFlux: List<String> = emptyList(),
    val adressesDocuments: List<String> = emptyList(),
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
    val insee: String? = null,
) {
    /** Tous ses flux d'annonces, le premier d'abord (adresse d'origine). */
    val fluxDAnnonces: List<String> get() = listOfNotNull(adresseFlux) + autresFlux
}

/**
 * Les sources. Elles viennent du catalogue de flux-conflent ([utiliser]) ; les six de la première version sont
 * écrites ici, en secours, tant que le catalogue n'a pas été lu. **Leurs adresses ne sont écrites qu'ici.**
 */
object Sources {
    val FILLOLS = Source(
        id = "fillols", nom = Libelle.Ressource(R.string.source_fillols), nomCourt = Libelle.Ressource(R.string.source_fillols_court), genre = Genre.MAIRIE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/fillols.xml",
        site = "https://www.fillols.fr/", pageOrigine = true,
        adressesDocuments = listOf("https://auborddulit.github.io/flux-conflent/fillols-documents.xml"),
        annuaire = "d39cfe09-fbf4-471d-aab3-a36fd32fa4d7",
        parDefaut = true,
        rubriques = Rubrique.entries.toList(), bulletin = R.string.bulletin_fillols, insee = "66078",
    )
    val CATLLAR = Source(
        id = "catllar", nom = Libelle.Ressource(R.string.source_catllar), nomCourt = Libelle.Ressource(R.string.source_catllar_court), genre = Genre.MAIRIE,
        adresseFlux = "https://catllar.fr/feed/",
        site = "https://catllar.fr/",
        annuaire = "91b461da-3bfb-42f8-aaa2-14284eab40a1",
        parDefaut = true, insee = "66045",
    )
    val CONFLENT_CANIGO = Source(
        id = "cc-conflent-canigo", nom = Libelle.Ressource(R.string.source_cc), nomCourt = Libelle.Ressource(R.string.source_cc_court), genre = Genre.INTERCOMMUNALITE,
        adresseFlux = "https://www.conflentcanigo.fr/blog-feed.xml",
        site = "https://www.conflentcanigo.fr/",
        annuaire = "512d8839-1409-4986-93ea-0235d973b571",
        parDefaut = true,
    )

    /**
     * Crues de la Têt : flux fabriqué par flux-conflent, une entrée à chaque changement de couleur de la vigilance
     * crues du tronçon « Têt » (Vigicrues, code MO12), avec la hauteur d'eau à Marquixanes (Hub'Eau, Y044401001).
     * Pas de page d'origine à lire, pas de fiche dans l'annuaire. Pas suivie au départ (choix de l'étape 5).
     */
    val CRUES_TET = Source(
        id = "crues-tet", nom = Libelle.Ressource(R.string.source_crues_tet), nomCourt = Libelle.Ressource(R.string.source_crues_tet_court), genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/crues-tet.xml",
        site = "https://www.vigicrues.gouv.fr/territoire/21", alerte = TypeAlerte.CRUES,
    )

    /**
     * Feux de forêt : flux fabriqué par flux-conflent, en saison (juin à septembre). Le danger de feux du département
     * (Météo-France, Météo des forêts, dès « modéré ») et l'accès au massif du Conflent (carte des préfectures,
     * orange et rouge). Une entrée = des jours qui se suivent au même niveau. Vide hors saison.
     */
    val FEUX_66 = Source(
        id = "feux-66", nom = Libelle.Ressource(R.string.source_feux), nomCourt = Libelle.Ressource(R.string.source_feux_court), genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/feux-66.xml",
        site = "https://www.risque-prevention-incendie.fr/pyrenees-orientales", alerte = TypeAlerte.FEUX,
    )

    /**
     * Vigilance Météo-France des Pyrénées-Orientales : flux fabriqué par flux-conflent avec sa clé (gardée dans ses
     * secrets), aujourd'hui et demain, dès le jaune. Une entrée par jour, phénomène et couleur ; vide quand tout est vert.
     */
    val VIGILANCE_66 = Source(
        id = "vigilance-66", nom = Libelle.Ressource(R.string.source_meteo), nomCourt = Libelle.Ressource(R.string.source_meteo_court), genre = Genre.ALERTE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/vigilance-66.xml",
        site = "https://vigilance.meteofrance.fr/fr/pyrenees-orientales", alerte = TypeAlerte.METEO,
    )

    /** Les six sources de la première version, écrites dans l'appli. */
    val ECRITES = listOf(VIGILANCE_66, FEUX_66, CRUES_TET, FILLOLS, CATLLAR, CONFLENT_CANIGO)

    /** Les sources du catalogue, une fois lu ; un état Compose, pour que les écrans se mettent à jour. */
    private var catalogue by mutableStateOf<List<Source>?>(null)

    /** Le catalogue a été lu (sur le téléphone ou en ligne) : sinon, seules les six sources écrites sont connues. */
    val catalogueLu: Boolean get() = catalogue != null

    /**
     * Toutes les sources, dans l'ordre des puces de l'accueil : les alertes d'abord (dans l'ordre écrit), puis les
     * mairies, l'intercommunalité et le territoire, chacun par ordre alphabétique.
     */
    val toutes: List<Source> get() = catalogue ?: ECRITES

    fun parId(id: String): Source? = toutes.firstOrNull { it.id == id }

    /** Prend les sources du catalogue : celles qu'il connaît, plus les sources écrites qu'il n'a pas. */
    fun utiliser(duCatalogue: List<Source>) {
        val ids = duCatalogue.map { it.id }.toSet()
        catalogue = ranger(duCatalogue + ECRITES.filter { it.id !in ids })
    }

    /** Pour les essais : revenir aux six sources écrites. */
    internal fun oublierCatalogue() {
        catalogue = null
    }

    private val ORDRE_DES_GENRES = listOf(Genre.ALERTE, Genre.MAIRIE, Genre.INTERCOMMUNALITE, Genre.TERRITOIRE)

    internal fun ranger(sources: List<Source>): List<Source> {
        val alertes = ECRITES.filter { it.genre == Genre.ALERTE }.map { it.id }
        val ordre = java.text.Collator.getInstance(java.util.Locale.FRENCH)
        return sources.sortedWith(
            compareBy<Source> { ORDRE_DES_GENRES.indexOf(it.genre) }
                .thenBy { alertes.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
                .thenBy(ordre) { (it.nomCourt as? Libelle.Brut)?.texte ?: it.id },
        )
    }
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
