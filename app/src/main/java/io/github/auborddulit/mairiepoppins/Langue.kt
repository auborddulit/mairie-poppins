package io.github.auborddulit.mairiepoppins

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import io.github.auborddulit.kit.base.R as KitR

/** Langue choisie dans les réglages : Système (celle du téléphone), Français ou English. */
enum class Langue(val etiquette: String, @StringRes val nom: Int) {
    SYSTEME("", KitR.string.kit_langue_systeme),
    FRANCAIS("fr", R.string.langue_francais),
    ANGLAIS("en", R.string.langue_anglais);

    companion object {
        /** Étiquette de langue (« fr », « fr-FR », « en-GB »…) → choix. Vide ou autre langue : Système. */
        fun depuisEtiquettes(etiquettes: String?): Langue {
            val premiere = etiquettes?.split(',')?.firstOrNull()?.trim()?.lowercase().orEmpty()
            if (premiere.isEmpty()) return SYSTEME
            return entries.firstOrNull { it != SYSTEME && premiere.substringBefore('-') == it.etiquette } ?: SYSTEME
        }
    }
}

/** La langue choisie dans l'appli (AppCompat la garde, même après un redémarrage). */
fun langueActuelle(): Langue = Langue.depuisEtiquettes(AppCompatDelegate.getApplicationLocales().toLanguageTags())

/** Change la langue de l'appli. L'écran se redessine aussitôt dans la nouvelle langue. */
fun choisirLangue(langue: Langue) {
    val liste = if (langue == Langue.SYSTEME) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(langue.etiquette)
    AppCompatDelegate.setApplicationLocales(liste)
}
