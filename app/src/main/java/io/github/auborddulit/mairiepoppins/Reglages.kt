package io.github.auborddulit.mairiepoppins

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sourcesAVerifier

/** Accent par défaut : Prune (écart voulu avec le guide du kit, qui dit « Système » ; voir le cahier des charges, § 5). */
val ACCENT_PAR_DEFAUT = Accent.PRUNE

/**
 * Accent enregistré → choix. Rien d'enregistré : Prune. Une valeur inconnue (accent disparu) :
 * Système, comme le veut le kit.
 */
fun accentDepuisCle(cle: String?): Accent = if (cle == null) ACCENT_PAR_DEFAUT else Accent.depuisCle(cle)

/** Adresse du flux à lire : celle choisie dans l'appli (écran « Adresse du flux ») s'il y en a une, sinon celle d'origine. */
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
        prefs.edit { putString(CLE_THEME, mode.cle) }
    }

    fun changerAccent(choix: Accent) {
        accent = choix
        prefs.edit { putString(CLE_ACCENT, choix.cle) }
    }

    // Suivie sur l'accueil, et cloche (« Me prévenir ») : oui au départ pour les sources de départ, non pour les autres.
    private val suivies = mutableStateMapOf<String, Boolean>().apply {
        Sources.TOUTES.forEach { put(it.id, prefs.getBoolean(CLE_SUIVIE + it.id, it.parDefaut)) }
    }
    private val cloches = mutableStateMapOf<String, Boolean>().apply {
        Sources.TOUTES.forEach { put(it.id, prefs.getBoolean(CLE_CLOCHE + it.id, it.parDefaut)) }
    }
    private val adresses = mutableStateMapOf<String, String>().apply {
        Sources.TOUTES.forEach { s -> prefs.getString(CLE_ADRESSE + s.id, null)?.let { put(s.id, it) } }
    }

    /** Ses annonces et sa puce sont sur l'accueil. */
    fun suivie(source: Source): Boolean = suivies[source.id] ?: source.parDefaut

    fun changerSuivie(source: Source, oui: Boolean) {
        suivies[source.id] = oui
        prefs.edit { putBoolean(CLE_SUIVIE + source.id, oui) }
    }

    /** « Me prévenir » : une notification par nouvelle annonce de cette source. */
    fun cloche(source: Source): Boolean = cloches[source.id] ?: source.parDefaut

    fun changerCloche(source: Source, oui: Boolean) {
        cloches[source.id] = oui
        prefs.edit { putBoolean(CLE_CLOCHE + source.id, oui) }
    }

    // « Me prévenir pour » : rubrique par rubrique, sous la cloche (qui coupe tout d'un coup).
    private val rubriques = mutableStateMapOf<String, Boolean>().apply {
        Sources.TOUTES.forEach { s ->
            s.rubriques.forEach { r -> put(cleRubrique(s, r), prefs.getBoolean(CLE_PREVENIR + cleRubrique(s, r), r.prevenirParDefaut)) }
        }
    }

    /** L'interrupteur de cette rubrique, sans tenir compte de la cloche. */
    fun prevenirPour(source: Source, rubrique: Rubrique): Boolean = rubriques[cleRubrique(source, rubrique)] ?: rubrique.prevenirParDefaut

    fun changerPrevenirPour(source: Source, rubrique: Rubrique, oui: Boolean) {
        rubriques[cleRubrique(source, rubrique)] = oui
        prefs.edit { putBoolean(CLE_PREVENIR + cleRubrique(source, rubrique), oui) }
    }

    /** Une notification pour cette rubrique de cette source : sa cloche, puis son interrupteur. */
    fun prevenir(source: Source, rubrique: Rubrique): Boolean = cloche(source) && prevenirPour(source, rubrique)

    private fun cleRubrique(source: Source, rubrique: Rubrique) = source.id + "_" + rubrique.name.lowercase()

    /** Les sources suivies sur l'accueil. */
    fun sourcesSuivies(): List<Source> = Sources.TOUTES.filter(::suivie)

    /** Les sources que l'appli va voir : suivies, ou à cloche active. */
    fun sourcesAVerifier(): List<Source> = sourcesAVerifier(Sources.TOUTES, ::suivie, ::cloche)

    /** Adresse du flux à lire pour [source]. */
    fun adresseFlux(source: Source): String = adresseALire(adresses[source.id], source)

    /** L'adresse du flux a été changée dans l'appli. */
    fun adresseChangee(source: Source): Boolean = adresseFlux(source) != source.adresseFlux

    /** Remplace l'adresse du flux de [source]. */
    fun changerAdresseFlux(source: Source, adresse: String) {
        adresses[source.id] = adresse.trim()
        prefs.edit { putString(CLE_ADRESSE + source.id, adresse.trim()) }
    }

    /** Revient à l'adresse d'origine du flux de [source]. */
    fun retablirAdresseFlux(source: Source) {
        adresses.remove(source.id)
        prefs.edit { remove(CLE_ADRESSE + source.id) }
    }

    /** La carte « Une notification par nouvelle annonce ? » de l'accueil a eu sa réponse (Autoriser ou Plus tard). */
    var carteNotificationsVue by mutableStateOf(prefs.getBoolean(CLE_CARTE_NOTIFICATIONS, false))
        private set

    fun oublierCarteNotifications() {
        carteNotificationsVue = true
        prefs.edit { putBoolean(CLE_CARTE_NOTIFICATIONS, true) }
    }

    private companion object {
        const val FICHIER = "reglages"
        const val CLE_THEME = "theme"
        const val CLE_ACCENT = "accent"
        const val CLE_ADRESSE = "adresse_flux_"
        const val CLE_SUIVIE = "suivie_"
        const val CLE_CLOCHE = "cloche_"
        const val CLE_PREVENIR = "prevenir_"
        const val CLE_CARTE_NOTIFICATIONS = "carte_notifications_vue"
    }
}
