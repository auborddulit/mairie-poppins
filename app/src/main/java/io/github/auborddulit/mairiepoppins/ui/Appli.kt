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
enum class Ecran { ACCUEIL, ANNONCE, REGLAGES, A_PROPOS, QUOI_DE_NEUF }

/** Un écran de la pile, avec l'annonce qu'il montre (écran Annonce). */
data class Page(val ecran: Ecran, val annonce: String? = null) {
    fun enTexte(): String = ecran.name + "|" + annonce.orEmpty()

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
                onReglages = { ouvrir(Ecran.REGLAGES) },
                onAnnonce = { id -> ouvrir(Page(Ecran.ANNONCE, id)) },
            )
            Ecran.ANNONCE -> EcranAnnonce(id = haut.annonce.orEmpty(), onRetour = ::retour)
            Ecran.REGLAGES -> EcranReglages(reglages, onRetour = ::retour, onAPropos = { ouvrir(Ecran.A_PROPOS) })
            Ecran.A_PROPOS -> EcranAPropos(
                sitesDesSources = sitesDesSources(Sources.TOUTES.map(reglages::adresseFlux)),
                onRetour = ::retour, onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) },
            )
            Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(onRetour = ::retour)
        }
    }
}
