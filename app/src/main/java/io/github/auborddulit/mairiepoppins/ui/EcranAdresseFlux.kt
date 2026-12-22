package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Sources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn

/**
 * « Adresse du flux » d'une source (maquettes 24 à 26) : on écrit une adresse, l'appli la teste,
 * et ne l'enregistre que si c'est un flux RSS ou Atom. « Rétablir l'adresse d'origine » revient à celle du cahier.
 */
@Composable
fun EcranAdresseFlux(id: String, reglages: Reglages, onRetour: () -> Unit) {
    val source = Sources.parId(id) ?: return
    val origine = source.adresseFlux ?: return
    val appli = LocalContext.current.applicationContext as Application
    val modele: AdresseFluxModele = viewModel(key = "adresse:$id") { AdresseFluxModele(appli, id) }
    val etat by modele.etat.collectAsState()
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val focus = LocalFocusManager.current
    var saisie by rememberSaveable { mutableStateOf(reglages.adresseFlux(source) ?: origine) }
    val res = LocalResources.current
    val texteRetablie = stringResource(R.string.adresse_retablie)

    LaunchedEffect(modele) {
        modele.evenements.collect { e ->
            when (e) {
                is EvenementAdresse.Enregistree -> {
                    saisie = e.adresse
                    bandeau.showSnackbar(res.getQuantityString(R.plurals.adresse_enregistree, e.annonces, e.annonces))
                }
                EvenementAdresse.Retablie -> {
                    saisie = origine
                    bandeau.showSnackbar(texteRetablie)
                }
            }
        }
    }

    fun tester() {
        focus.clearFocus()
        modele.tester(saisie)
    }

    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(stringResource(R.string.adresse_flux), onRetour)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text(
                    source.nom.texte(), style = MaterialTheme.typography.labelLarge, color = c.texteSecondaire,
                    modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                )
                OutlinedTextField(
                    value = saisie, onValueChange = { saisie = it; modele.oublierEchec() },
                    label = { Text(stringResource(R.string.adresse_flux)) },
                    enabled = etat != EtatTest.EN_COURS,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onDone = { tester() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = c.texte, unfocusedTextColor = c.texte, disabledTextColor = c.texteSecondaire,
                        focusedBorderColor = c.accent, unfocusedBorderColor = c.texteAttenue, disabledBorderColor = c.separateur,
                        focusedLabelColor = c.accent, unfocusedLabelColor = c.texteSecondaire, disabledLabelColor = c.texteSecondaire,
                        cursorColor = c.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Aide(stringResource(R.string.adresse_flux_aide), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 16.dp))
                Echec(etat)
                if (etat == EtatTest.EN_COURS) {
                    TestEnCours()
                } else {
                    BoutonPrincipal(stringResource(R.string.enregistrer_tester), ::tester)
                }
                Spacer(Modifier.height(12.dp))
                BoutonSecondaire(stringResource(R.string.retablir_origine), { focus.clearFocus(); modele.retablir() })
                Aide(stringResource(R.string.adresse_origine, origine), Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp))
                Spacer(Modifier.height(24.dp))
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Le bandeau qui dit pourquoi l'adresse n'a pas été enregistrée (maquette 25). */
@Composable
private fun Echec(etat: EtatTest) {
    val (icone, titre, texte) = when (etat) {
        EtatTest.PAS_UN_FLUX -> Triple(Icones.Alerte, R.string.pas_un_flux_titre, R.string.pas_un_flux_texte)
        EtatTest.ADRESSE_INCORRECTE -> Triple(Icones.Alerte, R.string.adresse_incorrecte_titre, R.string.adresse_incorrecte_texte)
        EtatTest.SITE_MUET -> Triple(Icones.Alerte, R.string.adresse_muette_titre, R.string.adresse_muette_texte)
        EtatTest.HORS_LIGNE -> Triple(Icones.HorsLigne, R.string.pas_de_connexion, R.string.adresse_hors_ligne_texte)
        EtatTest.REPOS, EtatTest.EN_COURS -> return
    }
    Bandeau(icone, stringResource(titre), stringResource(texte), onReessayer = null)
    Spacer(Modifier.height(12.dp))
}

/** À la place du bouton pendant le test : la même forme, avec la roue qui tourne. */
@Composable
private fun TestEnCours() {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(c.accent)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(18.dp), color = c.surAccent, trackColor = c.accent, strokeWidth = 2.5.dp)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.test_en_cours), style = MaterialTheme.typography.labelLarge, color = c.surAccent)
    }
}
