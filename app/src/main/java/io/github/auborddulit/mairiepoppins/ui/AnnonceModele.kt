package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.LecturePage
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Où en est la lecture du texte entier sur la page d'origine (flux fabriqués). */
enum class LecturePageEtat { INUTILE, EN_COURS, HORS_LIGNE, SITE_MUET, ILLISIBLE, LUE }

data class EtatAnnonce(
    val annonce: Annonce? = null,
    /** La mémoire a été lue : si [annonce] est null, elle n'est plus sur le téléphone. */
    val chargee: Boolean = false,
    val page: LecturePageEtat = LecturePageEtat.INUTILE,
    /** Adresse du PDF en cours de téléchargement. */
    val pdfEnCours: String? = null,
)

/** Ce que l'écran doit faire une fois : ouvrir un PDF téléchargé, ou dire que c'est raté. */
sealed interface EvenementAnnonce {
    data class OuvrirPdf(val fichier: File, val adresse: String) : EvenementAnnonce
    data object PdfRate : EvenementAnnonce
}

/** Le « cerveau » de l'écran Annonce : marque l'annonce lue, lit la page d'origine, télécharge les PDF. */
class AnnonceModele(application: Application, private val id: String) : AndroidViewModel(application) {
    private val services = Services.de(application)
    val vignettes = services.vignettes

    private val _etat = MutableStateFlow(EtatAnnonce())
    val etat: StateFlow<EtatAnnonce> = _etat
    private val _evenements = Channel<EvenementAnnonce>(Channel.BUFFERED)
    val evenements = _evenements.receiveAsFlow()

    init {
        viewModelScope.launch {
            services.depot.memoire.filterNotNull().collect { m ->
                _etat.update { it.copy(annonce = m.annonces.firstOrNull { a -> a.id == id }, chargee = true) }
            }
        }
        viewModelScope.launch {
            val a = services.depot.lire().annonces.firstOrNull { it.id == id } ?: return@launch
            if (!a.lue) services.depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id == id) it.copy(lue = true) else it }) }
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

    /** Un toucher sur une pièce jointe : téléchargée à ce moment-là, puis ouverte. */
    fun ouvrirPdf(adresse: String) {
        if (_etat.value.pdfEnCours != null) return
        _etat.update { it.copy(pdfEnCours = adresse) }
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) { runCatching { services.pdfs.telecharger(adresse) }.getOrNull() }
            _etat.update { it.copy(pdfEnCours = null) }
            _evenements.send(if (f != null) EvenementAnnonce.OuvrirPdf(f, adresse) else EvenementAnnonce.PdfRate)
        }
    }
}
