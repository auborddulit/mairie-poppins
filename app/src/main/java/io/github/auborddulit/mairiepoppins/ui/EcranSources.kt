package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

/** Un groupe de l'écran Sources : son titre et ses sources, avec le nom à montrer. */
private class Groupe(val titre: String, val lignes: List<Pair<Source, String>>)

/**
 * Sources (maquettes 60 à 62) : une recherche, puis les alertes, l'intercommunalité, le territoire, « Tes communes »
 * (suivies ou à cloche) et les autres communes, les plus nombreuses, en dernier. Chaque ligne ouvre l'écran de la
 * source ; la cloche se touche à part. Pendant une recherche, les sources trouvées sont rangées par genre.
 */
@Composable
fun EcranSources(reglages: Reglages, onRetour: () -> Unit, onSource: (String) -> Unit) {
    val c = Kit.couleurs
    var recherche by rememberSaveable { mutableStateOf("") }
    // En ouvrant l'écran : le catalogue, s'il n'a jamais été lu ou date de plus d'une semaine (la liste se met à jour seule).
    val catalogue = Services.de(LocalContext.current).catalogue
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { runCatching { catalogue.mettreAJour() } } }
    val ordre = Collator.getInstance(langue())
    val noms = Sources.toutes.map { it to (if (it.genre == Genre.MAIRIE) it.nomCourt else it.nom).texte() }
    fun duGenre(genre: Genre, liste: List<Pair<Source, String>> = noms) =
        liste.filter { it.first.genre == genre }.let { l -> if (genre == Genre.ALERTE) l else l.sortedWith(compareBy(ordre) { it.second }) }

    val cherche = recherche.isNotBlank()
    val trouves = if (cherche) noms.filter { (s, nom) -> nomTrouve(nom, recherche) || nomTrouve(s.nom.texte(), recherche) } else noms
    val groupes = buildList {
        add(Groupe(stringResource(R.string.groupe_alertes), duGenre(Genre.ALERTE, trouves)))
        add(Groupe(stringResource(R.string.groupe_intercommunalite), duGenre(Genre.INTERCOMMUNALITE, trouves)))
        add(Groupe(stringResource(R.string.groupe_territoire), duGenre(Genre.TERRITOIRE, trouves)))
        val mairies = duGenre(Genre.MAIRIE, trouves)
        if (cherche) {
            add(Groupe(stringResource(R.string.groupe_mairies), mairies))
        } else {
            val (tiennes, autres) = mairies.partition { reglages.suivie(it.first) || reglages.cloche(it.first) }
            add(Groupe(stringResource(R.string.groupe_tes_communes), tiennes))
            val titre = if (tiennes.isEmpty()) stringResource(R.string.groupe_mairies) else stringResource(R.string.groupe_autres_communes, autres.size)
            add(Groupe(titre, autres))
        }
    }.filter { it.lignes.isNotEmpty() }

    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(R.string.titre_sources), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            ChampRecherche(recherche, stringResource(R.string.sources_chercher), Modifier.padding(top = 8.dp)) { recherche = it }
            Column(Modifier.padding(horizontal = 16.dp)) {
                if (cherche && trouves.isNotEmpty()) {
                    Text(
                        pluralStringResource(R.plurals.sources_resultats, trouves.size, trouves.size),
                        style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                        modifier = Modifier.padding(start = 10.dp, top = 16.dp),
                    )
                }
                if (cherche && trouves.isEmpty()) AucuneSource(recherche)
                groupes.forEach { g ->
                    TitreSection(g.titre)
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        g.lignes.forEachIndexed { i, (s, nom) ->
                            if (i > 0) Separateur()
                            LigneSource(
                                s, nom, reglages.suivie(s), reglages.cloche(s), { reglages.changerCloche(s, it) },
                                onClick = { onSource(s.id) },
                            )
                        }
                    }
                }
                Spacer(Modifier.padding(bottom = 16.dp))
            }
        }
    }
}

/** La recherche ne trouve rien (comme la maquette 56 de l'onglet Documents). */
@Composable
private fun AucuneSource(recherche: String) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Loupe, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.sources_aucune, recherche.trim()), style = MaterialTheme.typography.titleMedium,
            color = c.texte, textAlign = TextAlign.Center,
        )
    }
}

/** Une source : son icône, son nom (sur deux lignes s'il est long), « Sur l'accueil » ou non ; la cloche se touche à part. */
@Composable
private fun LigneSource(source: Source, nom: String, suivie: Boolean, cloche: Boolean, onCloche: (Boolean) -> Unit, onClick: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp)
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.pour(source), contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nom, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(
                stringResource(if (suivie) R.string.sur_accueil else R.string.pas_sur_accueil),
                style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
            )
        }
        BoutonCloche(cloche, onCloche, stringResource(R.string.me_prevenir_source, source.nom.texte()))
    }
}
