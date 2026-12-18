package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.notif.Notifications
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.LecturePage
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Où en est la lecture du texte entier sur la page d'origine (flux fabriqués). */
enum class LecturePageEtat { INUTILE, EN_COURS, HORS_LIGNE, SITE_MUET, ILLISIBLE, LUE }

data class EtatAnnonce(
    val annonce: Annonce? = null,
    /** La mémoire a été lue : si [annonce] est null, elle n'est plus sur le téléphone. */
    val chargee: Boolean = false,
    val page: LecturePageEtat = LecturePageEtat.INUTILE,
)

/** Le « cerveau » de l'écran Annonce : marque l'annonce lue, lit la page d'origine, télécharge les PDF ([pdf]). */
class AnnonceModele(application: Application, private val id: String) : AndroidViewModel(application) {
    private val services = Services.de(application)
    val vignettes = services.vignettes

    private val _etat = MutableStateFlow(EtatAnnonce())
    val etat: StateFlow<EtatAnnonce> = _etat
    /** Les pièces jointes : téléchargées au toucher, puis ouvertes. */
    val pdf = OuvreurPdf(viewModelScope, services.pdfs)

    init {
        viewModelScope.launch {
            services.depot.memoire.filterNotNull().collect { m ->
                _etat.update { it.copy(annonce = m.annonces.firstOrNull { a -> a.id == id }, chargee = true) }
            }
        }
        viewModelScope.launch {
            val a = services.depot.lire().annonces.firstOrNull { it.id == id } ?: return@launch
            if (!a.lue) services.depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id == id) it.copy(lue = true) else it }) }
            Notifications.retirer(getApplication(), listOf(id))
            if (Sources.parId(a.source)?.fluxFabrique == true) {
                if (a.textePage != null) _etat.update { it.copy(page = LecturePageEtat.LUE) } else lirePage()
            }
        }
    }

    /** Lit le texte entier sur la page d'origine (ouverture, ou « Réessayer »). */
    fun lirePage() {
        val a = _etat.value.annonce ?: return
        if (_etat.value.page == LecturePageEtat.EN_COURS) return
        if (!connexionDisponible(getApplication())) {
            _etat.update { it.copy(page = LecturePageEtat.HORS_LIGNE) }
            return
        }
        _etat.update { it.copy(page = LecturePageEtat.EN_COURS) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { services.pageOrigine.lire(a) }.getOrDefault(LecturePage.SiteMuet) }
            when (r) {
                is LecturePage.Lue -> {
                    services.depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id == id) it.copy(textePage = r.paragraphes) else it }) }
                    _etat.update { it.copy(page = LecturePageEtat.LUE) }
                }
                LecturePage.SiteMuet -> _etat.update { it.copy(page = LecturePageEtat.SITE_MUET) }
                LecturePage.Illisible -> _etat.update { it.copy(page = LecturePageEtat.ILLISIBLE) }
            }
        }
    }
}
