package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.CouleurCrues
import io.github.auborddulit.mairiepoppins.flux.Crues
import io.github.auborddulit.mairiepoppins.flux.Source

/** « Vigilance crues jaune sur la Têt » (bandeau de l'accueil). */
fun titreVigilance(couleur: CouleurCrues): Int = when (couleur) {
    CouleurCrues.VERT -> R.string.crues_bandeau_vert
    CouleurCrues.JAUNE -> R.string.crues_bandeau_jaune
    CouleurCrues.ORANGE -> R.string.crues_bandeau_orange
    CouleurCrues.ROUGE -> R.string.crues_bandeau_rouge
}

/** « Vigilance jaune », « Pas de vigilance (vert) » (écran de la source). */
private fun etatVigilance(couleur: CouleurCrues): Int = when (couleur) {
    CouleurCrues.VERT -> R.string.crues_etat_vert
    CouleurCrues.JAUNE -> R.string.crues_etat_jaune
    CouleurCrues.ORANGE -> R.string.crues_etat_orange
    CouleurCrues.ROUGE -> R.string.crues_etat_rouge
}

/**
 * Ce que l'écran d'une alerte de crues montre à la place des infos pratiques et des documents (maquettes 36
 * et 37) : la couleur actuelle et la hauteur d'eau, les sources, « Voir sur Vigicrues », les derniers changements.
 */
@Composable
internal fun SectionCrues(source: Source, annonces: List<Annonce>, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit) {
    val c = Kit.couleurs
    val etat = Crues.etat(annonces, source.id)
    TitreSection(stringResource(R.string.vigilance_crues))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val rond = Modifier.size(36.dp).clip(CircleShape)
            Box(
                if (etat.couleur.enVigilance) rond.background(c.accentDoux) else rond.border(1.5.dp, c.texteAttenue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icones.Alerte, contentDescription = null, modifier = Modifier.size(20.dp),
                    tint = if (etat.couleur.enVigilance) c.texteAccentDoux else c.texte,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(etatVigilance(etat.couleur)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = c.texte)
                val depuis = etat.depuis
                Text(
                    when {
                        depuis == null -> stringResource(R.string.crues_aucun_changement)
                        etat.couleur.enVigilance -> stringResource(R.string.crues_depuis, depuisLe(depuis, maintenant))
                        else -> stringResource(R.string.crues_retour_au_vert, depuisLe(depuis, maintenant))
                    },
                    style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                )
            }
        }
        val h = etat.hauteur
        if (h != null) {
            Separateur()
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icones.Vague, contentDescription = null, tint = c.texte)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.crues_hauteur_a, h.station), style = MaterialTheme.typography.bodyLarge, color = c.texte)
                    val metres = String.format(langue(), "%.2f", h.metres)
                    val mesure = h.mesureeLe
                    Text(
                        if (mesure == null) stringResource(R.string.crues_metres, metres)
                        else stringResource(R.string.crues_metres_quand, metres, depuisLe(mesure, maintenant)),
                        style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                    )
                }
            }
        }
    }
    Aide(stringResource(R.string.crues_sources), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
    Spacer(Modifier.padding(top = 4.dp))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        LigneReglage(stringResource(R.string.voir_sur_vigicrues), sousTitre = site(source.site), onClick = { ouvrir.lien(source.site) })
    }

    val changements = annonces.filter { it.source == source.id && Crues.couleur(it) != null }.sortedByDescending { Crues.depuis(it) }
    DerniersChangements(changements, Icones.Alerte, maintenant, onAnnonce)
}

/** « Derniers changements » d'une alerte (crues, feux) : une ligne par annonce, qui l'ouvre. */
@Composable
internal fun DerniersChangements(changements: List<Annonce>, icone: ImageVector, maintenant: Long, onAnnonce: (String) -> Unit) {
    val c = Kit.couleurs
    if (changements.isNotEmpty()) {
        TitreSection(stringResource(R.string.derniers_changements))
        Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
            changements.forEachIndexed { i, a ->
                if (i > 0) Separateur()
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onAnnonce(a.id) }.heightIn(min = 60.dp)
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icone, contentDescription = null, tint = c.texte)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(a.titre, style = MaterialTheme.typography.bodyLarge, color = c.texte)
                        Text(dateDeCarte(a.date, maintenant), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                    }
                    Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 4.dp).size(22.dp))
                }
            }
        }
    }
}
