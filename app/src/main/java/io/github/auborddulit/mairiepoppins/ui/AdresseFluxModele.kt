package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Essai
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Où en est le test d'une adresse. */
enum class EtatTest { REPOS, EN_COURS, HORS_LIGNE, ADRESSE_INCORRECTE, SITE_MUET, PAS_UN_FLUX }

sealed interface EvenementAdresse {
    data class Enregistree(val adresse: String, val annonces: Int) : EvenementAdresse
    data object Retablie : EvenementAdresse
}

/** Le « cerveau » de l'écran « Adresse du flux » : teste une adresse, et ne l'enregistre que si c'est un flux. */
class AdresseFluxModele(application: Application, private val id: String) : AndroidViewModel(application) {
    private val services = Services.de(application)
    private val _etat = MutableStateFlow(EtatTest.REPOS)
    val etat: StateFlow<EtatTest> = _etat
    private val _evenements = Channel<EvenementAdresse>(Channel.BUFFERED)
    val evenements: Flow<EvenementAdresse> = _evenements.receiveAsFlow()

    fun tester(saisie: String) {
        val source = Sources.parId(id) ?: return
        if (_etat.value == EtatTest.EN_COURS) return
        if (!connexionDisponible(getApplication())) {
            _etat.value = EtatTest.HORS_LIGNE
            return
        }
        _etat.value = EtatTest.EN_COURS
        viewModelScope.launch {
            val r = runCatching {
                services.verificateur.essayer(source, saisie) { services.reglages.changerAdresseFlux(source, it) }
            }.getOrDefault(Essai.SiteMuet)
            _etat.value = when (r) {
                is Essai.Reussi -> EtatTest.REPOS
                Essai.AdresseIncorrecte -> EtatTest.ADRESSE_INCORRECTE
                Essai.PasUnFlux -> EtatTest.PAS_UN_FLUX
                Essai.SiteMuet -> EtatTest.SITE_MUET
            }
            if (r is Essai.Reussi) {
                withContext(Dispatchers.IO) { runCatching { services.vignettes.preparer(services.depot.lire().annonces) } }
                _evenements.send(EvenementAdresse.Enregistree(r.adresse, r.annonces))
            }
        }
    }

    /** Revient à l'adresse d'origine ; la source repart de zéro à la prochaine vérification (tout de suite s'il y a du réseau). */
    fun retablir() {
        val source = Sources.parId(id) ?: return
        if (_etat.value == EtatTest.EN_COURS) return
        val changee = services.reglages.adresseChangee(source)
        services.reglages.retablirAdresseFlux(source)
        _etat.value = EtatTest.REPOS
        viewModelScope.launch {
            _evenements.send(EvenementAdresse.Retablie)
            if (changee && connexionDisponible(getApplication())) {
                withContext(Dispatchers.IO) { runCatching { services.verificateur.verifier(listOf(source)) }.getOrNull() }
            }
        }
    }

    /** L'adresse a été retouchée : le bandeau d'échec n'a plus lieu d'être. */
    fun oublierEchec() {
        if (_etat.value != EtatTest.EN_COURS) _etat.value = EtatTest.REPOS
    }
}
