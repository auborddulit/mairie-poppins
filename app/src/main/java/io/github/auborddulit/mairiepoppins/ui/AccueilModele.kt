package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import android.util.Xml
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Depot
import io.github.auborddulit.mairiepoppins.flux.Fusion
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.Telechargeur
import io.github.auborddulit.mairiepoppins.flux.Verificateur
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import io.github.auborddulit.mairiepoppins.flux.userAgent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Ce que montre l'accueil. */
data class EtatAccueil(
    val memoire: Memoire = Memoire(),
    /** La mémoire du téléphone a été lue (avant, on n'affiche rien). */
    val chargee: Boolean = false,
    val enCours: Boolean = false,
    /** La dernière tentative n'avait pas de réseau. */
    val horsLigne: Boolean = false,
)

/** Le « cerveau » de l'accueil : lit la mémoire, lance les vérifications, marque les annonces lues. */
class AccueilModele(application: Application) : AndroidViewModel(application) {
    private val reglages = Reglages(application)
    private val depot = Depot(File(application.filesDir, "annonces.json"))
    private val telechargeur = Telechargeur(userAgent(BuildConfig.VERSION_NAME))
    val vignettes = Vignettes(File(application.filesDir, "vignettes"), telechargeur)
    private val verificateur = Verificateur(depot, telechargeur, { Xml.newPullParser() }, reglages::adresseFlux)

    private val _etat = MutableStateFlow(EtatAccueil())
    val etat: StateFlow<EtatAccueil> = _etat

    init {
        viewModelScope.launch {
            val memoire = depot.lire()
            _etat.update { it.copy(memoire = memoire, chargee = true) }
            if (Fusion.doitVerifierALOuverture(memoire.derniereVerification, System.currentTimeMillis())) verifier()
        }
    }

    /** Va voir les sources (« Vérifier maintenant », « Réessayer », geste vers le bas, ouverture). */
    fun verifier() {
        if (_etat.value.enCours) return
        if (!connexionDisponible(getApplication())) {
            _etat.update { it.copy(horsLigne = true) }
            return
        }
        _etat.update { it.copy(enCours = true, horsLigne = false) }
        viewModelScope.launch {
            val memoire = try {
                withContext(Dispatchers.IO) {
                    verificateur.verifier(Sources.TOUTES).also { vignettes.preparer(it.annonces) }
                }
            } catch (_: Exception) {
                depot.lire()
            }
            _etat.update { it.copy(memoire = memoire, enCours = false) }
        }
    }

    /** L'annonce a été ouverte : plus de « Nouveau ». */
    fun marquerLue(id: String) = marquer(setOf(id), true)

    /** Marque tout comme lu et renvoie ce qui a changé, pour pouvoir l'annuler. */
    fun toutMarquerLu(): Set<String> {
        val ids = _etat.value.memoire.annonces.filter { !it.lue }.map { it.id }.toSet()
        marquer(ids, true)
        return ids
    }

    fun annulerToutLu(ids: Set<String>) = marquer(ids, false)

    private fun marquer(ids: Set<String>, lue: Boolean) {
        if (ids.isEmpty()) return
        _etat.update { e ->
            e.copy(memoire = e.memoire.copy(annonces = e.memoire.annonces.map { if (it.id in ids) it.copy(lue = lue) else it }))
        }
        viewModelScope.launch {
            val memoire = depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id in ids) it.copy(lue = lue) else it }) }
            _etat.update { it.copy(memoire = memoire) }
        }
    }
}
