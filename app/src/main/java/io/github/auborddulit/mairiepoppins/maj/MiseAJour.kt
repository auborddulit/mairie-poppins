package io.github.auborddulit.mairiepoppins.maj

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.flux.Telechargeur
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Où en est la nouvelle version : proposée, en route, ou arrêtée. */
sealed interface Etape {
    data object Proposee : Etape

    /** Il manque l'accord d'Android pour installer des applis. */
    data object Autorisation : Etape
    data class Telechargement(val recus: Long, val total: Long) : Etape
    data object Installation : Etape

    /** Android demande une confirmation : [demande] ouvre sa fenêtre ; [montree] : elle a déjà été ouverte. */
    data class Confirmation(val demande: Intent, val montree: Boolean = false) : Etape
    data class Arretee(val ennui: Ennui) : Etape
}

/** Tout ce que les écrans montrent de la mise à jour de l'appli. */
data class EtatMiseAJour(
    /** La recherche automatique, au plus une fois par jour. */
    val automatique: Boolean = false,
    /** Une version plus récente que celle du téléphone, même ignorée ou remise à plus tard. */
    val nouvelle: NouvelleVersion? = null,
    /** La dernière recherche qui a abouti ; 0 : aucune. */
    val chercheeLe: Long = 0,
    val rechercheEnCours: Boolean = false,
    /** Pourquoi la dernière recherche demandée n'a pas abouti. */
    val rechercheRatee: Ennui? = null,
    val ignoree: String? = null,
    val reporteeLe: Long = 0,
    val etape: Etape = Etape.Proposee,
) {
    /** La carte du Fil : seulement avec la recherche automatique, sauf version ignorée ou « Plus tard » aujourd'hui. */
    fun carteAMontrer(maintenant: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        fun jour(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        return automatique && nouvelle != null && nouvelle.numero != ignoree && jour(reporteeLe) != jour(maintenant)
    }
}

private const val UN_JOUR = 24L * 3600 * 1000

/** Une recherche automatique par 24 heures au plus, réussie ou non. Une heure dans le futur (horloge changée) ne compte pas. */
fun rechercheDue(derniereDemande: Long, maintenant: Long): Boolean = derniereDemande > maintenant || maintenant - derniereDemande >= UN_JOUR

/**
 * La mise à jour de l'appli par elle-même, pour qui n'a ni Obtainium ni F-Droid. Rien n'est téléchargé sans
 * « Mettre à jour ». Tout ce qui la concerne est dans ce dossier, dans `ui/EcranNouvelleVersion.kt` et dans trois
 * lignes du manifeste, pour pouvoir en priver une version destinée à un magasin.
 */
class MiseAJour(context: Context, telechargeur: Telechargeur) {
    private val contexte = context.applicationContext

    /** Un APK d'essai a un autre identifiant et une autre signature : la version publiée ne peut pas le remplacer. */
    val possible: Boolean = contexte.packageName == IDENTIFIANT

    /** D'où vient l'appli (Obtainium, un magasin, ou installée à la main). */
    val provenance: Provenance by lazy { Provenance.lire(contexte) }

    // Un fichier à part : « Ta commune ? » se fie à l'absence de réglages dans le fichier principal (Reglages.kt).
    private val prefs = contexte.getSharedPreferences("mise_a_jour", Context.MODE_PRIVATE)
    private val installee = NumeroDeVersion.lire(BuildConfig.VERSION_NAME.substringBefore('-')) ?: NumeroDeVersion(0, 0, 0)
    private val recuperateur = Recuperateur(telechargeur, File(contexte.cacheDir, "maj"))
    private val installateur = Installateur(contexte)
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tache: Job? = null

    private val _etat = MutableStateFlow(
        EtatMiseAJour(
            automatique = possible && prefs.getBoolean(CLE_AUTOMATIQUE, provenance == Provenance.ALaMain),
            nouvelle = relireNouvelle(),
            chercheeLe = prefs.getLong(CLE_CHERCHEE, 0),
            ignoree = prefs.getString(CLE_IGNOREE, null),
            reporteeLe = prefs.getLong(CLE_REPORTEE, 0),
        ),
    )
    val etat: StateFlow<EtatMiseAJour> = _etat

    /** La version trouvée la dernière fois, tant qu'elle n'est pas installée. */
    private fun relireNouvelle(): NouvelleVersion? = prefs.getString(CLE_NOUVELLE, null)
        ?.let { runCatching { Json.decodeFromString(NouvelleVersion.serializer(), it) }.getOrNull() }
        ?.takeIf { v -> NumeroDeVersion.lire(v.numero)?.let { it > installee } == true }

    fun changerAutomatique(oui: Boolean) {
        prefs.edit { putBoolean(CLE_AUTOMATIQUE, oui) }
        _etat.update { it.copy(automatique = oui) }
    }

    /** À l'ouverture de l'appli : efface les restes d'une mise à jour passée, puis cherche si c'est permis et si c'est le moment. */
    fun aLOuverture() {
        if (!possible) return
        portee.launch {
            if (_etat.value.etape == Etape.Proposee) {
                recuperateur.nettoyer()
                installateur.abandonnerTout()
            }
            val maintenant = System.currentTimeMillis()
            if (_etat.value.automatique && rechercheDue(prefs.getLong(CLE_DEMANDEE, 0), maintenant) && connexionDisponible(contexte)) chercher()
        }
    }

    /** « Rechercher », dans Réglages : tout de suite, même si une recherche a déjà eu lieu aujourd'hui. Vrai si une nouvelle version est là. */
    suspend fun rechercher(): Boolean = withContext(Dispatchers.IO) {
        if (!possible) return@withContext false
        if (!connexionDisponible(contexte)) {
            _etat.update { it.copy(rechercheRatee = Ennui.HORS_LIGNE) }
            return@withContext false
        }
        chercher() is Recherche.Trouvee
    }

    /** Null si une recherche est déjà en cours. */
    private fun chercher(): Recherche? {
        while (true) {
            val e = _etat.value
            if (e.rechercheEnCours) return null
            if (_etat.compareAndSet(e, e.copy(rechercheEnCours = true, rechercheRatee = null))) break
        }
        val maintenant = System.currentTimeMillis()
        prefs.edit { putLong(CLE_DEMANDEE, maintenant) }
        val r = runCatching { recuperateur.chercher(installee, Build.SUPPORTED_ABIS.toList()) }.getOrDefault(Recherche.Ratee(Ennui.SITE_MUET))
        if (r is Recherche.Ratee) {
            _etat.update { it.copy(rechercheEnCours = false, rechercheRatee = r.ennui) }
            return r
        }
        val nouvelle = (r as? Recherche.Trouvee)?.version
        prefs.edit {
            putLong(CLE_CHERCHEE, maintenant)
            if (nouvelle == null) remove(CLE_NOUVELLE) else putString(CLE_NOUVELLE, Json.encodeToString(NouvelleVersion.serializer(), nouvelle))
        }
        _etat.update { e ->
            // Une version en cours de téléchargement ou d'installation ne change pas sous les yeux.
            val libre = e.etape == Etape.Proposee || e.etape is Etape.Arretee
            val apres = e.copy(rechercheEnCours = false, chercheeLe = maintenant)
            if (libre) apres.copy(nouvelle = nouvelle, etape = Etape.Proposee) else apres
        }
        return r
    }

    /** « Plus tard » : la carte du Fil revient demain. */
    fun plusTard() {
        val maintenant = System.currentTimeMillis()
        prefs.edit { putLong(CLE_REPORTEE, maintenant) }
        _etat.update { it.copy(reporteeLe = maintenant, etape = apresAbandon(it.etape)) }
    }

    /** « Ignorer cette version » : plus de carte avant la suivante. Elle reste installable par « Rechercher ». */
    fun ignorer() {
        val numero = _etat.value.nouvelle?.numero ?: return
        prefs.edit { putString(CLE_IGNOREE, numero) }
        _etat.update { it.copy(ignoree = numero, etape = apresAbandon(it.etape)) }
    }

    private fun apresAbandon(etape: Etape): Etape = if (etape == Etape.Autorisation || etape is Etape.Arretee) Etape.Proposee else etape

    /** « Mettre à jour » (ou « Réessayer ») : l'accord d'Android d'abord, puis le téléchargement, les contrôles et l'installation. */
    fun mettreAJour() {
        val version = _etat.value.nouvelle ?: return
        val etape = _etat.value.etape
        if (!possible || etape is Etape.Telechargement || etape == Etape.Installation || etape is Etape.Confirmation) return
        if (!installateur.autorise()) return aller(Etape.Autorisation)
        if (!connexionDisponible(contexte)) return aller(Etape.Arretee(Ennui.HORS_LIGNE))
        aller(Etape.Telechargement(0, version.taille))
        val avant = tache
        tache = portee.launch {
            avant?.join()
            val r = recuperateur.telecharger(
                version,
                progres = { recus -> if (isActive) enTelechargement { Etape.Telechargement(recus, version.taille) } },
                continuer = { isActive },
            )
            when (r) {
                Recuperation.Arretee -> Unit
                is Recuperation.Ratee -> if (isActive) enTelechargement { Etape.Arretee(r.ennui) }
                is Recuperation.Prete -> if (isActive) controlerEtInstaller(r.apk)
            }
        }
    }

    private fun controlerEtInstaller(apk: File) {
        val pm = contexte.packageManager
        val refus = runCatching { Controles.refus(Controles.dansLApk(pm, apk), Controles.installee(pm, contexte.packageName)) }.getOrDefault(Refus.ILLISIBLE)
        if (refus != null) {
            Log.w("MiseAJour", "APK refusé : $refus")
            recuperateur.nettoyer()
            enTelechargement { Etape.Arretee(Ennui.FICHIER_REFUSE) }
            return
        }
        // « Annuler » a pu passer juste avant : dans ce cas, rien n'est installé.
        if (!enTelechargement { Etape.Installation }) return recuperateur.nettoyer()
        // L'appli devient sa propre source : le choix de départ (rien d'automatique si elle vient d'un magasin) est gardé.
        if (!prefs.contains(CLE_AUTOMATIQUE)) prefs.edit(commit = true) { putBoolean(CLE_AUTOMATIQUE, _etat.value.automatique) }
        try {
            installateur.installer(apk)
        } catch (e: Exception) {
            Log.w("MiseAJour", "Installation impossible", e)
            aller(Etape.Arretee(if (apk.usableSpace < apk.length() * 2) Ennui.PLACE else Ennui.INSTALLATION))
        }
        // Android a sa copie, ou l'installation a échoué : dans les deux cas, ce fichier ne sert plus.
        recuperateur.nettoyer()
    }

    /** « Annuler », pendant le téléchargement ou quand Android attend une confirmation. */
    fun annuler() {
        if (enTelechargement { Etape.Proposee }) {
            tache?.cancel()
        } else if (_etat.value.etape is Etape.Confirmation) {
            aller(Etape.Proposee)
            installateur.abandonnerTout()
        }
    }

    /** La fenêtre d'Android vient d'être ouverte : elle ne l'est pas deux fois toute seule. */
    fun confirmationMontree() = _etat.update { e -> (e.etape as? Etape.Confirmation)?.let { e.copy(etape = it.copy(montree = true)) } ?: e }

    /** De retour des réglages d'Android : si l'accord est donné, la mise à jour demandée reprend. */
    fun auRetour() {
        if (_etat.value.etape == Etape.Autorisation && installateur.autorise()) mettreAJour()
    }

    /** La réponse d'Android à l'installation. Après une réussite, c'est la nouvelle version de l'appli qui la reçoit. */
    fun reponseDAndroid(session: Int, statut: Int, confirmation: Intent?) {
        if (session != installateur.session) return
        when (statut) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                aller(if (confirmation != null) Etape.Confirmation(confirmation) else Etape.Arretee(Ennui.INSTALLATION))
            PackageInstaller.STATUS_SUCCESS -> aller(Etape.Proposee)
            // La confirmation a été refusée (ou « Annuler ») : retour à la proposition, sans reproche.
            PackageInstaller.STATUS_FAILURE_ABORTED -> aller(Etape.Proposee)
            PackageInstaller.STATUS_FAILURE_STORAGE -> aller(Etape.Arretee(Ennui.PLACE))
            else -> aller(Etape.Arretee(Ennui.INSTALLATION))
        }
    }

    private fun aller(etape: Etape) = _etat.update { it.copy(etape = etape) }

    /** Change d'étape seulement si le téléchargement est toujours en cours ; faux sinon (« Annuler » est passé avant). */
    private fun enTelechargement(suivante: () -> Etape): Boolean {
        while (true) {
            val e = _etat.value
            if (e.etape !is Etape.Telechargement) return false
            if (_etat.compareAndSet(e, e.copy(etape = suivante()))) return true
        }
    }

    private companion object {
        const val IDENTIFIANT = "io.github.auborddulit.mairiepoppins"
        const val CLE_AUTOMATIQUE = "automatique"
        const val CLE_DEMANDEE = "demandee_le"
        const val CLE_CHERCHEE = "cherchee_le"
        const val CLE_NOUVELLE = "nouvelle"
        const val CLE_IGNOREE = "ignoree"
        const val CLE_REPORTEE = "reportee_le"
    }
}
