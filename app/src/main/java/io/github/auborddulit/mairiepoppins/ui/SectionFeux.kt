package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.AlerteFeux
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Feux
import io.github.auborddulit.mairiepoppins.flux.SerieFeux
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.niveauDAlerte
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

/** « aujourd'hui », « demain », « le 20 juil. », « jusqu'à demain », « jusqu'au 20 juil. », « du 18 juil. au 19 juil. ». */
@Composable
private fun periodeFeux(a: AlerteFeux, aujourdhui: LocalDate): String {
    val demain = aujourdhui.plusDays(1)
    val unJour = a.debut == a.fin || (a.debut <= aujourdhui && a.fin == aujourdhui)
    return when {
        unJour && a.fin == aujourdhui -> stringResource(R.string.feux_aujourdhui)
        unJour && a.fin == demain -> stringResource(R.string.feux_demain)
        unJour -> stringResource(R.string.feux_le, jourCourt(a.fin))
        a.debut <= aujourdhui && a.fin == demain -> stringResource(R.string.feux_jusqu_a_demain)
        a.debut <= aujourdhui -> stringResource(R.string.feux_jusqu_au, jourCourt(a.fin))
        else -> stringResource(R.string.feux_du_au, jourCourt(a.debut), jourCourt(a.fin))
    }
}

/**
 * Ce que l'écran des feux de forêt montre à la place des infos pratiques et des documents (maquettes 39 et 40), au
 * gabarit commun des alertes : ce qui vaut aujourd'hui ou demain (massif du Conflent, danger de feux), la règle du
 * massif, la fraîcheur et la mention officielle, les deux cartes officielles et les sources, les derniers changements.
 * « Inconnu » au lieu de « Rien à signaler » sans mise à jour depuis plus de 24 heures.
 */
@Composable
internal fun SectionFeux(
    source: Source, annonces: List<Annonce>, derniereReussite: Long?, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit,
) {
    val aujourdhui = jourA(maintenant)
    val enCours = Feux.enCours(annonces, source.id, aujourdhui)
    val inconnu = enCours.isEmpty() && sansNouvelles(derniereReussite, maintenant)
    EnCeMoment {
        if (inconnu) {
            LigneInconnu(Icones.Flamme, derniereReussite, maintenant)
        } else if (enCours.isEmpty()) {
            LigneEnCeMoment(Icones.Flamme, null, stringResource(R.string.feux_rien), stringResource(R.string.feux_rien_detail))
        } else {
            enCours.forEachIndexed { i, a ->
                if (i > 0) Separateur()
                LigneEnCeMoment(Icones.Flamme, a.niveauDAlerte, stringResource(titreFeux(a)), detailFeux(a, aujourdhui))
            }
        }
    }
    val massif = enCours.firstOrNull { it.serie == SerieFeux.MASSIF }
    if (massif != null) Precision(stringResource(if (massif.niveau >= 3) R.string.feux_regle_rouge else R.string.feux_regle_orange))
    if (enCours.isEmpty() && horsSaison(aujourdhui)) Precision(stringResource(R.string.feux_hors_saison))
    Fraicheur(derniereReussite, maintenant, inconnu)
    LiensEtSource(
        listOf(stringResource(R.string.feux_carte_massifs) to source.site, stringResource(R.string.feux_meteo_des_forets) to Adresses.METEO_FORETS),
        stringResource(R.string.feux_sources), ouvrir,
    )
    val changements = annonces.filter { it.source == source.id }.sortedByDescending { it.date }
        .mapNotNull { a -> Feux.lire(a)?.let { a to it } }.take(10)
    DerniersChangements(
        changements.map { (a, l) -> Changement(a.id, stringResource(titreFeux(l)), detailChangement(jourCourt(l.debut), a, maintenant)) },
        Icones.Flamme, onAnnonce,
    )
}
