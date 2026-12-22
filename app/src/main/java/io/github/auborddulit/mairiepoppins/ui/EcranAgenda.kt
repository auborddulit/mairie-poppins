package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.BoutonRond
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Pastille
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.kit.base.R as KitR
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Agenda
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Evenement
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Periode
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Rubriques
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.sizeIn

/** Le haut d'un onglet (Agenda, Documents) : sous la barre d'état, sans le bas, que la barre d'onglets prend. */
internal fun Modifier.hautDOnglet(): Modifier = statusBarsPadding().displayCutoutPadding()

/**
 * Le haut des onglets Agenda et Documents : le titre, la ⚙ à droite (lot 5 : les Réglages s'atteignent des trois
 * onglets), puis une phrase qui dit ce que l'onglet montre. Le nom de l'appli et le menu ⋮ restent sur le Fil.
 */
@Composable
internal fun TitreOnglet(titre: String, intro: String?, onReglages: () -> Unit) {
    val c = Kit.couleurs
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titre, style = MaterialTheme.typography.headlineSmall, color = c.texte, modifier = Modifier.weight(1f).semantics { heading() })
        BoutonRond(KitIcones.Reglages, stringResource(KitR.string.kit_reglages), onReglages)
    }
    if (intro != null) {
        Text(intro, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp))
    }
}

/** Sans réseau au moment d'actualiser (Agenda et Documents) : le même bandeau que sur le Fil, avec « Réessayer ». */
@Composable
internal fun BandeauHorsLigne(etat: EtatAccueil, onReessayer: () -> Unit) {
    if (!etat.horsLigne) return
    val maintenant = remember(etat.memoire) { System.currentTimeMillis() }
    Spacer(Modifier.height(12.dp))
    Bandeau(
        Icones.HorsLigne, stringResource(R.string.pas_de_connexion),
        etat.memoire.derniereVerification?.let { annoncesDeLaVerification(it, maintenant) }, onReessayer = onReessayer, annonce = true,
    )
}

/** Les annonces des sources suivies (hors alertes) : celles où l'agenda et les documents se lisent. */
internal fun annoncesSuivies(memoire: Memoire, suivies: List<Source>): List<Annonce> {
    val ids = suivies.filter { it.genre != Genre.ALERTE }.map { it.id }.toSet()
    return memoire.annonces.filter { it.source in ids }
}

/** Onglet Agenda (maquettes 50 et 52) : les événements à venir des sources suivies, par semaine. Tirer vers le bas actualise. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranAgenda(reglages: Reglages, onReglages: () -> Unit, onAnnonce: (String) -> Unit, onPasses: () -> Unit, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val aujourdhui = remember(etat.memoire) { LocalDate.now() }
    val suivies = reglages.sourcesSuivies()
    val aVenir = Agenda.aVenir(annoncesSuivies(etat.memoire, suivies), aujourdhui)
    // La puce « Commune » (maquette 79) : seulement les communes qui ont un événement à venir, et s'il y en a plusieurs.
    var commune by rememberSaveable { mutableStateOf<String?>(null) }
    var listeOuverte by rememberSaveable { mutableStateOf(false) }
    val proposees = communesAyant(suivies, aVenir.map { it.annonce.source })
    val choisie = communeChoisie(commune, proposees)
    val groupes = Agenda.parPeriode(aVenir.filter { choisie == null || it.annonce.source == choisie.id }, aujourdhui)
    if (listeOuverte) {
        ListeCommunes(proposees, choisie, onChoisir = { commune = it?.id; listeOuverte = false }, onFermer = { listeOuverte = false })
    }
    Column(Modifier.fillMaxSize().hautDOnglet()) {
        TitreOnglet(stringResource(R.string.onglet_agenda), stringResource(R.string.agenda_intro), onReglages)
        if (proposees.size > 1) PuceCommune(choisie, Modifier.padding(start = 16.dp, top = 4.dp)) { listeOuverte = true }
        PullToRefreshBox(isRefreshing = etat.enCours, onRefresh = modele::verifier, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                BandeauHorsLigne(etat, modele::verifier)
                if (groupes.isEmpty()) {
                    AgendaVide()
                } else {
                    groupes.forEach { (p, liste) ->
                        TitreSection(stringResource(titrePeriode(p)))
                        ListeEvenements(liste, onAnnonce)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                    LigneMenant(Icones.Horloge, stringResource(R.string.agenda_passes), stringResource(R.string.agenda_passes_detail), onPasses)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** « Événements passés » (maquette 51) : les trois derniers mois, par mois. */
