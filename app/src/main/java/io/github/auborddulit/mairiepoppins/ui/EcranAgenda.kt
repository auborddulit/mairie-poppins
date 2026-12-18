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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Pastille
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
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

/** Le haut d'un onglet (Agenda, Documents) : sous la barre d'état, sans le bas, que la barre d'onglets prend. */
internal fun Modifier.hautDOnglet(): Modifier = statusBarsPadding().displayCutoutPadding()

/** Le titre d'un onglet (le nom de l'appli et la ⚙ restent sur le Fil), puis une phrase qui dit ce qu'il montre. */
@Composable
internal fun TitreOnglet(titre: String, intro: String) {
    val c = Kit.couleurs
    Text(
        titre, style = MaterialTheme.typography.headlineSmall, color = c.texte,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp).semantics { heading() },
    )
    Text(intro, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp))
}

/** Les annonces des sources suivies (hors alertes) : celles où l'agenda et les documents se lisent. */
internal fun annoncesSuivies(memoire: Memoire, suivies: List<Source>): List<Annonce> {
    val ids = suivies.filter { it.genre != Genre.ALERTE }.map { it.id }.toSet()
    return memoire.annonces.filter { it.source in ids }
}

/** Onglet Agenda (maquettes 50 et 52) : les événements à venir des sources suivies, par semaine. */
@Composable
fun EcranAgenda(reglages: Reglages, onAnnonce: (String) -> Unit, onPasses: () -> Unit, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val aujourdhui = remember(etat.memoire) { LocalDate.now() }
    val annonces = annoncesSuivies(etat.memoire, reglages.sourcesSuivies())
    val groupes = Agenda.parPeriode(Agenda.aVenir(annonces, aujourdhui), aujourdhui)
    Column(Modifier.fillMaxSize().hautDOnglet()) {
        TitreOnglet(stringResource(R.string.onglet_agenda), stringResource(R.string.agenda_intro))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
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

/** « Samedi · Fillols », « jusqu'au 3 janv. · Fillols », avec « · conseil municipal » pour une séance. */
@Composable
internal fun detailEvenement(e: Evenement): String {
    val l = langue()
    val source = Sources.parId(e.annonce.source)
    val quand = if (e.fin != e.debut) {
        stringResource(R.string.evenement_jusqua, DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(l, "dMMM"), l).format(e.fin))
    } else {
        e.debut.dayOfWeek.getDisplayName(TextStyle.FULL, l).replaceFirstChar { it.titlecase(l) }
    }
    val nom = source?.let { stringResource(it.nomCourt) }.orEmpty()
    val conseil = source != null && Rubriques.annonce(source, e.annonce) == Rubrique.CONSEIL
    return stringResource(if (conseil) R.string.evenement_detail_conseil else R.string.evenement_detail, quand, nom)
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
        Column(
            Modifier.size(width = 44.dp, height = 48.dp).clip(RoundedCornerShape(10.dp)).background(c.accentDoux),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text(e.debut.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = c.texteAccentDoux)
            Text(DateTimeFormatter.ofPattern("LLL", l).format(e.debut), style = MaterialTheme.typography.labelSmall, color = c.texteAccentDoux)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detailEvenement(e), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
        Spacer(Modifier.width(8.dp))
        if (!e.annonce.lue) Pastille(stringResource(R.string.nouveau))
        else Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue)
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

/** « Aussi cette semaine » en bas du Fil (maquette 49) : les événements de la semaine et les nouveaux documents. */
data class Aussi(val evenements: List<Evenement>, val documents: List<DocumentDe>)

/** Null s'il n'y a rien à dire. Un document est nouveau s'il est arrivé ces 7 derniers jours (flux déjà lu avant). */
fun aussiCetteSemaine(memoire: Memoire, suivies: List<Source>, maintenant: Long): Aussi? {
    val aujourdhui = java.time.Instant.ofEpochMilli(maintenant).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val evenements = Agenda.aVenir(annoncesSuivies(memoire, suivies), aujourdhui).filter { Agenda.periode(it, aujourdhui) == Periode.CETTE_SEMAINE }
    val documents = documentsSuivis(memoire, suivies).filter { d -> d.document.nouveauLe?.let { maintenant - it < SEPT_JOURS } == true }
        .sortedByDescending { it.document.nouveauLe }
    return if (evenements.isEmpty() && documents.isEmpty()) null else Aussi(evenements, documents)
}

private const val SEPT_JOURS = 7L * 24 * 3600 * 1000

@Composable
internal fun AussiCetteSemaine(aussi: Aussi, onAgenda: () -> Unit, onDocuments: () -> Unit) {
    val l = langue()
    Column {
        TitreSection(stringResource(R.string.aussi_cette_semaine), Modifier.padding(top = 0.dp))
        Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
            aussi.evenements.firstOrNull()?.let { e ->
                val n = aussi.evenements.size
                val jour = e.debut.dayOfWeek.getDisplayName(TextStyle.FULL, l)
                LigneMenant(
                    Icones.Agenda, androidx.compose.ui.res.pluralStringResource(R.plurals.aussi_evenements, n, n),
                    stringResource(R.string.aussi_evenement_detail, e.annonce.titre.replaceFirstChar { it.titlecase(l) }, jour), onAgenda,
                )
            }
            aussi.documents.firstOrNull()?.let { d ->
                if (aussi.evenements.isNotEmpty()) Separateur()
                val n = aussi.documents.size
                LigneMenant(Icones.Fichier, androidx.compose.ui.res.pluralStringResource(R.plurals.aussi_documents, n, n), d.document.titre, onDocuments)
            }
        }
    }
}
