package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.flux.Niveau

/*
 * Les couleurs des niveaux de vigilance : jaune, orange, rouge. Écart voulu avec le kit (cahier des charges, § 5), qui
 * n'a que le rouge de sens : ce sont les seules couleurs écrites dans l'appli, et elles ne le sont qu'ici. Elles ne
 * servent qu'au contour du rond d'une alerte et au bord de la carte « Alertes en cours » (maquettes 35 à 45) ; le
 * niveau reste toujours écrit en toutes lettres. Teintes plus soutenues en clair (un jaune vif ne se voit pas sur une
 * carte claire), plus vives en sombre.
 */
private val JAUNE_CLAIR = Color(0xFFD9A400)
private val ORANGE_CLAIR = Color(0xFFE8590C)
private val ROUGE_CLAIR = Color(0xFFC62828)
private val JAUNE_SOMBRE = Color(0xFFFFD600)
private val ORANGE_SOMBRE = Color(0xFFFF7B00)
private val ROUGE_SOMBRE = Color(0xFFEF5350)

@Composable
internal fun couleurDe(niveau: Niveau): Color {
    val sombre = Kit.couleurs.sombre
    return when (niveau) {
        Niveau.JAUNE -> if (sombre) JAUNE_SOMBRE else JAUNE_CLAIR
        Niveau.ORANGE -> if (sombre) ORANGE_SOMBRE else ORANGE_CLAIR
        Niveau.ROUGE -> if (sombre) ROUGE_SOMBRE else ROUGE_CLAIR
    }
}
