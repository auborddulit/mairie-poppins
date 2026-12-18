package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import io.github.auborddulit.mairiepoppins.flux.Libelle

/** Le nom d'une source à l'écran : traduit, ou tel que le donne le catalogue. */
@Composable
fun Libelle.texte(): String = texte(LocalResources.current)
