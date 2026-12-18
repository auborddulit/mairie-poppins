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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import java.text.Collator

/**
 * Sources (maquette 34) : toutes les sources, rangées par genre (Alertes, Intercommunalité, puis Mairies,
 * les plus nombreuses, en dernier). Chaque ligne ouvre l'écran de la source ; la cloche se touche à part.
 */
@Composable
fun EcranSources(reglages: Reglages, onRetour: () -> Unit, onSource: (String) -> Unit) {
    val c = Kit.couleurs
    val res = LocalResources.current
    val ordre = Collator.getInstance(langue())
    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(R.string.titre_sources), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Aide(stringResource(R.string.sources_aide), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
            Aide(stringResource(R.string.sources_aide_toucher), Modifier.padding(horizontal = 10.dp))
            Genre.entries.forEach { genre ->
                val liste = Sources.TOUTES.filter { it.genre == genre }
                    .map { it to res.getString(if (genre == Genre.MAIRIE) it.nomCourt else it.nom) }
                    .sortedWith(compareBy(ordre) { it.second })
                if (liste.isEmpty()) return@forEach
                TitreSection(stringResource(titreGroupe(genre)))
                Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                    liste.forEachIndexed { i, (s, nom) ->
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

private fun titreGroupe(genre: Genre): Int = when (genre) {
    Genre.ALERTE -> R.string.groupe_alertes
    Genre.INTERCOMMUNALITE -> R.string.groupe_intercommunalite
    Genre.MAIRIE -> R.string.groupe_mairies
}

/** Une source : son icône, son nom, « Sur l'accueil » ou non ; la ligne ouvre son écran, la cloche se touche à part. */
@Composable
private fun LigneSource(source: Source, nom: String, suivie: Boolean, cloche: Boolean, onCloche: (Boolean) -> Unit, onClick: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp)
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.pour(source.genre), contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nom, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(
                stringResource(if (suivie) R.string.sur_accueil else R.string.pas_sur_accueil),
                style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
            )
        }
        BoutonCloche(cloche, onCloche, stringResource(R.string.me_prevenir_source, stringResource(source.nom)))
    }
}
