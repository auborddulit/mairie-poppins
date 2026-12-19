package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.EtatInfos
import io.github.auborddulit.mairiepoppins.flux.LectureAnnuaire
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Où en est la lecture de l'annuaire. */
enum class LectureInfos { REPOS, EN_COURS, HORS_LIGNE, MUET }

data class EtatEcranSource(
    /** Les annonces de la source (pour les crues : ses changements de couleur). */
    val annonces: List<Annonce> = emptyList(),
    val documents: List<Document> = emptyList(),
    val documentsCharges: Boolean = false,
    /** La dernière lecture réussie de la source (pour une alerte : sa fraîcheur). */
    val derniereReussite: Long? = null,
    val infos: EtatInfos? = null,
    val lecture: LectureInfos = LectureInfos.REPOS,
)

/**
 * Le « cerveau » de l'écran d'une source (et de « Documents publiés ») : ses documents, ses infos pratiques
 * (relues dans l'annuaire si elles ont plus d'une semaine), et l'ouverture des PDF ([pdf]).
 */
class SourceModele(application: Application, private val id: String) : AndroidViewModel(application) {
    private val services = Services.de(application)
    private val _etat = MutableStateFlow(EtatEcranSource())
    val etat: StateFlow<EtatEcranSource> = _etat
    val pdf = OuvreurPdf(viewModelScope, services.pdfs)

    init {
        viewModelScope.launch {
            services.depot.memoire.filterNotNull().collect { m -> _etat.update { it.copy(annonces = m.annonces.filter { a -> a.source == id }, documents = m.documentsDe(id), documentsCharges = true, derniereReussite = m.sources[id]?.derniereReussite) } }
        }
        viewModelScope.launch {
            services.annuaire.etats.filterNotNull().collect { e -> _etat.update { it.copy(infos = e[id]) } }
        }
        viewModelScope.launch { services.depot.lire() }
    }

    /** À l'ouverture de l'écran : relit l'annuaire si besoin (au plus une fois par semaine). */
    fun preparerInfos() {
        viewModelScope.launch {
            val etats = services.annuaire.lire()
            if (services.annuaire.aRelire(etats[id])) lireInfos(silencieux = etats[id]?.infos != null)
        }
    }

    /**
     * Va lire l'annuaire (ouverture ou « Réessayer »). [silencieux] : on a déjà des infos à montrer,
     * un échec ne s'affiche pas.
     */
    fun lireInfos(silencieux: Boolean = false) {
        val source = Sources.parId(id) ?: return
        if (_etat.value.lecture == LectureInfos.EN_COURS) return
        if (!connexionDisponible(getApplication())) {
            if (!silencieux) _etat.update { it.copy(lecture = LectureInfos.HORS_LIGNE) }
            return
        }
        if (!silencieux) _etat.update { it.copy(lecture = LectureInfos.EN_COURS) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { services.annuaire.mettreAJour(source) }.getOrDefault(LectureAnnuaire.SiteMuet) }
            val ratee = r == LectureAnnuaire.SiteMuet || r == LectureAnnuaire.Illisible
            _etat.update { it.copy(lecture = if (ratee && !silencieux) LectureInfos.MUET else LectureInfos.REPOS) }
        }
    }
}
