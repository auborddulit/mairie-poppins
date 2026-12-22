package io.github.auborddulit.mairiepoppins

/**
 * Toutes les adresses Internet de l'appli, à un seul endroit. Celles des flux viennent du catalogue ; celles des six
 * sources de la première version, gardées en secours, sont dans flux/Sources.kt.
 */
object Adresses {
    /** Le catalogue des flux de flux-conflent (docs/demandes-flux-conflent.md, § 7), relu au plus une fois par semaine. */
    const val CATALOGUE = "https://auborddulit.github.io/flux-conflent/catalogue.json"

    const val CODE_SOURCE = "https://github.com/auborddulit/mairie-poppins"

    /**
     * Les versions publiées de l'appli (API ouverte de GitHub, sans compte) : les dix dernières. Pas « releases/latest » :
     * la fabrication y met une étiquette mobile, « latest », qui ne dit pas son numéro.
     */
    const val VERSIONS = "https://api.github.com/repos/auborddulit/mairie-poppins/releases?per_page=10"

    /** Le début de l'adresse de tout fichier publié avec une version : l'appli n'en télécharge aucun ailleurs. */
    const val FICHIERS_DES_VERSIONS = "$CODE_SOURCE/releases/download/"

    const val LICENCE = "$CODE_SOURCE/blob/main/LICENSE"
    const val JOURNAL = "$CODE_SOURCE/blob/main/CHANGELOG.md"

    /**
     * Annuaire de l'administration (Service-Public.gouv.fr / DILA), jeu « api-lannuaire-administration ».
     * Adresse officielle depuis le 1er octobre 2025 (l'ancienne, en service-public.fr, devait fermer le 30 avril 2026).
     */
    const val ANNUAIRE = "https://api-lannuaire.service-public.gouv.fr/api/explore/v2.1/catalog/datasets/api-lannuaire-administration/records"

    /** Page du jeu de données de l'annuaire, citée dans « À propos » (Licence Ouverte 2.0). */
    const val ANNUAIRE_JEU = "https://www.data.gouv.fr/datasets/service-public-gouv-fr-annuaire-de-ladministration-base-de-donnees-locales"

    /** Vigicrues, d'où viennent les couleurs de vigilance crues (cité dans « À propos »). */
    const val VIGICRUES = "https://www.vigicrues.gouv.fr/"

    /** Météo des forêts de Météo-France, d'où vient le danger de feux (écran de la source, « À propos »). */
    const val METEO_FORETS = "https://meteofrance.com/meteo-des-forets"

    /** Carte d'OpenStreetMap dans le navigateur, quand le téléphone n'a pas d'appli de cartes. */
    fun carteOsm(latitude: Double, longitude: Double): String =
        "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=17/$latitude/$longitude"
}
