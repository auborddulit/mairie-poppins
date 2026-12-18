package io.github.auborddulit.mairiepoppins.flux

import androidx.annotation.StringRes
import java.net.URI
import io.github.auborddulit.mairiepoppins.R

/** Genre d'établissement : il choisit l'icône et le rond de la source sur les cartes. */
enum class Genre { MAIRIE, INTERCOMMUNALITE }

/**
 * Une source d'annonces. [adresseFlux] est l'adresse d'origine ; on peut la remplacer dans
 * l'appli (voir Reglages.adresseFlux), et la rétablir.
 * [fluxFabrique] : flux fabriqué par auborddulit/flux-conflent (le texte entier se lit sur la page d'origine).
 * [adresseDocuments] : flux des PDF publiés sur le site (« Documents publiés »), s'il y en a un.
 * [annuaire] : identifiant de la fiche dans l'annuaire du service public (infos pratiques).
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
)

/** Les sources de la première version. **Leurs adresses ne sont écrites qu'ici.** */
object Sources {
    val FILLOLS = Source(
        id = "fillols", nom = R.string.source_fillols, nomCourt = R.string.source_fillols_court, genre = Genre.MAIRIE,
        adresseFlux = "https://auborddulit.github.io/flux-conflent/fillols.xml",
        site = "https://www.fillols.fr/", fluxFabrique = true,
        adresseDocuments = "https://auborddulit.github.io/flux-conflent/fillols-documents.xml",
        annuaire = "d39cfe09-fbf4-471d-aab3-a36fd32fa4d7",
    )
    val CATLLAR = Source(
        id = "catllar", nom = R.string.source_catllar, nomCourt = R.string.source_catllar_court, genre = Genre.MAIRIE,
        adresseFlux = "https://catllar.fr/feed/",
        site = "https://catllar.fr/", fluxFabrique = false,
        annuaire = "91b461da-3bfb-42f8-aaa2-14284eab40a1",
    )
    val CONFLENT_CANIGO = Source(
        id = "cc-conflent-canigo", nom = R.string.source_cc, nomCourt = R.string.source_cc_court, genre = Genre.INTERCOMMUNALITE,
        adresseFlux = "https://www.conflentcanigo.fr/blog-feed.xml",
        site = "https://www.conflentcanigo.fr/", fluxFabrique = false,
        annuaire = "512d8839-1409-4986-93ea-0235d973b571",
    )

    /** Dans l'ordre des puces de l'accueil. */
    val TOUTES = listOf(FILLOLS, CATLLAR, CONFLENT_CANIGO)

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
