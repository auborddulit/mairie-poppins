package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.EtatCatalogue
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

/** Les communes de « Ta commune ? » : les mairies connues, par ordre alphabétique, trouvées par [recherche]. */
fun communesProposees(sources: List<Source>, nom: (Source) -> String, recherche: String, locale: Locale = Locale.FRENCH): List<Source> {
    val ordre = Collator.getInstance(locale)
    return sources.filter { it.genre == Genre.MAIRIE && nomTrouve(nom(it), recherche) }.sortedWith(compareBy(ordre, nom))
}

/**
 * « Ta commune ? » (maquettes 57, 58 et 63), au premier lancement seulement : on choisit une commune ou plusieurs ;
 * l'appli suivra leur mairie, la CC et les alertes. « Passer pour l'instant » ne suit que la CC et les alertes.
 * Le catalogue est lu en ligne en ouvrant l'écran ; sans réseau, seules les communes déjà connues sont proposées.
 */
@Composable
fun EcranTaCommune(onChoix: (Set<String>) -> Unit) {
    val c = Kit.couleurs
    val catalogue = Services.de(LocalContext.current).catalogue
    var recherche by rememberSaveable { mutableStateOf("") }
    var choisies by rememberSaveable { mutableStateOf(listOf<String>()) }
    var essai by remember { mutableIntStateOf(0) }
    var injoignable by remember { mutableStateOf(false) }

    LaunchedEffect(essai) {
        if (Sources.catalogueLu && essai == 0) return@LaunchedEffect
        injoignable = false
        withContext(Dispatchers.IO) { runCatching { catalogue.mettreAJour(force = true) } }
        injoignable = catalogue.etat == EtatCatalogue.INJOIGNABLE && !Sources.catalogueLu
    }

    val res = LocalResources.current
    val noms = Sources.toutes.associateWith { it.nomCourt.texte(res) }
    val communes = communesProposees(Sources.toutes, { noms.getValue(it) }, recherche, langue())
    val nomsChoisis = Sources.toutes.filter { it.id in choisies }.map { noms.getValue(it) }

    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texte, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.ta_commune_titre), style = MaterialTheme.typography.headlineSmall, color = c.texte, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.ta_commune_texte), style = MaterialTheme.typography.bodyMedium,
                    color = c.texteSecondaire, textAlign = TextAlign.Center,
                )
            }
            ChampRecherche(recherche, stringResource(R.string.ta_commune_chercher)) { recherche = it }
            Column(Modifier.padding(horizontal = 16.dp)) {
                if (injoignable) {
                    Spacer(Modifier.height(16.dp))
                    Bandeau(
                        Icones.HorsLigne, stringResource(R.string.ta_commune_hors_ligne), stringResource(R.string.ta_commune_hors_ligne_texte),
                        onReessayer = { essai++ },
                    )
                }
                if (recherche.isNotBlank() && communes.isNotEmpty()) {
                    Text(
                        pluralStringResource(R.plurals.communes_nombre, communes.size, communes.size),
                        style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                        modifier = Modifier.padding(start = 10.dp, top = 16.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (communes.isEmpty()) {
                    Text(
                        stringResource(R.string.ta_commune_aucune, recherche.trim()), style = MaterialTheme.typography.bodyMedium,
                        color = c.texteSecondaire, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                } else {
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        communes.forEachIndexed { i, s ->
                            if (i > 0) Separateur()
                            LigneCommune(noms.getValue(s), s.id in choisies) { oui ->
                                choisies = if (oui) choisies + s.id else choisies - s.id
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        // Le bas reste en place pendant qu'on fait défiler les communes.
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (nomsChoisis.size) {
                    0 -> stringResource(R.string.ta_commune_aucune_choisie)
                    1 -> stringResource(R.string.ta_commune_choisie, nomsChoisis.single())
                    else -> stringResource(R.string.ta_commune_choisies, nomsChoisis.joinToString(", "))
                },
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                color = if (nomsChoisis.isEmpty()) c.texteSecondaire else c.texte, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            BoutonPrincipal(
                if (nomsChoisis.size > 1) pluralStringResource(R.plurals.ta_commune_suivre_plusieurs, nomsChoisis.size, nomsChoisis.size) else stringResource(R.string.ta_commune_suivre),
                onClick = { onChoix(choisies.toSet()) }, actif = choisies.isNotEmpty(),
            )
            TextButton(onClick = { onChoix(emptySet()) }, modifier = Modifier.padding(top = 4.dp)) {
                Text(stringResource(R.string.ta_commune_passer), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            Aide(stringResource(R.string.ta_commune_aide), Modifier.padding(bottom = 4.dp))
        }
    }
}

/** Une commune à cocher : son nom (en gras si choisie) et une coche à droite. */
@Composable
private fun LigneCommune(nom: String, choisie: Boolean, onChange: (Boolean) -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().toggleable(value = choisie, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            nom, style = MaterialTheme.typography.bodyLarge, color = c.texte,
            fontWeight = if (choisie) FontWeight.Medium else FontWeight.Normal, modifier = Modifier.weight(1f),
        )
        if (choisie) Icon(Coche, contentDescription = null, tint = c.accent)
    }
}

private val Coche: ImageVector by lazy { Icones.trait("Coche", "M5 12.5l4.5 4.5L19 7.5") }
