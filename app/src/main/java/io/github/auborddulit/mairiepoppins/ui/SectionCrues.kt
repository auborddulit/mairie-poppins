package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.CouleurCrues
import io.github.auborddulit.mairiepoppins.flux.Crues
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.niveau

/** « Vigilance crues jaune sur la Têt » (carte « Alertes en cours » de l'accueil). */
fun titreVigilance(couleur: CouleurCrues): Int = when (couleur) {
    CouleurCrues.VERT -> R.string.crues_bandeau_vert
    CouleurCrues.JAUNE -> R.string.crues_bandeau_jaune
    CouleurCrues.ORANGE -> R.string.crues_bandeau_orange
    CouleurCrues.ROUGE -> R.string.crues_bandeau_rouge
}

/** « Vigilance crues jaune », « Pas de vigilance (vert) » (écran de la source). */
private fun etatVigilance(couleur: CouleurCrues): Int = when (couleur) {
    CouleurCrues.VERT -> R.string.crues_etat_vert
    CouleurCrues.JAUNE -> R.string.crues_etat_jaune
    CouleurCrues.ORANGE -> R.string.crues_etat_orange
    CouleurCrues.ROUGE -> R.string.crues_etat_rouge
}

/**
 * Ce que l'écran des crues montre à la place des infos pratiques et des documents (maquettes 36 et 37), au gabarit
 * commun des alertes : la couleur actuelle (« Inconnu » au lieu du vert sans mise à jour depuis plus de 24 heures) et
 * la hauteur d'eau, la fraîcheur et la mention officielle, « Voir sur Vigicrues » et les sources, les derniers changements.
 */
@Composable
internal fun SectionCrues(
    source: Source, annonces: List<Annonce>, derniereReussite: Long?, maintenant: Long, ouvrir: OuvreurDeLiens, onAnnonce: (String) -> Unit,
) {
    val etat = Crues.etat(annonces, source.id)
    val inconnu = !etat.couleur.enVigilance && sansNouvelles(derniereReussite, maintenant)
    EnCeMoment {
        val depuis = etat.depuis
        if (inconnu) {
            LigneInconnu(Icones.Vague, derniereReussite, maintenant)
        } else {
            LigneEnCeMoment(
                Icones.Vague, etat.couleur.niveau, stringResource(etatVigilance(etat.couleur)),
                when {
                    depuis == null -> stringResource(R.string.crues_aucun_changement)
                    etat.couleur.enVigilance -> stringResource(R.string.crues_depuis, depuisLe(depuis, maintenant))
                    else -> stringResource(R.string.crues_retour_au_vert, depuisLe(depuis, maintenant))
                },
            )
        }
        val h = etat.hauteur
        if (h != null) {
            Separateur()
            val metres = String.format(langue(), "%.2f", h.metres)
            val mesure = h.mesureeLe
            LigneEnCeMoment(
                Icones.Vague, null, stringResource(R.string.crues_hauteur_a, h.station),
                if (mesure == null) stringResource(R.string.crues_metres, metres)
                else stringResource(R.string.crues_metres_quand, metres, depuisLe(mesure, maintenant)),
            )
        }
    }
    Fraicheur(derniereReussite, maintenant, inconnu)
    LiensEtSource(listOf(stringResource(R.string.voir_sur_vigicrues) to source.site), stringResource(R.string.crues_sources), ouvrir)

    val changements = annonces.filter { it.source == source.id && Crues.couleur(it) != null }.sortedByDescending { Crues.depuis(it) }
    DerniersChangements(
        changements.map { a ->
            val couleur = Crues.couleur(a) ?: CouleurCrues.VERT
            Changement(
                a.id,
                stringResource(if (couleur == CouleurCrues.VERT) R.string.crues_retour_vert_titre else etatVigilance(couleur)),
                changementRecu(a, maintenant),
            )
        },
        Icones.Vague, onAnnonce,
    )
}
