package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** La durée du fondu, en millisecondes : le guide du kit (§ 12) veut des transitions « discrètes et courtes ». */
internal const val DUREE_FONDU = 180

/**
 * Un fondu très court quand on change d'écran ou d'onglet (lot 8 de `docs/analyse-experience.md`) : le nouvel écran
 * apparaît sur le fond de l'appli. L'ancien n'est pas gardé pendant le fondu : deux écrans de la pile ne sont jamais
 * dessinés en même temps (leurs états gardés ont la même place). Rien ne bouge au lancement de l'appli, ni quand le
 * téléphone a ses animations retirées (la durée suit le réglage du téléphone).
 */
@Composable
internal fun Fondu(cle: String, contenu: @Composable () -> Unit) {
    val lancement = remember { booleanArrayOf(true) }
    val opacite = remember(cle) { Animatable(if (lancement[0]) 1f else 0f) }
    LaunchedEffect(cle) {
        lancement[0] = false
        opacite.animateTo(1f, tween(DUREE_FONDU))
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacite.value }) { contenu() }
}
