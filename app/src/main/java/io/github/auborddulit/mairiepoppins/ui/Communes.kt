package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import java.text.Collator
import java.util.Locale

/**
 * Tenir à 20 communes (lot 7 de `docs/analyse-experience.md`) : une seule puce « Commune », qui ouvre la liste de ce
 * qu'on suit, à la place d'une puce par commune.
 */

/** Jusqu'à ce nombre de communes suivies, le Fil garde une puce par commune ; au-delà, la puce « Commune ». */
internal const val PUCES_DU_FIL = 4

/** Le Fil passe à la puce « Commune » : trop de communes suivies (hors alertes) pour une rangée de puces. */
internal fun puceCommuneAuFil(suivies: List<Source>): Boolean = suivies.count { it.genre != Genre.ALERTE } > PUCES_DU_FIL

/**
 * Les communes à proposer dans un onglet : parmi celles qu'on suit (hors alertes), celles qui y ont quelque chose
 * ([ayant] : leurs identifiants), pour qu'aucun choix ne mène à un écran vide. Dans l'ordre de [suivies].
 */
internal fun communesAyant(suivies: List<Source>, ayant: Collection<String>): List<Source> {
    val ids = ayant.toSet()
    return suivies.filter { it.genre != Genre.ALERTE && it.id in ids }
}

/** Le choix gardé ne vaut que s'il est encore proposé (on a pu ne plus suivre la commune, ou elle n'a plus rien). */
internal fun communeChoisie(choix: String?, proposees: List<Source>): Source? = proposees.firstOrNull { it.id == choix }

/** Par ordre alphabétique, sans tenir compte des accents ni des majuscules (« Évol » avant « Fillols »). */
internal fun <T> parNom(liste: List<T>, langue: Locale, nom: (T) -> String): List<T> {
    val ordre = Collator.getInstance(langue).apply { strength = Collator.PRIMARY }
    return liste.sortedWith { a, b -> ordre.compare(nom(a), nom(b)) }
}

/**
 * La puce « Commune » (maquettes 76 à 81) : sans choix, elle dit « Commune » ; avec, le nom de la commune, allumée.
 * Un toucher ouvre la liste ([ListeCommunes]).
 */
@Composable
internal fun PuceCommune(choisie: Source?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Kit.couleurs
    val description = stringResource(R.string.filtrer_commune)
    FilterChip(
        selected = choisie != null,
        onClick = onClick,
        label = {
            Text(
                choisie?.nomCourt?.texte() ?: stringResource(R.string.puce_commune),
                style = MaterialTheme.typography.bodyMedium, fontWeight = if (choisie != null) FontWeight.Medium else FontWeight.Normal, maxLines = 1,
            )
        },
        leadingIcon = { Icon(choisie?.let { Icones.pour(it) } ?: Icones.Mairie, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = { Icon(Icones.Bas, contentDescription = null, modifier = Modifier.size(18.dp)) },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.fond, labelColor = c.texte, iconColor = c.texte,
            selectedContainerColor = c.accentDoux, selectedLabelColor = c.texteAccentDoux,
            selectedLeadingIconColor = c.texteAccentDoux, selectedTrailingIconColor = c.texteAccentDoux,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = choisie != null,
            borderColor = c.texteAttenue, selectedBorderColor = c.accentDoux, borderWidth = 1.dp, selectedBorderWidth = 0.dp,
        ),
        modifier = modifier.semantics { contentDescription = description },
    )
}

/**
 * La liste que la puce ouvre (maquette 77) : « Toutes les communes », puis les communes par ordre alphabétique.
 * [onAjouter] (le Fil seulement) : « Ajouter une commune », en dernière ligne, à la place de la puce « + Commune ».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListeCommunes(
    communes: List<Source>, choisie: Source?, onChoisir: (Source?) -> Unit, onFermer: () -> Unit, onAjouter: (() -> Unit)? = null,
) {
    val c = Kit.couleurs
    val noms = communes.associate { it.id to it.nomCourt.texte() }
    val rangees = parNom(communes, langue()) { noms[it.id].orEmpty() }
    ModalBottomSheet(onDismissRequest = onFermer, containerColor = c.carte, contentColor = c.texte) {
        Text(
            stringResource(R.string.voir_seulement), style = MaterialTheme.typography.titleMedium, color = c.texte,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding()) {
            item { LigneDeChoix(null, stringResource(R.string.toutes_les_communes), choisie == null) { onChoisir(null) } }
            items(rangees, key = { it.id }) { s ->
                LigneDeChoix(Icones.pour(s), noms[s.id].orEmpty(), choisie?.id == s.id) { onChoisir(s) }
            }
            if (onAjouter != null) {
                item {
                    Column {
                        Separateur()
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAjouter).heightIn(min = 56.dp).padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(KitIcones.Ajouter, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(stringResource(R.string.ajouter_une_commune), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LigneDeChoix(icone: ImageVector?, nom: String, choisie: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onClick).heightIn(min = 54.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) Icon(icone, contentDescription = null, tint = c.texte, modifier = Modifier.size(22.dp)) else Spacer(Modifier.width(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(nom, style = MaterialTheme.typography.bodyLarge, fontWeight = if (choisie) FontWeight.Medium else FontWeight.Normal, color = c.texte, modifier = Modifier.weight(1f))
        if (choisie) Icon(KitIcones.Fait, contentDescription = null, tint = c.accent)
    }
}
