package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.CouleurMeteo
import io.github.auborddulit.mairiepoppins.flux.Meteo
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.VigilanceMeteo
import io.github.auborddulit.mairiepoppins.flux.niveau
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
 * Ce que l'écran de la vigilance météo montre à la place des infos pratiques et des documents (maquettes 42, 43 et
 * 64), au gabarit commun des alertes : la vigilance d'aujourd'hui et de demain, phénomène par phénomène (« Inconnu »
 * sans mise à jour depuis plus de 24 heures), la fraîcheur et la mention officielle, « Voir sur Météo-France » et la
 * source, les derniers changements.
 */
@Composable
internal fun SectionMeteo(
    source: Source, annonces: List<Annonce>, derniereReussite: Long?, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit,
) {
    val aujourdhui = jourA(maintenant)
    val enCours = Meteo.enCours(annonces, source.id, aujourdhui)
    val inconnu = enCours.isEmpty() && sansNouvelles(derniereReussite, maintenant)
    EnCeMoment {
        if (inconnu) {
            LigneInconnu(Icones.Nuage, derniereReussite, maintenant)
        } else if (enCours.isEmpty()) {
            LigneEnCeMoment(Icones.Nuage, null, stringResource(R.string.meteo_rien), stringResource(R.string.meteo_rien_detail))
        } else {
            enCours.forEachIndexed { i, v ->
                if (i > 0) Separateur()
                LigneEnCeMoment(Icones.Nuage, v.couleur.niveau, titreMeteo(v), detailMeteo(v, aujourdhui))
            }
        }
    }
    Fraicheur(derniereReussite, maintenant, inconnu)
    LiensEtSource(listOf(stringResource(R.string.voir_sur_meteo_france) to source.site), stringResource(R.string.meteo_sources), ouvrir)
    val changements = annonces.filter { it.source == source.id }.sortedByDescending { it.date }
        .mapNotNull { a -> Meteo.lire(a)?.let { a to it } }.take(10)
    DerniersChangements(
        changements.map { (a, v) -> Changement(a.id, titreMeteo(v), detailChangement(jourCourt(v.jour), a, maintenant)) },
        Icones.Nuage, onAnnonce,
    )
}
