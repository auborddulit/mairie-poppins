package io.github.auborddulit.mairiepoppins

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.auborddulit.kit.Accent
import io.github.auborddulit.kit.ModeTheme
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sourcesAVerifier
import java.io.File

/** Accent par défaut : Prune (écart voulu avec le guide du kit, qui dit « Système » ; voir le cahier des charges, § 5). */
val ACCENT_PAR_DEFAUT = Accent.PRUNE

/**
 * Accent enregistré → choix. Rien d'enregistré : Prune. Une valeur inconnue (accent disparu) :
 * Système, comme le veut le kit.
 */
fun accentDepuisCle(cle: String?): Accent = if (cle == null) ACCENT_PAR_DEFAUT else Accent.depuisCle(cle)

/**
 * Adresse du premier flux d'annonces à lire : celle choisie dans l'appli (écran « Adresse du flux ») s'il y en a une,
 * sinon celle d'origine. Une source qui ne publie que des documents n'en a pas.
 */
fun adresseALire(enregistree: String?, source: Source): String? =
    if (source.adresseFlux == null) null else enregistree?.trim()?.takeIf { it.isNotEmpty() } ?: source.adresseFlux

/**
 * Ce que « Ta commune ? » règle au premier lancement : les communes choisies, la CC et les alertes sont suivies et à
 * cloche ; tout le reste (les sources de départ comprises) ne l'est pas.
 */
fun choixDeDepart(sources: List<Source>, choisies: Set<String>): Map<String, Boolean> =
    sources.associate { s -> s.id to (s.id in choisies || s.genre == Genre.INTERCOMMUNALITE || s.genre == Genre.ALERTE) }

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
    // Les sources du catalogue arrivent après : ce qui n'est pas encore en mémoire se lit dans les préférences.
    private val suivies = mutableStateMapOf<String, Boolean>()
    private val cloches = mutableStateMapOf<String, Boolean>()
    private val adresses = mutableStateMapOf<String, String>()

    /** Ses annonces et sa puce sont sur l'accueil. */
    fun suivie(source: Source): Boolean = suivies[source.id] ?: prefs.getBoolean(CLE_SUIVIE + source.id, source.parDefaut)

    fun changerSuivie(source: Source, oui: Boolean) {
        suivies[source.id] = oui
        prefs.edit { putBoolean(CLE_SUIVIE + source.id, oui) }
    }

    /** « Me prévenir » : une notification par nouvelle annonce de cette source. */
    fun cloche(source: Source): Boolean = cloches[source.id] ?: prefs.getBoolean(CLE_CLOCHE + source.id, source.parDefaut)

    fun changerCloche(source: Source, oui: Boolean) {
        cloches[source.id] = oui
        prefs.edit { putBoolean(CLE_CLOCHE + source.id, oui) }
    }

    // « Me prévenir pour » : rubrique par rubrique, sous la cloche (qui coupe tout d'un coup).
    private val rubriques = mutableStateMapOf<String, Boolean>()

    /** L'interrupteur de cette rubrique, sans tenir compte de la cloche. */
    fun prevenirPour(source: Source, rubrique: Rubrique): Boolean =
        rubriques[cleRubrique(source, rubrique)] ?: prefs.getBoolean(CLE_PREVENIR + cleRubrique(source, rubrique), rubrique.prevenirParDefaut)

    fun changerPrevenirPour(source: Source, rubrique: Rubrique, oui: Boolean) {
        rubriques[cleRubrique(source, rubrique)] = oui
        prefs.edit { putBoolean(CLE_PREVENIR + cleRubrique(source, rubrique), oui) }
    }

    /** Une notification pour cette rubrique de cette source : sa cloche, puis son interrupteur. */
    fun prevenir(source: Source, rubrique: Rubrique): Boolean = cloche(source) && prevenirPour(source, rubrique)

    private fun cleRubrique(source: Source, rubrique: Rubrique) = source.id + "_" + rubrique.name.lowercase()

    /** Les sources suivies sur l'accueil. */
    fun sourcesSuivies(): List<Source> = Sources.toutes.filter(::suivie)

    /** Les sources que l'appli va voir : suivies, ou à cloche active. */
    fun sourcesAVerifier(): List<Source> = sourcesAVerifier(Sources.toutes, ::suivie, ::cloche)

    /** Adresse du premier flux d'annonces à lire pour [source] ; null si elle ne publie que des documents. */
    fun adresseFlux(source: Source): String? = adresseALire(adresses[source.id] ?: prefs.getString(CLE_ADRESSE + source.id, null), source)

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

    /**
     * « Ta commune ? » a eu sa réponse (maquettes 57 à 59 et 63). Qui avait déjà l'appli ne le voit pas : ses réglages,
     * ou des annonces rangées, existent déjà.
     */
    var premierChoixFait by mutableStateOf(
        prefs.getBoolean(CLE_PREMIER_CHOIX, false) || prefs.all.isNotEmpty() || File(context.filesDir, "annonces.json").exists(),
    )
        private set

    /** Les communes choisies (aucune : « Passer pour l'instant ») ; la CC et les alertes sont suivies d'office. */
    fun choisirCommunes(choisies: Set<String>) {
        choixDeDepart(Sources.toutes, choisies).forEach { (id, oui) ->
            val s = Sources.parId(id) ?: return@forEach
            changerSuivie(s, oui)
            changerCloche(s, oui)
        }
        premierChoixFait = true
        prefs.edit { putBoolean(CLE_PREMIER_CHOIX, true) }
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
        const val CLE_PREMIER_CHOIX = "premier_choix_fait"
    }
}
