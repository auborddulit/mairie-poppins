package io.github.auborddulit.mairiepoppins.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sitesDesSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import io.github.auborddulit.kit.Kit

/** Les écrans de l'appli. */
enum class Ecran { ACCUEIL, ANNONCE, REGLAGES, A_PROPOS, QUOI_DE_NEUF, SOURCE, DOCUMENTS, ADRESSE_FLUX, SOURCES, EVENEMENTS_PASSES, IMAGE, NOUVELLE_VERSION, REVOIR_LES_CHOIX }

/** Un écran de la pile, avec ce qu'il montre : l'annonce (écran Annonce) ou la source (écrans d'une source). */
data class Page(val ecran: Ecran, val cle: String? = null) {
    fun enTexte(): String = ecran.name + "|" + cle.orEmpty()

    /** Ce qui distingue cet écran, à cette place de la pile, pour garder son état (défilement, filtre, recherche). */
    fun cleDEtat(rang: Int): String = "$rang|" + enTexte()

    companion object {
        fun depuisTexte(t: String): Page {
            val ecran = Ecran.valueOf(t.substringBefore('|'))
            return Page(ecran, t.substringAfter('|', "").ifEmpty { null })
        }
    }
}

/**
 * L'appli entière : le thème du kit, puis l'écran du haut de la pile.
 * La flèche de retour et le geste « retour » du téléphone font la même chose.
 */
