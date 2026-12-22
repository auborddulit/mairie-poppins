package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source

/*
 * « Suivre d'abord » (lot 4 de docs/analyse-experience.md, maquettes 23, 60 à 62, 65, 66) : suivre met une commune ou
 * une alerte dans le Fil, et les notifications sont une option de ce qui est suivi. Ici, les boutons qui le règlent :
 * la rangée du haut de l'écran d'une commune, et le bouton de droite de la liste « Communes et alertes ».
 */

/** Plein : l'action à faire (« Suivre »). Doux : allumé. Contour : éteint. */
internal enum class StylePilule { PLEIN, DOUX, CONTOUR }

/** Un bouton en pilule qui se touche comme un interrupteur (48 dp de haut au toucher, 40 à l'œil). */
@Composable
internal fun Pilule(texte: String, icone: ImageVector, style: StylePilule, allume: Boolean, onChange: (Boolean) -> Unit) {
    val c = Kit.couleurs
    val encre = when (style) {
        StylePilule.PLEIN -> c.surAccent
        StylePilule.DOUX -> c.texteAccentDoux
        StylePilule.CONTOUR -> c.texte
    }
    val fond = when (style) {
        StylePilule.PLEIN -> Modifier.background(c.accent)
        StylePilule.DOUX -> Modifier.background(c.accentDoux)
        StylePilule.CONTOUR -> Modifier.border(1.dp, c.texteAttenue, CircleShape)
    }
    Box(
        Modifier.heightIn(min = 48.dp).clip(CircleShape).toggleable(value = allume, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.Center,
    ) {
        CorpsDePilule(texte, icone, encre, fond)
    }
}

/** La même pilule, pleine, pour une action qu'on fait une fois (« Ajouter à mon agenda »). */
@Composable
internal fun BoutonPilule(texte: String, icone: ImageVector, onClick: () -> Unit) {
    val c = Kit.couleurs
    Box(
        Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CorpsDePilule(texte, icone, c.surAccent, Modifier.background(c.accent))
    }
}

@Composable
private fun CorpsDePilule(texte: String, icone: ImageVector, encre: Color, fond: Modifier) {
    Row(
        Modifier.heightIn(min = 40.dp).clip(CircleShape).then(fond).padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, modifier = Modifier.size(18.dp), tint = encre)
        Spacer(Modifier.width(6.dp))
        Text(texte, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = encre, maxLines = 1)
    }
}

/**
 * Le haut de l'écran d'une commune ou d'une alerte. Pas suivie : « Suivre », et ce que le bouton fait. Suivie :
 * « Dans ton Fil » (un toucher : ne plus suivre) et « Notifications » ou « Sans notifications ».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RangeeSuivi(source: Source, reglages: Reglages) {
    val c = Kit.couleurs
    if (!reglages.suivie(source)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Pilule(stringResource(R.string.suivre_accueil), KitIcones.Ajouter, StylePilule.PLEIN, false) { reglages.changerSuivie(source, it) }
            Text(
                stringResource(if (source.genre == Genre.ALERTE) R.string.suivre_explication_alerte else R.string.suivre_explication),
                style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                modifier = Modifier.weight(1f).padding(start = 14.dp),
            )
        }
    } else {
        val cloche = reglages.cloche(source)
        // Sur un écran étroit ou avec de grands caractères, le second bouton passe à la ligne.
        FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pilule(stringResource(R.string.sur_accueil), KitIcones.Fait, StylePilule.DOUX, true) { reglages.changerSuivie(source, it) }
            Pilule(
                stringResource(if (cloche) R.string.titre_notifications else R.string.sans_notifications),
                if (cloche) Icones.Cloche else Icones.ClocheCoupee,
                if (cloche) StylePilule.DOUX else StylePilule.CONTOUR, cloche,
            ) { reglages.changerCloche(source, it) }
        }
    }
}

/**
 * À droite d'une ligne de « Communes et alertes » : « Suivre », ou une coche quand c'est suivi (un toucher : ne plus
 * suivre). Les notifications se règlent sur l'écran de la commune. Pour le lecteur d'écran : « Suivre · Fillols ».
 */
@Composable
internal fun BoutonSuivre(suivie: Boolean, nom: String, onChange: (Boolean) -> Unit) {
    val c = Kit.couleurs
    val description = stringResource(R.string.suivre_source, nom)
    Box(
        Modifier.heightIn(min = 48.dp).clip(CircleShape)
            .toggleable(value = suivie, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (suivie) {
            Box(Modifier.padding(horizontal = 6.dp).size(36.dp).clip(CircleShape).background(c.accentDoux), contentAlignment = Alignment.Center) {
                Icon(KitIcones.Fait, contentDescription = null, modifier = Modifier.size(20.dp), tint = c.texteAccentDoux)
            }
        } else {
            Box(
                Modifier.heightIn(min = 36.dp).clip(CircleShape).border(1.dp, c.accent, CircleShape).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.suivre_accueil), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = c.accent)
            }
        }
    }
}
