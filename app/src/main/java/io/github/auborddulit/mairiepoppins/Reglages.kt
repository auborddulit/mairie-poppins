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
import java.io.File

/** Accent par défaut : Système, comme le veut le guide du kit (cahier des charges, § 5). */
val ACCENT_PAR_DEFAUT = Accent.SYSTEME

/**
 * Accent enregistré → choix. Rien d'enregistré : Système. Un accent de l'ancienne palette du kit donne
 * celui qui le remplace ; une valeur inconnue donne Système.
 */
fun accentDepuisCle(cle: String?): Accent = if (cle == null) ACCENT_PAR_DEFAUT else Accent.depuisCle(cle)

/**
 * Adresse du premier flux d'annonces à lire : celle choisie dans l'appli (écran « Adresse du flux ») s'il y en a une,
 * sinon celle d'origine. Une source qui ne publie que des documents n'en a pas.
 */
fun adresseALire(enregistree: String?, source: Source): String? =
    if (source.adresseFlux == null) null else enregistree?.trim()?.takeIf { it.isNotEmpty() } ?: source.adresseFlux

/**
 * La visite d'un onglet (lot 5 de docs/analyse-experience.md) : [vuLe], la dernière fois qu'on l'a regardé (ce qui est
 * arrivé depuis allume le point de l'onglet) ; [vuAvant], la fois d'avant (ce qui est arrivé depuis est « Nouveau »
 * pendant cette visite, et ne l'est plus à la suivante).
 */
data class Visite(val vuLe: Long, val vuAvant: Long) {
    /** On ouvre l'onglet : le point s'éteint, et « Nouveau » marque ce qui est arrivé depuis la visite d'avant. */
    fun ouvrir(maintenant: Long) = Visite(vuLe = maintenant, vuAvant = minOf(vuLe, maintenant))

    /** On le quitte : ce qui est arrivé pendant qu'on le regardait est vu. */
    fun quitter(maintenant: Long) = copy(vuLe = maintenant)
}

/**
 * Ce que le passage à « Suivre d'abord » (lot 4) change dans d'anciens réglages, où le suivi et la cloche étaient
 * indépendants : [aSuivre], ce qui était notifié sans être suivi (rien n'est perdu) ; [sansNotifications], ce qui était
 * suivi sans cloche (reste silencieux, alors que suivre prévient désormais d'office) ; [clochesAOublier], la cloche
 * éteinte de ce qui n'est pas suivi (pour que « Suivre » y allume les notifications).
 */
data class RepriseDuSuivi(val aSuivre: Set<String>, val sansNotifications: Set<String>, val clochesAOublier: Set<String>)

/** [reglages] : les anciens réglages (`suivie_<id>` et `cloche_<id>`) ; [parDefaut] : les sources suivies et à cloche au départ. */
fun repriseDuSuivi(reglages: Map<String, Any?>, parDefaut: Set<String>): RepriseDuSuivi {
    fun ids(prefixe: String) = reglages.keys.filter { it.startsWith(prefixe) }.map { it.removePrefix(prefixe) }
    val tous = (ids(CLE_SUIVIE) + ids(CLE_CLOCHE) + parDefaut).toSet()
    val aSuivre = mutableSetOf<String>()
    val sansNotifications = mutableSetOf<String>()
    val clochesAOublier = mutableSetOf<String>()
    for (id in tous) {
        val suivie = reglages[CLE_SUIVIE + id] as? Boolean ?: (id in parDefaut)
        val clocheEcrite = reglages[CLE_CLOCHE + id] as? Boolean
        val cloche = clocheEcrite ?: (id in parDefaut)
        when {
            cloche && !suivie -> aSuivre += id
            suivie && !cloche && clocheEcrite == null -> sansNotifications += id
            !suivie && clocheEcrite == false -> clochesAOublier += id
        }
    }
    return RepriseDuSuivi(aSuivre, sansNotifications, clochesAOublier)
}

private const val CLE_SUIVIE = "suivie_"
private const val CLE_CLOCHE = "cloche_"

/**
 * Ce que l'accompagnement règle au premier lancement : les communes choisies, la CC et les alertes laissées allumées
 * sont suivies (donc avec notifications) ; tout le reste (les sources de départ comprises) ne l'est pas.
 */
fun choixDeDepart(sources: List<Source>, choisies: Set<String>, alertesEteintes: Set<String> = emptySet()): Map<String, Boolean> =
    sources.associate { s ->
        s.id to (s.id in choisies || s.genre == Genre.INTERCOMMUNALITE || (s.genre == Genre.ALERTE && s.id !in alertesEteintes))
    }

