package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.AlerteFeux
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Feux
import io.github.auborddulit.mairiepoppins.flux.SerieFeux
import io.github.auborddulit.mairiepoppins.flux.Source
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Les jours des flux sont ceux de la France métropolitaine. */
private val PARIS: ZoneId = ZoneId.of("Europe/Paris")

/** Le jour (à Paris) d'un instant. */
fun jourA(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(PARIS).toLocalDate()

/** Hors saison des feux : de mi-septembre à mai, les sources ne publient rien. */
private fun horsSaison(jour: LocalDate): Boolean =
    jour.monthValue < 6 || jour.monthValue > 9 || (jour.monthValue == 9 && jour.dayOfMonth > 15)

/** « Massif du Conflent en orange », « Danger de feux élevé ». */
fun titreFeux(a: AlerteFeux): Int = when (a.serie) {
    SerieFeux.MASSIF -> if (a.niveau >= 3) R.string.feux_massif_rouge else R.string.feux_massif_orange
    SerieFeux.DANGER -> when {
        a.niveau >= 4 -> R.string.feux_danger_tres_eleve
        a.niveau == 3 -> R.string.feux_danger_eleve
        else -> R.string.feux_danger_modere
    }
}

/** « Véhicules interdits sur les pistes · demain », « du 18 juil. au 19 juil. · Météo-France ». */
@Composable
fun detailFeux(a: AlerteFeux, aujourdhui: LocalDate): String {
    val quand = periodeFeux(a, aujourdhui)
    return when (a.serie) {
        SerieFeux.MASSIF -> stringResource(if (a.niveau >= 3) R.string.feux_acces_interdit else R.string.feux_vehicules_interdits, quand)
        SerieFeux.DANGER -> stringResource(R.string.feux_meteo_france, quand)
    }
}

@Composable
private fun jour(j: LocalDate): String = jourEtMois(j.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), j.year != LocalDate.now().year)

/** « aujourd'hui », « demain », « le 20 juil. », « jusqu'à demain », « jusqu'au 20 juil. », « du 18 juil. au 19 juil. ». */
@Composable
private fun periodeFeux(a: AlerteFeux, aujourdhui: LocalDate): String {
    val demain = aujourdhui.plusDays(1)
    val unJour = a.debut == a.fin || (a.debut <= aujourdhui && a.fin == aujourdhui)
    return when {
        unJour && a.fin == aujourdhui -> stringResource(R.string.feux_aujourdhui)
        unJour && a.fin == demain -> stringResource(R.string.feux_demain)
        unJour -> stringResource(R.string.feux_le, jour(a.fin))
        a.debut <= aujourdhui && a.fin == demain -> stringResource(R.string.feux_jusqu_a_demain)
        a.debut <= aujourdhui -> stringResource(R.string.feux_jusqu_au, jour(a.fin))
        else -> stringResource(R.string.feux_du_au, jour(a.debut), jour(a.fin))
    }
}

/** Le rond d'une alerte : plein (accent doux) quand c'est fort, sinon un simple contour. */
@Composable
internal fun RondAlerte(fort: Boolean) {
    val c = Kit.couleurs
    val rond = Modifier.size(36.dp).clip(CircleShape)
    Box(if (fort) rond.background(c.accentDoux) else rond.border(1.5.dp, c.texteAttenue, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icones.Flamme, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (fort) c.texteAccentDoux else c.texte)
    }
}

/**
 * Ce que l'écran des feux de forêt montre à la place des infos pratiques et des documents (maquettes 39 et 40) :
 * ce qui vaut aujourd'hui ou demain (massif du Conflent, danger de feux), la règle du massif, les sources, les deux
 * cartes officielles, les derniers changements.
 */
@Composable
internal fun SectionFeux(source: Source, annonces: List<Annonce>, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit) {
    val c = Kit.couleurs
    val aujourdhui = jourA(maintenant)
    val enCours = Feux.enCours(annonces, source.id, aujourdhui)
    TitreSection(stringResource(R.string.en_ce_moment))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        if (enCours.isEmpty()) {
            LigneAlerte(false, stringResource(R.string.feux_rien), stringResource(R.string.feux_rien_detail))
        } else {
            enCours.forEachIndexed { i, a ->
                if (i > 0) Separateur()
                LigneAlerte(a.forte, stringResource(titreFeux(a)), detailFeux(a, aujourdhui))
            }
        }
    }
    val massif = enCours.firstOrNull { it.serie == SerieFeux.MASSIF }
    val aides = buildList {
        if (massif != null) add(if (massif.niveau >= 3) R.string.feux_regle_rouge else R.string.feux_regle_orange)
        if (enCours.isEmpty() && horsSaison(aujourdhui)) add(R.string.feux_hors_saison)
        add(R.string.feux_sources)
    }
    aides.forEach { Aide(stringResource(it), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp)) }
    Spacer(Modifier.padding(top = 4.dp))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        LigneReglage(stringResource(R.string.feux_carte_massifs), sousTitre = site(source.site), onClick = { ouvrir.lien(source.site) })
        Separateur()
        LigneReglage(stringResource(R.string.feux_meteo_des_forets), sousTitre = site(Adresses.METEO_FORETS), onClick = { ouvrir.lien(Adresses.METEO_FORETS) })
    }
    val changements = annonces.filter { it.source == source.id && Feux.lire(it) != null }.sortedByDescending { it.date }.take(10)
    DerniersChangements(changements, Icones.Flamme, maintenant, onAnnonce)
}

@Composable
private fun LigneAlerte(fort: Boolean, titre: String, detail: String) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RondAlerte(fort)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = c.texte)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
}