@Composable
fun Appli(reglages: Reglages, pagesAOuvrir: MutableStateFlow<List<Page>?> = MutableStateFlow(null)) {
    KitTheme(mode = reglages.theme, accent = reglages.accent) {
        val pile = rememberSaveable(
            saver = listSaver(save = { liste -> liste.map { it.enTexte() } }, restore = { it.map(Page::depuisTexte).toMutableStateList() }),
        ) { mutableStateListOf(Page(Ecran.ACCUEIL)) }

        // Chaque écran de la pile garde son état tant qu'il y reste : en revenant en arrière, on retrouve sa place,
        // son filtre et sa recherche. Un écran qui quitte la pile est oublié.
        val etats = rememberSaveableStateHolder()

        fun ouvrir(page: Page) = pile.add(page)
        fun ouvrir(ecran: Ecran) = ouvrir(Page(ecran))
        fun oublierLeHaut() {
            // Deux fois : si l'appli est passée en arrière-plan avec cet écran ouvert, Compose en a gardé une copie, et le
            // premier appel n'oublie alors que l'écran affiché, pas la copie (elle reviendrait à la prochaine ouverture).
            val cle = pile.last().cleDEtat(pile.lastIndex)
            etats.removeState(cle)
            etats.removeState(cle)
            pile.removeAt(pile.lastIndex)
        }
        fun retour() {
            if (pile.size > 1) oublierLeHaut()
        }

        // L'onglet de l'écran principal (Fil, Agenda, Documents) ; « retour » sur Agenda ou Documents ramène au Fil.
        var onglet by rememberSaveable { mutableStateOf(Onglet.FIL) }
        fun allerA(vers: Onglet) {
            if (vers == onglet) return
            noterVisite(reglages, onglet, vers, System.currentTimeMillis())
            onglet = vers
        }
        // « Revenir au Fil » (annonce disparue) : tout ce qui est ouvert au-dessus est oublié.
        fun revenirAuFil() {
            while (pile.size > 1) oublierLeHaut()
            allerA(Onglet.FIL)
        }

        BackHandler(enabled = pile.size > 1) { retour() }
        BackHandler(enabled = pile.size == 1 && onglet != Onglet.FIL) { allerA(Onglet.FIL) }

        // Une notification touchée : son annonce (ou les documents de sa source) s'ouvre au-dessus de l'accueil.
        val aOuvrir by pagesAOuvrir.collectAsState()
        LaunchedEffect(aOuvrir) {
            val pages = aOuvrir ?: return@LaunchedEffect
            // L'accueil garde sa place ; les écrans ouverts au-dessus sont oubliés.
            while (pile.size > 1) oublierLeHaut()
            if (pile.isEmpty()) pile.add(Page(Ecran.ACCUEIL))
            pile.addAll(pages)
            pagesAOuvrir.value = null
        }

        // Première ouverture : l'accompagnement avant tout le reste (jamais pour qui avait déjà l'appli).
        if (!reglages.premierChoixFait) {
            Accompagnement(reglages)
            return@KitTheme
        }

        // Le catalogue des sources, relu au plus une fois par semaine dès l'ouverture, sans attendre une vérification.
        val catalogue = Services.de(LocalContext.current).catalogue
        LaunchedEffect(Unit) { withContext(Dispatchers.IO) { runCatching { catalogue.mettreAJour() } } }

        // Une nouvelle version de l'appli : au plus une recherche par jour, et rien n'est téléchargé sans accord.
        val miseAJour = Services.de(LocalContext.current).miseAJour
        LaunchedEffect(Unit) { miseAJour.aLOuverture() }

        val haut = pile.last()
        val cleDuHaut = haut.cleDEtat(pile.lastIndex)
        Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) {
            Fondu(cleDuHaut) {
                etats.SaveableStateProvider(cleDuHaut) {
                    when (haut.ecran) {
                        Ecran.ACCUEIL -> EcranPrincipal(
                            reglages, onglet, onOnglet = ::allerA,
                            onReglages = { ouvrir(Ecran.REGLAGES) },
                            onAnnonce = { id -> ouvrir(Page(Ecran.ANNONCE, id)) },
                            onPasses = { ouvrir(Ecran.EVENEMENTS_PASSES) },
                            onSources = { ouvrir(Ecran.SOURCES) },
                            onSource = { ouvrir(Page(Ecran.SOURCE, it)) },
                            onNouvelleVersion = { ouvrir(Ecran.NOUVELLE_VERSION) },
                        )
                        Ecran.EVENEMENTS_PASSES -> EcranEvenementsPasses(reglages, onRetour = ::retour, onAnnonce = { ouvrir(Page(Ecran.ANNONCE, it)) })
                        Ecran.ANNONCE -> EcranAnnonce(
                            id = haut.cle.orEmpty(), onRetour = ::retour, onSource = { ouvrir(Page(Ecran.SOURCE, it)) }, onFil = ::revenirAuFil,
                            onImage = { ouvrir(Page(Ecran.IMAGE, it)) },
                        )
                        // La clé est l'adresse de l'image de l'annonce.
                        Ecran.IMAGE -> EcranImage(adresse = haut.cle.orEmpty(), onRetour = ::retour)
                        Ecran.REGLAGES -> EcranReglages(
                            reglages, onRetour = ::retour, onAPropos = { ouvrir(Ecran.A_PROPOS) }, onSources = { ouvrir(Ecran.SOURCES) },
                            onNouvelleVersion = { ouvrir(Ecran.NOUVELLE_VERSION) },
                            onRevoir = { ouvrir(Ecran.REVOIR_LES_CHOIX) },
                        )
                        Ecran.REVOIR_LES_CHOIX -> Accompagnement(reglages, onQuitter = ::retour)
                        Ecran.NOUVELLE_VERSION -> EcranNouvelleVersion(onRetour = ::retour)
                        Ecran.SOURCES -> EcranSources(reglages, onRetour = ::retour, onSource = { ouvrir(Page(Ecran.SOURCE, it)) })
                        Ecran.SOURCE -> EcranSource(
                            id = haut.cle.orEmpty(), reglages = reglages, onRetour = ::retour,
                            onDocuments = { ouvrir(Page(Ecran.DOCUMENTS, haut.cle)) },
                            onAdresseFlux = { ouvrir(Page(Ecran.ADRESSE_FLUX, haut.cle)) },
                            onAnnonce = { ouvrir(Page(Ecran.ANNONCE, it)) },
                        )
                        Ecran.DOCUMENTS -> EcranDocuments(id = haut.cle.orEmpty(), reglages = reglages, onRetour = ::retour)
                        Ecran.ADRESSE_FLUX -> EcranAdresseFlux(id = haut.cle.orEmpty(), reglages = reglages, onRetour = ::retour)
                        Ecran.A_PROPOS -> EcranAPropos(
                            sitesDesSources = sitesDesSources(
                                reglages.sourcesAVerifier().flatMap { listOfNotNull(reglages.adresseFlux(it)) + it.autresFlux + it.adressesDocuments } +
                                    Adresses.CATALOGUE,
                            ),
                            onRetour = ::retour, onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) },
                        )
                        Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(onRetour = ::retour)
                    }
                }
            }
        }
    }
}
