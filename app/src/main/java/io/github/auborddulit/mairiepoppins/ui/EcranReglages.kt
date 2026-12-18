package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.Langue
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.choisirLangue
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.langueActuelle
import io.github.auborddulit.kit.base.R as KitR

/**
 * Réglages (maquettes 07 et 22), dans l'ordre du guide du kit : d'abord ceux de l'appli (Sources suivies),
 * puis Apparence, Langue, L'appli, et la version. « Notifications » arrivera à l'étape 5.
 */
@Composable
fun EcranReglages(reglages: Reglages, onRetour: () -> Unit, onAPropos: () -> Unit, onSource: (String) -> Unit) {
    val c = Kit.couleurs
    var langue by remember { mutableStateOf(langueActuelle()) }
    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_reglages), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            TitreSection(stringResource(R.string.section_sources))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                Sources.TOUTES.forEachIndexed { i, s ->
                    if (i > 0) Separateur()
                    LigneSource(s, reglages.cloche(s), { reglages.changerCloche(s, it) }, onClick = { onSource(s.id) })
                }
            }
            Aide(stringResource(R.string.sources_aide), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
            Aide(stringResource(R.string.sources_aide_toucher), Modifier.padding(horizontal = 10.dp))

            SectionApparence(
                mode = reglages.theme, onMode = reglages::changerTheme,
                accent = reglages.accent, onAccent = reglages::changerAccent,
            )

            TitreSection(stringResource(KitR.string.kit_section_langue))
            Carte {
                Selecteur(
                    options = Langue.entries.map { it to stringResource(it.nom) },
                    choisi = langue,
                    onChoix = {
                        langue = it
                        choisirLangue(it)
                    },
                )
                Aide(stringResource(R.string.langue_aide))
            }

            TitreSection(stringResource(KitR.string.kit_section_l_appli))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneReglage(stringResource(KitR.string.kit_a_propos), onClick = onAPropos)
            }

            PiedDeVersion(stringResource(R.string.pied_de_version, BuildConfig.VERSION_NAME))
        }
    }
}

/** Une source dans Réglages : son icône, son nom et son site ; la ligne ouvre son écran, la cloche se touche à part. */
@Composable
private fun LigneSource(source: Source, cloche: Boolean, onCloche: (Boolean) -> Unit, onClick: () -> Unit) {
    val c = Kit.couleurs
    val nom = stringResource(source.nom)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 68.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.pour(source.genre), contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(nom, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(site(source.site), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
        BoutonCloche(cloche, onCloche, stringResource(R.string.me_prevenir_source, nom))
    }
}
