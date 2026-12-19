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
import androidx.compose.ui.unit.Dp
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
import io.github.auborddulit.mairiepoppins.flux.Niveau
import io.github.auborddulit.mairiepoppins.flux.niveau
import io.github.auborddulit.mairiepoppins.flux.niveauDAlerte
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import java.time.LocalDate
import java.time.ZoneId

/*
 * Ce que les trois écrans d'alerte (crues, feux, météo) et la carte « Alertes en cours » du Fil ont en commun
 * (maquettes 35 à 45, 64). Le contour du rond d'une alerte est à la couleur de son niveau (jaune, orange, rouge :
 * CouleursVigilance.kt) ; le niveau est toujours écrit en toutes lettres (guide § 11).
 */

/** Plus de 24 heures sans mise à jour réussie : l'appli ne sait plus, et l'écrit (« Inconnu ») au lieu de rassurer. */
internal const val DELAI_INCONNU_MS = 24 * 3_600_000L

/** Vrai si la source n'a jamais été lue, ou pas depuis plus de 24 heures. */
internal fun sansNouvelles(derniereReussite: Long?, maintenant: Long): Boolean =
    derniereReussite == null || maintenant - derniereReussite > DELAI_INCONNU_MS

/** Le rond d'une alerte : contour à la couleur du niveau ; sans niveau, un contour gris fin. L'icône reste neutre. */
@Composable
internal fun RondAlerte(icone: ImageVector, niveau: Niveau?, taille: Dp = 36.dp) {
    val c = Kit.couleurs
    Box(
        Modifier.size(taille).clip(CircleShape)
            .border(if (niveau != null) 2.5.dp else 1.5.dp, if (niveau != null) couleurDe(niveau) else c.texteAttenue, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp), tint = c.texte)
    }
}

/** Une ligne de « En ce moment ». */
@Composable
internal fun LigneEnCeMoment(icone: ImageVector, niveau: Niveau?, titre: String, detail: String) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RondAlerte(icone, niveau)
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

/** « Pas de mise à jour depuis hier à 18 h », « Pas encore de mise à jour ». */
@Composable
private fun sansMiseAJour(derniereReussite: Long?, maintenant: Long): String =
    if (derniereReussite == null) stringResource(R.string.alerte_jamais_maj)
    else stringResource(R.string.alerte_sans_maj_depuis, depuisLe(derniereReussite, maintenant))

/** La ligne « Inconnu » de « En ce moment » (maquette 64) : à la place de « Pas de vigilance » quand on ne sait plus. */
@Composable
internal fun LigneInconnu(icone: ImageVector, derniereReussite: Long?, maintenant: Long) =
    LigneEnCeMoment(icone, null, stringResource(R.string.alerte_inconnu), sansMiseAJour(derniereReussite, maintenant))

/**
 * Sous « En ce moment » : l'heure de la dernière mise à jour, puis la mention officielle (FR-Alert, préfecture).
 * [inconnuEcrit] : la carte dit déjà « Inconnu » et depuis quand, on ne le répète pas.
 */
@Composable
internal fun Fraicheur(derniereReussite: Long?, maintenant: Long, inconnuEcrit: Boolean) {
    val urgence = stringResource(R.string.alerte_urgence)
    val quand = when {
        inconnuEcrit || derniereReussite == null -> null
        sansNouvelles(derniereReussite, maintenant) -> stringResource(R.string.alerte_sans_maj_depuis_phrase, depuisLe(derniereReussite, maintenant))
        else -> stringResource(R.string.alerte_a_jour, verifieLe(derniereReussite, maintenant))
    }
    Precision(if (quand == null) urgence else quand + "\n" + urgence)
}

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

/** « Pour le 18 déc. · reçu aujourd'hui à 10 h 47 ». */
@Composable
internal fun detailChangement(jour: String, a: Annonce, maintenant: Long): String =
    stringResource(R.string.changement_detail, jour, depuisLe(a.date, maintenant))

/** « Reçu aujourd'hui à 10 h 47 » (crues : la vigilance vaut dès qu'elle est publiée). */
@Composable
internal fun changementRecu(a: Annonce, maintenant: Long): String = stringResource(R.string.changement_recu, depuisLe(a.date, maintenant))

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

