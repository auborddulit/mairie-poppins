package io.github.auborddulit.mairiepoppins.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.toMutableStateList
import io.github.auborddulit.kit.KitTheme
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sitesDesSources

/** Les écrans de l'appli. */
enum class Ecran { ACCUEIL, REGLAGES, A_PROPOS, QUOI_DE_NEUF }

/**
 * L'appli entière : le thème du kit, puis l'écran du haut de la pile.
 * La flèche de retour et le geste « retour » du téléphone font la même chose.
 */
@Composable
fun Appli(reglages: Reglages) {
    KitTheme(mode = reglages.theme, accent = reglages.accent) {
        val pile = rememberSaveable(
            saver = listSaver(save = { liste -> liste.map { it.name } }, restore = { it.map(Ecran::valueOf).toMutableStateList() }),
        ) { mutableStateListOf(Ecran.ACCUEIL) }

        fun ouvrir(ecran: Ecran) = pile.add(ecran)
        fun retour() {
            if (pile.size > 1) pile.removeAt(pile.lastIndex)
        }

        BackHandler(enabled = pile.size > 1) { retour() }

        when (pile.last()) {
            Ecran.ACCUEIL -> EcranAccueil(onReglages = { ouvrir(Ecran.REGLAGES) })
            Ecran.REGLAGES -> EcranReglages(reglages, onRetour = ::retour, onAPropos = { ouvrir(Ecran.A_PROPOS) })
            Ecran.A_PROPOS -> EcranAPropos(
                sitesDesSources = sitesDesSources(Sources.TOUTES.map(reglages::adresseFlux)),
                onRetour = ::retour, onQuoiDeNeuf = { ouvrir(Ecran.QUOI_DE_NEUF) },
            )
            Ecran.QUOI_DE_NEUF -> EcranQuoiDeNeuf(onRetour = ::retour)
        }
    }
}
