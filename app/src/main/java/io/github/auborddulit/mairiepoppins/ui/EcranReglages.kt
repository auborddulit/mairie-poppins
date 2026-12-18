package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.Langue
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.choisirLangue
import io.github.auborddulit.mairiepoppins.langueActuelle
import io.github.auborddulit.kit.base.R as KitR

/**
 * Réglages (maquette 07), dans l'ordre du guide du kit : Apparence, Langue, L'appli, puis la version.
 * « Sources suivies » et « Notifications » arriveront avant Apparence (étapes 4 et 5).
 */
@Composable
fun EcranReglages(reglages: Reglages, onRetour: () -> Unit, onAPropos: () -> Unit) {
    val c = Kit.couleurs
    var langue by remember { mutableStateOf(langueActuelle()) }
    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_reglages), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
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