/** Une ligne de la carte « Alertes en cours » du Fil ; [source] : l'alerte dont elle ouvre l'écran. */
@Immutable
internal data class AlerteAccueil(val cle: String, val icone: ImageVector, val titre: String, val detail: String, val source: String, val niveau: Niveau)

/**
 * Les alertes à montrer en tête du Fil, pour les sources suivies : la vigilance météo la plus forte (dès le jaune),
 * les feux (massif orange ou rouge, danger élevé ou plus), la vigilance crues (dès le jaune). La plus forte en premier.
 */
@Composable
internal fun alertesDeLAccueil(suivies: List<Source>, annonces: List<Annonce>, maintenant: Long): List<AlerteAccueil> {
    val ids = suivies.map { it.id }.toSet()
    val aujourdhui = jourA(maintenant)
    val liste = mutableListOf<AlerteAccueil>()
    if (Sources.VIGILANCE_66.id in ids) {
        Meteo.plusForte(Meteo.enCours(annonces, Sources.VIGILANCE_66.id, aujourdhui))?.let { v ->
            liste += AlerteAccueil("meteo", Icones.Nuage, titreMeteo(v), stringResource(R.string.feux_meteo_france, jourMeteo(v, aujourdhui)), Sources.VIGILANCE_66.id, v.couleur.niveau)
        }
    }
    if (Sources.FEUX_66.id in ids) {
        Feux.enCours(annonces, Sources.FEUX_66.id, aujourdhui).filter { it.forte }.forEach { a ->
            liste += AlerteAccueil("feux-" + a.serie, Icones.Flamme, stringResource(titreFeux(a)), detailFeux(a, aujourdhui), Sources.FEUX_66.id, a.niveauDAlerte)
        }
    }
    if (Sources.CRUES_TET.id in ids) {
        val crues = Crues.etat(annonces, Sources.CRUES_TET.id)
        val annonce = crues.annonce
        val niveau = crues.couleur.niveau
        if (niveau != null && annonce != null) {
            liste += AlerteAccueil(
                "crues", Icones.Vague, stringResource(titreVigilance(crues.couleur)),
                stringResource(R.string.crues_depuis_vigicrues, depuisLe(crues.depuis ?: annonce.date, maintenant)), Sources.CRUES_TET.id, niveau,
            )
        }
    }
    return liste.sortedByDescending { it.niveau }
}

/**
 * « Alertes en cours » (maquettes 35, 38, 41, 44, 45) : une seule carte, une ligne par alerte, qui ouvre l'écran de
 * l'alerte. De l'orange ou du rouge : la carte est bordée de la couleur de l'alerte la plus forte (la première) ;
 * que du jaune : pas de bord. À droite du titre, l'heure de la mise à jour la plus ancienne de ces alertes.
 */
@Composable
internal fun CarteAlertes(alertes: List<AlerteAccueil>, misAJourLe: Long?, maintenant: Long, onOuvrir: (String) -> Unit) {
    val c = Kit.couleurs
    val plusForte = alertes.firstOrNull()?.niveau?.takeIf { it.fort }
    val bord = if (plusForte != null) Modifier.border(2.dp, couleurDe(plusForte), RoundedCornerShape(16.dp)) else Modifier
    Carte(bord, interieur = PaddingValues(0.dp), espacement = 0.dp) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.alertes_en_cours), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                color = if (plusForte != null) c.texte else c.texteSecondaire, modifier = Modifier.weight(1f),
            )
            if (misAJourLe != null) {
                Text(
                    if (jour(misAJourLe, maintenant) == Jour.AUJOURDHUI) stringResource(R.string.alertes_maj_a, heure(misAJourLe))
                    else stringResource(R.string.alertes_maj, depuisLe(misAJourLe, maintenant)),
                    style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire, modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        alertes.forEachIndexed { i, a ->
            if (i > 0) Separateur()
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.voir_alerte)) { onOuvrir(a.source) }
                    .heightIn(min = 60.dp).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RondAlerte(a.icone, a.niveau, 32.dp)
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
