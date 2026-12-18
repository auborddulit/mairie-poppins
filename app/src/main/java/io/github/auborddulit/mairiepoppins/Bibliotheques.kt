package io.github.auborddulit.mairiepoppins

import androidx.annotation.StringRes

/** Une bibliothèque livrée dans l'APK, avec sa licence (écran « À propos »). */
data class Bibliotheque(@StringRes val nom: Int, @StringRes val licence: Int)

/**
 * Les bibliothèques livrées dans l'appli. À tenir à jour avec app/build.gradle.kts :
 * toute nouvelle bibliothèque doit être libre, et ajoutée ici avec sa licence.
 */
val BIBLIOTHEQUES = listOf(
    Bibliotheque(R.string.bibliotheque_kit, R.string.licence_mit),
    Bibliotheque(R.string.bibliotheque_compose, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_activity, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_appcompat, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_core, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_lifecycle, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_serialization, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_work, R.string.licence_apache),
    Bibliotheque(R.string.bibliotheque_jsoup, R.string.licence_mit),
    Bibliotheque(R.string.bibliotheque_kotlin, R.string.licence_apache),
)
