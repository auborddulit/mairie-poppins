package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Rubriques

/**
 * Le champ de recherche arrondi (maquettes 54, 57, 60), fait dans l'appli : le kit n'en a pas.
 * Il sert à l'onglet Documents, à « Ta commune ? » et à l'écran Sources.
 */
@Composable
internal fun ChampRecherche(texte: String, aide: String, modifier: Modifier = Modifier, onTexte: (String) -> Unit) {
    val c = Kit.couleurs
    val focus = LocalFocusManager.current
    TextField(
        value = texte, onValueChange = onTexte, singleLine = true,
        placeholder = { Text(aide, color = c.texteSecondaire) },
        leadingIcon = { Icon(Loupe, contentDescription = null, tint = c.texteSecondaire) },
        trailingIcon = if (texte.isEmpty()) null else {
            { IconButton(onClick = { onTexte("") }) { Icon(Effacer, contentDescription = stringResource(R.string.documents_effacer), tint = c.texteSecondaire) } }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        shape = RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.carte, unfocusedContainerColor = c.carte,
            focusedIndicatorColor = c.carte, unfocusedIndicatorColor = c.carte,
            focusedTextColor = c.texte, unfocusedTextColor = c.texte, cursorColor = c.accent,
        ),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

/**
 * Un nom trouvé par la recherche : chaque mot cherché commence un mot du nom, sans accents ni majuscules
 * (« masos » trouve « Los Masos », « villefranche conf » trouve « Villefranche-de-Conflent »).
 */
fun nomTrouve(nom: String, recherche: String): Boolean {
    val cherches = mots(recherche)
    if (cherches.isEmpty()) return true
    val duNom = mots(nom)
    return cherches.all { m -> duNom.any { it.startsWith(m) } }
}

private fun mots(texte: String): List<String> = Rubriques.simplifier(texte).split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotEmpty() }

internal val Loupe: ImageVector by lazy { Icones.trait("Loupe", "M4.5 10.5a6 6 0 1 0 12 0a6 6 0 1 0-12 0z", "M15 15l5 5") }
internal val Effacer: ImageVector by lazy { Icones.trait("Effacer", "M7 7l10 10M17 7L7 17") }
