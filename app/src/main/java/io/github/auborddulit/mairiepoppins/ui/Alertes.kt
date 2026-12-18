package io.github.auborddulit.mairiepoppins.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import io.github.auborddulit.mairiepoppins.flux.Crues
import io.github.auborddulit.mairiepoppins.flux.Feux
import io.github.auborddulit.mairiepoppins.flux.Meteo
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import java.time.LocalDate
import java.time.ZoneId

/*
 * Ce que les trois écrans d'alerte (crues, feux, météo) et la carte « Alertes en cours » de l'accueil ont en commun
 * (maquettes 35 à 45). Une alerte qui compte est en rouge de sens (Kit.couleurs.erreur, guide § 3), qui ne change pas
 * avec l'accent ; son niveau est toujours écrit en toutes lettres (guide § 11).
 */

/** Le rond d'une alerte : contour et icône rouges quand elle compte, sinon neutres. */
@Composable
internal fun RondAlerte(icone: ImageVector, fort: Boolean) {
    val c = Kit.couleurs
    Box(
        Modifier.size(36.dp).clip(CircleShape).border(1.5.dp, if (fort) c.erreur else c.texteAttenue, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (fort) c.erreur else c.texte)
    }
}

/** Une ligne de « En ce moment ». */
@Composable
internal fun LigneEnCeMoment(icone: ImageVector, fort: Boolean, titre: String, detail: String) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RondAlerte(icone, fort)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = c.texte)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
}

/** « En ce moment » et sa carte. */
@Composable
internal fun EnCeMoment(contenu: @Composable () -> Unit) {
    TitreSection(stringResource(R.string.en_ce_moment))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) { contenu() }
}

/** Une précision en gris sous une carte (règle, saison, sources). */
@Composable
internal fun Precision(texte: String) = Aide(texte, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))

/** Les liens vers les sites officiels (titre, adresse), dans une carte, puis la source des données. */
@Composable
internal fun LiensEtSource(tousLesLiens: List<Pair<String, String?>>, source: String, ouvrir: OuvreurDeLiens) {
    // Une source du catalogue peut n'avoir pas de site : son lien n'est pas montré.
    val liens = tousLesLiens.mapNotNull { (titre, adresse) -> adresse?.let { titre to it } }
    Spacer(Modifier.padding(top = 4.dp))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        liens.forEachIndexed { i, (titre, adresse) ->
            if (i > 0) Separateur()
            LigneReglage(titre, sousTitre = site(adresse), onClick = { ouvrir.lien(adresse) })
        }
    }
    Precision(source)
}

/** Une ligne de « Derniers changements » : un titre court, puis le jour concerné et l'heure où l'annonce est arrivée. */
@Immutable
internal data class Changement(val id: String, val titre: String, val detail: String)

/** « 18 déc. · aujourd'hui à 10:47 ». */
@Composable
internal fun detailChangement(jour: String, a: Annonce, maintenant: Long): String =
    stringResource(R.string.changement_detail, jour, depuisLe(a.date, maintenant))

/** « 18 juil. » (avec l'année si ce n'est pas celle d'aujourd'hui). */
@Composable
internal fun jourCourt(j: LocalDate): String =
    jourEtMois(j.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), j.year != LocalDate.now().year)

@Composable
internal fun DerniersChangements(lignes: List<Changement>, icone: ImageVector, onAnnonce: (String) -> Unit) {
    val c = Kit.couleurs
    if (lignes.isEmpty()) return
    TitreSection(stringResource(R.string.derniers_changements))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        lignes.forEachIndexed { i, l ->
            if (i > 0) Separateur()
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onAnnonce(l.id) }.heightIn(min = 60.dp)
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icone, contentDescription = null, tint = c.texte)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(l.titre, style = MaterialTheme.typography.bodyLarge, color = c.texte)
                    Text(l.detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                }
                Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 4.dp).size(22.dp))
            }
        }
    }
}

/** Une ligne de la carte « Alertes en cours » de l'accueil. */
@Immutable
internal data class AlerteAccueil(val cle: String, val icone: ImageVector, val titre: String, val detail: String, val annonce: Annonce)

/**
 * Les alertes à montrer en tête de l'accueil, pour les sources suivies : la vigilance météo la plus forte (dès le jaune),
 * les feux (massif orange ou rouge, danger élevé ou plus), la vigilance crues (dès le jaune).
 */
@Composable
internal fun alertesDeLAccueil(suivies: List<Source>, annonces: List<Annonce>, maintenant: Long): List<AlerteAccueil> {
    val ids = suivies.map { it.id }.toSet()
    val aujourdhui = jourA(maintenant)
    val liste = mutableListOf<AlerteAccueil>()
    if (Sources.VIGILANCE_66.id in ids) {
        Meteo.plusForte(Meteo.enCours(annonces, Sources.VIGILANCE_66.id, aujourdhui))?.let { v ->
            liste += AlerteAccueil("meteo", Icones.Nuage, titreMeteo(v), stringResource(R.string.feux_meteo_france, jourMeteo(v, aujourdhui)), v.annonce)
        }
    }
    if (Sources.FEUX_66.id in ids) {
        Feux.enCours(annonces, Sources.FEUX_66.id, aujourdhui).filter { it.forte }.forEach { a ->
            liste += AlerteAccueil("feux-" + a.serie, Icones.Flamme, stringResource(titreFeux(a)), detailFeux(a, aujourdhui), a.annonce)
        }
    }
    if (Sources.CRUES_TET.id in ids) {
        val crues = Crues.etat(annonces, Sources.CRUES_TET.id)
        val annonce = crues.annonce
        if (crues.couleur.enVigilance && annonce != null) {
            liste += AlerteAccueil(
                "crues", Icones.Vague, stringResource(titreVigilance(crues.couleur)),
                stringResource(R.string.crues_depuis_vigicrues, depuisLe(crues.depuis ?: annonce.date, maintenant)), annonce,
            )
        }
    }
    return liste
}

/** « Alertes en cours » : une seule carte, bordée de rouge, une ligne par alerte qui ouvre son annonce (maquette 44). */
@Composable
internal fun CarteAlertes(alertes: List<AlerteAccueil>, onOuvrir: (Annonce) -> Unit) {
    val c = Kit.couleurs
    val forme = RoundedCornerShape(16.dp)
    Carte(Modifier.border(1.5.dp, c.erreur, forme), interieur = PaddingValues(0.dp), espacement = 0.dp) {
            Text(
                stringResource(R.string.alertes_en_cours), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                color = c.erreur, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp),
            )
            alertes.forEachIndexed { i, a ->
                if (i > 0) Separateur()
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.ouvrir_annonce)) { onOuvrir(a.annonce) }
                        .heightIn(min = 60.dp).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(a.icone, contentDescription = null, tint = c.erreur)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(a.titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte)
                        Text(a.detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                    }
                    Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 4.dp).size(22.dp))
                }
            }
    }
}
