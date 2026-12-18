package io.github.auborddulit.mairiepoppins

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mairiepoppins.flux.Source

/** Accent par défaut : Prune (écart voulu avec le guide du kit, qui dit « Système » ; voir le cahier des charges, § 5). */
val ACCENT_PAR_DEFAUT = Accent.PRUNE

/**
 * Accent enregistré → choix. Rien d'enregistré : Prune. Une valeur inconnue (accent disparu) :
 * Système, comme le veut le kit.
 */
fun accentDepuisCle(cle: String?): Accent = if (cle == null) ACCENT_PAR_DEFAUT else Accent.depuisCle(cle)

/**
 * Adresse du flux à lire : celle choisie dans l'appli s'il y en a une, sinon celle d'origine.
 * (L'écran pour la changer arrive à l'étape 4 ; la mémoire est prête dès maintenant.)
 */
fun adresseALire(enregistree: String?, source: Source): String =
    enregistree?.trim()?.takeIf { it.isNotEmpty() } ?: source.adresseFlux

/**
 * Les réglages de l'appli, enregistrés sur le téléphone. Chaque changement s'applique tout de suite.
 * La langue n'est pas ici : AppCompat l'enregistre lui-même (voir Langue.kt).
 */
class Reglages(context: Context) {
    private val prefs = context.getSharedPreferences(FICHIER, Context.MODE_PRIVATE)

    var theme by mutableStateOf(ModeTheme.depuisCle(prefs.getString(CLE_THEME, null)))
        private set

    var accent by mutableStateOf(accentDepuisCle(prefs.getString(CLE_ACCENT, null)))
        private set

    fun changerTheme(mode: ModeTheme) {
        theme = mode
        prefs.edit().putString(CLE_THEME, mode.cle).apply()
    }

    fun changerAccent(choix: Accent) {
        accent = choix
        prefs.edit().putString(CLE_ACCENT, choix.cle).apply()
    }

    /** Adresse du flux à lire pour [source]. */
    fun adresseFlux(source: Source): String = adresseALire(prefs.getString(CLE_ADRESSE + source.id, null), source)

    /** Remplace l'adresse du flux de [source]. */
    fun changerAdresseFlux(source: Source, adresse: String) {
        prefs.edit().putString(CLE_ADRESSE + source.id, adresse.trim()).apply()
    }

    /** Revient à l'adresse d'origine du flux de [source]. */
    fun retablirAdresseFlux(source: Source) {
        prefs.edit().remove(CLE_ADRESSE + source.id).apply()
    }

    private companion object {
        const val FICHIER = "reglages"
        const val CLE_THEME = "theme"
        const val CLE_ACCENT = "accent"
        const val CLE_ADRESSE = "adresse_flux_"
    }
}