/**
 * Ce que change « Revoir les premiers réglages » : parmi les communes et les alertes touchées ([choix]), celles dont la
 * réponse n'est plus celle d'avant ([suivie]). Le reste (la CC, le Parc…), que l'accompagnement ne montre pas, ne bouge pas.
 */
fun choixRevus(sources: List<Source>, choix: Map<String, Boolean>, suivie: (Source) -> Boolean): Map<Source, Boolean> =
    sources.mapNotNull { s -> choix[s.id]?.let { oui -> s to oui } }.filter { (s, oui) -> oui != suivie(s) }.toMap()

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

    // « Suivre d'abord » (lot 4) : suivre met dans le Fil ; les notifications sont une option de ce qui est suivi.
    // Suivie : oui au départ pour les sources de départ, non pour les autres. La cloche, tant qu'on n'y a pas touché,
    // est allumée : suivre prévient d'office.
    // Les sources du catalogue arrivent après : ce qui n'est pas encore en mémoire se lit dans les préférences.
    private val suivies = mutableStateMapOf<String, Boolean>()
    private val cloches = mutableStateMapOf<String, Boolean>()
    private val adresses = mutableStateMapOf<String, String>()

    /** Ses annonces et sa puce sont dans le Fil ; l'appli ne lit que ce qui est suivi. */
    fun suivie(source: Source): Boolean = suivies[source.id] ?: prefs.getBoolean(CLE_SUIVIE + source.id, source.parDefaut)

    fun changerSuivie(source: Source, oui: Boolean) {
        suivies[source.id] = oui
        prefs.edit { putBoolean(CLE_SUIVIE + source.id, oui) }
    }

    /** Le choix « Notifications » de cette source, gardé même quand elle n'est plus suivie. Voir [notifiee]. */
    fun cloche(source: Source): Boolean = cloches[source.id] ?: prefs.getBoolean(CLE_CLOCHE + source.id, true)

    /** Une notification par nouvelle annonce : seulement pour ce qui est suivi. Ne plus suivre coupe les notifications. */
    fun notifiee(source: Source): Boolean = suivie(source) && cloche(source)

    fun changerCloche(source: Source, oui: Boolean) {
        cloches[source.id] = oui
        prefs.edit { putBoolean(CLE_CLOCHE + source.id, oui) }
    }

    // « Me prévenir pour » : rubrique par rubrique, sous « Notifications » (qui coupe tout d'un coup).
    private val rubriques = mutableStateMapOf<String, Boolean>()

    /** L'interrupteur de cette rubrique, sans tenir compte de « Notifications ». */
    fun prevenirPour(source: Source, rubrique: Rubrique): Boolean =
        rubriques[cleRubrique(source, rubrique)] ?: prefs.getBoolean(CLE_PREVENIR + cleRubrique(source, rubrique), rubrique.prevenirParDefaut)

    fun changerPrevenirPour(source: Source, rubrique: Rubrique, oui: Boolean) {
        rubriques[cleRubrique(source, rubrique)] = oui
        prefs.edit { putBoolean(CLE_PREVENIR + cleRubrique(source, rubrique), oui) }
    }

    /** Une notification pour cette rubrique de cette source : sa cloche, puis son interrupteur. */
    fun prevenir(source: Source, rubrique: Rubrique): Boolean = notifiee(source) && prevenirPour(source, rubrique)

    private fun cleRubrique(source: Source, rubrique: Rubrique) = source.id + "_" + rubrique.name.lowercase()

    /** Les sources suivies : celles du Fil. */
    fun sourcesSuivies(): List<Source> = Sources.toutes.filter(::suivie)

    /** Les sources que l'appli va voir : celles qui sont suivies, et elles seules. */
    fun sourcesAVerifier(): List<Source> = sourcesSuivies()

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
     * L'accompagnement de la première ouverture est fini (maquettes 99 à 101 et 103). Qui avait déjà l'appli
     * ne le voit pas : ses réglages, ou des annonces rangées, existent déjà.
     */
    var premierChoixFait by mutableStateOf(
        prefs.getBoolean(CLE_PREMIER_CHOIX, false) || prefs.all.isNotEmpty() || File(context.filesDir, "annonces.json").exists(),
    )
        private set

    // D'anciens réglages (suivi et cloche indépendants) sont repris une seule fois. Après [premierChoixFait], qui regarde
    // si des réglages existent ; une appli neuve n'a rien à reprendre, et ne note rien avant « Ta commune ? ».
    init {
        if (premierChoixFait && !prefs.getBoolean(CLE_SUIVRE_DABORD, false)) {
            val reprise = repriseDuSuivi(prefs.all, Sources.ECRITES.filter { it.parDefaut }.map { it.id }.toSet())
            prefs.edit {
                reprise.aSuivre.forEach { putBoolean(CLE_SUIVIE + it, true) }
                reprise.sansNotifications.forEach { putBoolean(CLE_CLOCHE + it, false) }
                reprise.clochesAOublier.forEach { remove(CLE_CLOCHE + it) }
                putBoolean(CLE_SUIVRE_DABORD, true)
            }
        }
    }

    // Les visites des onglets Agenda et Documents (lot 5). Rien n'est « nouveau » avant la première : à la mise à jour
    // de l'appli, ou au premier choix des communes, tout ce qui est déjà là compte comme vu.
    var visiteAgenda by mutableStateOf(Visite(Long.MAX_VALUE, Long.MAX_VALUE))
        private set
    var visiteDocuments by mutableStateOf(Visite(Long.MAX_VALUE, Long.MAX_VALUE))
        private set

    init {
        if (premierChoixFait && !prefs.contains(CLE_VU + AGENDA)) noterPremiereVisite(System.currentTimeMillis())
        visiteAgenda = lireVisite(AGENDA)
        visiteDocuments = lireVisite(DOCUMENTS)
    }

    private fun lireVisite(onglet: String) =
        Visite(prefs.getLong(CLE_VU + onglet, Long.MAX_VALUE), prefs.getLong(CLE_VU_AVANT + onglet, Long.MAX_VALUE))

    private fun ecrireVisite(onglet: String, visite: Visite) =
        prefs.edit { putLong(CLE_VU + onglet, visite.vuLe).putLong(CLE_VU_AVANT + onglet, visite.vuAvant) }

    private fun noterPremiereVisite(maintenant: Long) {
        ecrireVisite(AGENDA, Visite(maintenant, maintenant))
        ecrireVisite(DOCUMENTS, Visite(maintenant, maintenant))
    }

    fun ouvrirAgenda(maintenant: Long) {
        visiteAgenda = visiteAgenda.ouvrir(maintenant).also { ecrireVisite(AGENDA, it) }
    }

    fun quitterAgenda(maintenant: Long) {
        visiteAgenda = visiteAgenda.quitter(maintenant).also { ecrireVisite(AGENDA, it) }
    }

    fun ouvrirDocuments(maintenant: Long) {
        visiteDocuments = visiteDocuments.ouvrir(maintenant).also { ecrireVisite(DOCUMENTS, it) }
    }

    fun quitterDocuments(maintenant: Long) {
        visiteDocuments = visiteDocuments.quitter(maintenant).also { ecrireVisite(DOCUMENTS, it) }
    }

    /** Fin de la première ouverture : les communes choisies (aucune : « Passer pour l'instant »), les alertes, et la CC d'office. */
    fun choisirAuDepart(choisies: Set<String>, alertesEteintes: Set<String>) {
        choixDeDepart(Sources.toutes, choisies, alertesEteintes).forEach { (id, oui) ->
            val s = Sources.parId(id) ?: return@forEach
            changerSuivie(s, oui)
        }
        premierChoixFait = true
        prefs.edit { putBoolean(CLE_PREMIER_CHOIX, true).putBoolean(CLE_SUIVRE_DABORD, true) }
        noterPremiereVisite(System.currentTimeMillis())
        visiteAgenda = lireVisite(AGENDA)
        visiteDocuments = lireVisite(DOCUMENTS)
    }

    /** « Revoir les premiers réglages » : n'écrit que ce qui a changé. Vrai si une commune ou une alerte de plus est suivie. */
    fun revoirLesChoix(choix: Map<String, Boolean>): Boolean {
        val changes = choixRevus(Sources.toutes, choix, ::suivie)
        changes.forEach { (source, oui) -> changerSuivie(source, oui) }
        return changes.any { it.value }
    }

    /** La question des notifications a eu sa réponse, oui ou non : dans l'accompagnement, ou sur la carte du Fil. */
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
        const val CLE_PREVENIR = "prevenir_"
        const val CLE_SUIVRE_DABORD = "suivre_dabord"
        const val CLE_VU = "vu_le_"
        const val CLE_VU_AVANT = "vu_avant_"
        const val AGENDA = "agenda"
        const val DOCUMENTS = "documents"
        const val CLE_CARTE_NOTIFICATIONS = "carte_notifications_vue"
        const val CLE_PREMIER_CHOIX = "premier_choix_fait"
    }
}
