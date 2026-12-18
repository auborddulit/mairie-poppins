package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.notif.Notifications
import io.github.auborddulit.mairiepoppins.flux.Fusion
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce que montre l'accueil. */
data class EtatAccueil(
    val memoire: Memoire = Memoire(),
    /** La mémoire du téléphone a été lue (avant, on n'affiche rien). */
    val chargee: Boolean = false,
    val enCours: Boolean = false,
    /** La dernière tentative n'avait pas de réseau. */
    val horsLigne: Boolean = false,
)

/** Le « cerveau » de l'accueil : suit la mémoire, lance les vérifications, marque les annonces lues. */
class AccueilModele(application: Application) : AndroidViewModel(application) {
    private val services = Services.de(application)
    private val depot = services.depot
    val vignettes = services.vignettes

    /** Les PDF de l'onglet Documents, téléchargés au toucher. */
    val pdf = OuvreurPdf(viewModelScope, services.pdfs)

    private val _etat = MutableStateFlow(EtatAccueil())
    val etat: StateFlow<EtatAccueil> = _etat

    init {
        viewModelScope.launch {
            depot.memoire.filterNotNull().collect { m -> _etat.update { it.copy(memoire = m, chargee = true) } }
        }
        viewModelScope.launch {
            val memoire = depot.lire()
            if (Fusion.doitVerifierALOuverture(memoire.derniereVerification, System.currentTimeMillis())) verifier()
        }
    }

    /** Va voir les sources suivies ou à cloche (« Vérifier maintenant », « Réessayer », geste vers le bas, ouverture). */
    fun verifier() {
        if (_etat.value.enCours) return
        val sources = services.reglages.sourcesAVerifier()
        if (sources.isEmpty()) return
        if (!connexionDisponible(getApplication())) {
            _etat.update { it.copy(horsLigne = true) }
            return
        }
        _etat.update { it.copy(enCours = true, horsLigne = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Le catalogue d'abord (au plus une fois par semaine) : il peut changer l'adresse des flux.
                    runCatching { services.catalogue.mettreAJour() }
                    services.verificateur.verifier(services.reglages.sourcesAVerifier()).also { vignettes.preparer(it.annonces) }
                }
            } catch (_: Exception) {
                // La mémoire reste celle d'avant ; chaque source garde son état.
            }
            _etat.update { it.copy(enCours = false) }
        }
    }

    /** Marque comme lu tout ce que montre l'accueil (les sources [suivies]) et renvoie ce qui a changé, pour pouvoir l'annuler. */
    fun toutMarquerLu(suivies: Set<String>): Set<String> {
        val ids = _etat.value.memoire.annonces.filter { !it.lue && it.source in suivies }.map { it.id }.toSet()
        marquer(ids, true)
        Notifications.retirer(getApplication(), ids)
        return ids
    }

    fun annulerToutLu(ids: Set<String>) = marquer(ids, false)

    private fun marquer(ids: Set<String>, lue: Boolean) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id in ids) it.copy(lue = lue) else it }) }
        }
    }
}
