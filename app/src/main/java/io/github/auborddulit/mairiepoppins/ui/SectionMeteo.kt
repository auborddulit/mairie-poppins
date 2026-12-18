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
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.CouleurMeteo
import io.github.auborddulit.mairiepoppins.flux.Meteo
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.VigilanceMeteo
import java.time.LocalDate

private fun couleur(c: CouleurMeteo): Int = when (c) {
    CouleurMeteo.JAUNE -> R.string.meteo_jaune
    CouleurMeteo.ORANGE -> R.string.meteo_orange
    CouleurMeteo.ROUGE -> R.string.meteo_rouge
}

private fun phenomene(numero: Int): Int = when (numero) {
    1 -> R.string.meteo_vent
    2 -> R.string.meteo_pluie
    3 -> R.string.meteo_orages
    4 -> R.string.meteo_crues
    5 -> R.string.meteo_neige
    6 -> R.string.meteo_canicule
    7 -> R.string.meteo_froid
    8 -> R.string.meteo_avalanches
    else -> R.string.meteo_vagues
}

/** « Vigilance orange vent ». */
@Composable
fun titreMeteo(v: VigilanceMeteo): String = stringResource(R.string.meteo_vigilance, stringResource(couleur(v.couleur)), stringResource(phenomene(v.phenomene)))

/** « Aujourd'hui », « Demain ». */
@Composable
fun jourMeteo(v: VigilanceMeteo, aujourdhui: LocalDate): String =
    stringResource(if (v.jour == aujourdhui) R.string.meteo_aujourdhui else R.string.meteo_demain)

/** « Aujourd'hui · jaune de 6 h à 14 h, orange de 14 h à minuit » : les plages, écrites en français par la fabrique. */
@Composable
private fun detailMeteo(v: VigilanceMeteo, aujourdhui: LocalDate): String {
    val jour = jourMeteo(v, aujourdhui)
    val plages = v.plages?.takeIf { langue().language == "fr" } ?: return jour
    return stringResource(R.string.meteo_jour_plages, jour, plages.replaceFirstChar { it.lowercase() })
}

/**
 * Ce que l'écran de la vigilance météo montre à la place des infos pratiques et des documents (maquettes 42 et 43) :
 * la vigilance d'aujourd'hui et de demain, phénomène par phénomène, la source, « Voir sur Météo-France », les
 * derniers changements.
 */
@Composable
internal fun SectionMeteo(source: Source, annonces: List<Annonce>, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit) {
    val aujourdhui = jourA(maintenant)
    val enCours = Meteo.enCours(annonces, source.id, aujourdhui)
    TitreSection(stringResource(R.string.en_ce_moment))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        if (enCours.isEmpty()) {
            LigneMeteo(false, stringResource(R.string.meteo_rien), stringResource(R.string.meteo_rien_detail))
        } else {
            enCours.forEachIndexed { i, v ->
                if (i > 0) Separateur()
                LigneMeteo(true, titreMeteo(v), detailMeteo(v, aujourdhui))
            }
        }
    }
    Aide(stringResource(R.string.meteo_sources), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
    Spacer(Modifier.padding(top = 4.dp))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        LigneReglage(stringResource(R.string.voir_sur_meteo_france), sousTitre = site(source.site), onClick = { ouvrir.lien(source.site) })
    }
    val changements = annonces.filter { it.source == source.id && Meteo.lire(it) != null }.sortedByDescending { it.date }.take(10)
    DerniersChangements(changements, Icones.Nuage, maintenant, onAnnonce)
}

@Composable
private fun LigneMeteo(fort: Boolean, titre: String, detail: String) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        val rond = Modifier.size(36.dp).clip(CircleShape)
        Box(if (fort) rond.background(c.accentDoux) else rond.border(1.5.dp, c.texteAttenue, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icones.Nuage, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (fort) c.texteAccentDoux else c.texte)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = c.texte)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
}