@Composable
fun EcranEvenementsPasses(reglages: Reglages, onRetour: () -> Unit, onAnnonce: (String) -> Unit, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val c = Kit.couleurs
    val aujourdhui = remember(etat.memoire) { LocalDate.now() }
    val passes = Agenda.passes(annoncesSuivies(etat.memoire, reglages.sourcesSuivies()), aujourdhui)
    val l = langue()
    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(stringResource(R.string.agenda_passes_titre), onRetour)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text(
                    stringResource(if (passes.isEmpty()) R.string.agenda_passes_aucun else R.string.agenda_passes_intro),
                    style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, modifier = Modifier.padding(start = 10.dp, top = 8.dp),
                )
                Agenda.parMois(passes).forEach { (mois, liste) ->
                    TitreSection(nomDuMois(mois, aujourdhui, l))
                    ListeEvenements(liste, onAnnonce)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun nomDuMois(mois: YearMonth, aujourdhui: LocalDate, l: java.util.Locale): String {
    val motif = if (mois.year == aujourdhui.year) "LLLL" else "LLLL yyyy"
    return DateTimeFormatter.ofPattern(motif, l).format(mois).replaceFirstChar { it.titlecase(l) }
}

private fun titrePeriode(p: Periode): Int = when (p) {
    Periode.CETTE_SEMAINE -> R.string.agenda_cette_semaine
    Periode.SEMAINE_PROCHAINE -> R.string.agenda_semaine_prochaine
    Periode.PLUS_TARD -> R.string.agenda_plus_tard
}

@Composable
private fun ListeEvenements(liste: List<Evenement>, onAnnonce: (String) -> Unit) {
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        liste.forEachIndexed { i, e ->
            if (i > 0) Separateur()
            LigneEvenement(e) { onAnnonce(e.annonce.id) }
        }
    }
}

/**
 * « Samedi · Fillols », « Samedi 18 h · église, Fillols » quand le flux donne l'heure et le lieu,
 * « jusqu'au 3 janv. · Fillols », avec « · conseil municipal » pour une séance.
 */
@Composable
internal fun detailEvenement(e: Evenement): String {
    val l = langue()
    val source = Sources.parId(e.annonce.source)
    val h = e.heure
    val quand = if (e.fin != e.debut) {
        stringResource(R.string.evenement_jusqua, DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(l, "dMMM"), l).format(e.fin))
    } else {
        val jour = e.debut.dayOfWeek.getDisplayName(TextStyle.FULL, l).replaceFirstChar { it.titlecase(l) }
        if (h != null) stringResource(R.string.evenement_jour_heure, jour, heure(h)) else jour
    }
    val conseil = source != null && Rubriques.annonce(source, e.annonce) == Rubrique.CONSEIL
    return stringResource(if (conseil) R.string.evenement_detail_conseil else R.string.evenement_detail, quand, lieuEvenement(e))
}

/** Où : « église, Fillols » pour une mairie, « Prades » pour l'office de tourisme ; sans lieu, le nom de la commune. */
@Composable
internal fun lieuEvenement(e: Evenement): String {
    val source = Sources.parId(e.annonce.source)
    val commune = source?.nomCourt?.texte().orEmpty()
    val lieu = e.lieu ?: return commune
    return if (Agenda.communeApresLeLieu(lieu, commune, source?.genre == Genre.MAIRIE)) stringResource(R.string.evenement_lieu_commune, lieu, commune) else lieu
}

/** Le pavé d'un événement : le jour, et le mois en abrégé. */
@Composable
internal fun PaveJour(jour: LocalDate) {
    val c = Kit.couleurs
    val l = langue()
    Column(
        // Une taille minimale, pas une taille fixe : avec de grands textes, le pavé grandit au lieu de couper (lot 8).
        Modifier.sizeIn(minWidth = 44.dp, minHeight = 48.dp).clip(RoundedCornerShape(10.dp)).background(c.accentDoux).padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(jour.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.texteAccentDoux)
        Text(DateTimeFormatter.ofPattern("LLL", l).format(jour), style = MaterialTheme.typography.labelSmall, color = c.texteAccentDoux)
    }
}

@Composable
private fun LigneEvenement(e: Evenement, onClick: () -> Unit) {
    val c = Kit.couleurs
    val l = langue()
    val titre = e.annonce.titre.replaceFirstChar { it.titlecase(l) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PaveJour(e.debut)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detailEvenement(e), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
        Spacer(Modifier.width(8.dp))
        // « Nouveau » ne remplace plus le chevron (maquette 86) : toutes les lignes ont l'air de se toucher.
        if (!e.annonce.lue) {
            Pastille(stringResource(R.string.nouveau))
            Spacer(Modifier.width(4.dp))
        }
        Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue)
    }
}

/** Agenda vide (maquette 52). */
@Composable
private fun ColumnScope.AgendaVide() {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icones.Agenda, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.agenda_vide_titre), style = MaterialTheme.typography.titleMedium, color = c.texte, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.agenda_vide_texte), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, textAlign = TextAlign.Center)
    }
}

/** Une ligne de carte avec une icône, un titre, un sous-titre et un chevron. */
@Composable
internal fun LigneMenant(icone: ImageVector, titre: String, sousTitre: String?, onClick: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            if (sousTitre != null) Text(sousTitre, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue)
    }
}
