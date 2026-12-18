package io.github.auborddulit.mairiepoppins.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sitesDesSources

/** Les écrans de l'appli. */
enum class Ecran { ACCUEIL, ANNONCE, REGLAGES, A_PROPOS, QUOI_DE_NEUF, SOURCE, DOCUMENTS, ADRESSE_FLUX }

/** Un écran de la pile, avec ce qu'il montre : l'annonce (écran Annonce) ou la source (écrans d'une source). */
data class Page(val ecran: Ecran, val cle: String? = null) {
    fun enTexte(): String = ecran.name + "|" + cle.orEmpty()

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
fun Appli(reglages: Reglages) {
    KitTheme(mode = reglages.theme, accent = reglages.accent) {
        val pile = rememberSaveable(
            saver = listSaver(save = { liste -> liste.map { it.enTexte() } }, restore = { it.map(Page::depuisTexte).toMutableStateList() }),
        ) { mutableStateListOf(Page(Ecran.ACCUEIL)) }

        fun ouvrir(page: Page) = pile.add(page)
        fun ouvrir(ecran: Ecran) = ouvrir(Page(ecran))
        fun retour() {
            if (pile.size > 1) pile.removeAt(pile.lastIndex)
        }

        BackHandler(enabled = pile.size > 1) { retour() }

        val haut = pile.last()
        when (haut.ecran) {
            Ecran.ACCUEIL -> EcranAccueil(
                reglages,
                onReglages = { ouvrir(Ecran.REGLAGES) },
                onAnnonce = { id -> ouvrir(Page(Ecran.ANNONCE, id)) },
            )
            Ecran.ANNONCE -> EcranAnnonce(
                id = haut.cle.orEmpty(), onRetour = ::retour, onSource = { ouvrir(Page(Ecran.SOURCE, it)) },
            )
            Ecran.REGLAGES -> EcranReglages(
                reglages, onRetour = ::retour, onAPropos = { ouvrir(Ecran.A_PROPOS) }, onSource = { ouvrir(Page(Ecran.SOURCE, it)) },
            )
            Ecran.SOURCE -> EcranSource(
                id = haut.cle.orEmpty(), reglages = reglages, onRetour = ::retour,
                onDocuments = { ouvrir(Page(Ecran.DOCUMENTS, haut.cle)) },
                onAdresseFlux = { ouvrir(Page(Ecran.ADRESSE_FLUX, haut.cle)) },
            )
            Ecran.DOCUMENTS -> EcranDocuments(id = haut.cle.orEmpty(), onRetour = ::retour)
            Ecran.ADRESSE_FLUX -> EcranAdresseFlux(id = haut.cle.orEmpty(), reglages = reglages, onRetour = ::retour)
            Ecran.A_PROPOS -> EcranAPropos(
                sitesDesSources = sitesDesSources(Sources.TOUTES.flatMap { listOfNotNull(reglages.adresseFlux(it), it.adresseDocuments) }),
                onRetour = ::retour, onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) },
            )
            Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(onRetour = ::retour)
        }
    }
}
