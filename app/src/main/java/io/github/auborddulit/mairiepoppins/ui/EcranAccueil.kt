package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.EnTeteAccueil
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.kit.base.R as KitR

/** Accueil (maquettes 01 et 05) : l'en-tête du kit, puis les annonces. À l'étape 1, pas encore d'annonce. */
@Composable
fun EcranAccueil(onReglages: () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteAccueil(
            icone = painterResource(R.drawable.ic_trait),
            debutNom = stringResource(R.string.nom_debut),
            finNom = stringResource(R.string.nom_fin),
            onReglages = onReglages,
            actions = { MenuAccueil() },
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.accueil_vide_titre), style = MaterialTheme.typography.titleLarge,
                color = c.texte, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.accueil_vide_texte), style = MaterialTheme.typography.bodyMedium,
                color = c.texteSecondaire, textAlign = TextAlign.Center,
            )
        }
        Text(
            stringResource(R.string.non_officielle_court), style = MaterialTheme.typography.bodySmall,
            color = c.texteSecondaire, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        )
    }
}

/** Menu ⋮ de l'accueil. Ses deux actions arrivent avec la lecture des annonces (étape 2) : grisées d'ici là. */
@Composable
private fun MenuAccueil() {
    var ouvert by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { ouvert = true }) {
            Icon(KitIcones.PlusDOptions, contentDescription = stringResource(KitR.string.kit_plus_d_options), tint = Kit.couleurs.texte)
        }
        DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_verifier)) }, onClick = {}, enabled = false)
            DropdownMenuItem(text = { Text(stringResource(R.string.menu_tout_lu)) }, onClick = {}, enabled = false)
        }
    }
}
