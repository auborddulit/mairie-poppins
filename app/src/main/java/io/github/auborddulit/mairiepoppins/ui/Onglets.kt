package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages

/** Les trois parties de l'appli (guide du kit, § 6 : trois parties ou plus, une barre d'onglets en bas). */
enum class Onglet(val icone: () -> ImageVector, val nom: Int) {
    FIL({ Icones.Fil }, R.string.onglet_fil),
    AGENDA({ Icones.Agenda }, R.string.onglet_agenda),
    DOCUMENTS({ Icones.Fichier }, R.string.onglet_documents),
}

/**
 * L'écran principal : l'onglet choisi, et la barre d'onglets en bas (maquettes 49, 50, 52 et 53).
 * L'en-tête avec le nom de l'appli et la ⚙ reste sur le premier onglet, le Fil.
 */
@Composable
fun EcranPrincipal(
    reglages: Reglages,
    onglet: Onglet,
    onOnglet: (Onglet) -> Unit,
    onReglages: () -> Unit,
    onAnnonce: (String) -> Unit,
    onPasses: () -> Unit,
    onSources: () -> Unit = {},
    onSource: (String) -> Unit = {},
) {
    // Chaque onglet garde son état (défilement, filtre, recherche) quand on passe à un autre.
    val etats = rememberSaveableStateHolder()
    Column(Modifier.fillMaxSize().background(Kit.couleurs.fond)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            etats.SaveableStateProvider(onglet.name) {
                when (onglet) {
                    Onglet.FIL -> EcranAccueil(
                        reglages, onReglages = onReglages, onAnnonce = onAnnonce,
                        onAgenda = { onOnglet(Onglet.AGENDA) }, onDocuments = { onOnglet(Onglet.DOCUMENTS) }, onSources = onSources, onSource = onSource,
                    )
                    Onglet.AGENDA -> EcranAgenda(reglages, onAnnonce = onAnnonce, onPasses = onPasses)
                    Onglet.DOCUMENTS -> EcranDocumentsSuivis(reglages)
                }
            }
        }
        BarreOnglets(onglet, onOnglet)
    }
}

@Composable
private fun BarreOnglets(choisi: Onglet, onOnglet: (Onglet) -> Unit) {
    val c = Kit.couleurs
    NavigationBar(containerColor = c.carte, contentColor = c.texte) {
        Onglet.entries.forEach { o ->
            val actif = o == choisi
            NavigationBarItem(
                selected = actif,
                onClick = { onOnglet(o) },
                icon = { Icon(o.icone(), contentDescription = null) },
                label = { Text(stringResource(o.nom), fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = c.texteAccentDoux, selectedTextColor = c.texte, indicatorColor = c.accentDoux,
                    unselectedIconColor = c.texte, unselectedTextColor = c.texte,
                ),
            )
        }
    }
}
