package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import java.time.LocalDate

/** Les trois parties de l'appli (guide du kit, § 6 : trois parties ou plus, une barre d'onglets en bas). */
enum class Onglet(val icone: () -> ImageVector, val nom: Int) {
    FIL({ Icones.Fil }, R.string.onglet_fil),
    AGENDA({ Icones.Agenda }, R.string.onglet_agenda),
    DOCUMENTS({ Icones.Fichier }, R.string.onglet_documents),
}

/** Changer d'onglet, c'est aussi une visite : celui qu'on quitte est vu, celui qu'on ouvre éteint son point. */
internal fun noterVisite(reglages: Reglages, de: Onglet, vers: Onglet, maintenant: Long) {
    when (de) {
        Onglet.AGENDA -> reglages.quitterAgenda(maintenant)
        Onglet.DOCUMENTS -> reglages.quitterDocuments(maintenant)
        Onglet.FIL -> Unit
    }
    when (vers) {
        Onglet.AGENDA -> reglages.ouvrirAgenda(maintenant)
        Onglet.DOCUMENTS -> reglages.ouvrirDocuments(maintenant)
        Onglet.FIL -> Unit
    }
}

/**
 * L'écran principal : l'onglet choisi, et la barre d'onglets en bas (maquettes 49, 50, 52 et 69).
 * Le nom de l'appli et le menu ⋮ restent sur le premier onglet, le Fil ; la ⚙ est sur les trois (lot 5).
 * Un point sur Agenda ou Documents dit qu'il s'y trouve du nouveau depuis la dernière visite.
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
    onNouvelleVersion: () -> Unit = {},
    modele: AccueilModele = viewModel(),
) {
    // Chaque onglet garde son état (défilement, filtre, recherche) quand on passe à un autre.
    val etats = rememberSaveableStateHolder()
    val etat by modele.etat.collectAsState()
    val suivies = reglages.sourcesSuivies()
    // Jamais de point sur l'onglet qu'on regarde.
    val points = buildSet<Onglet> {
        if (onglet != Onglet.AGENDA && pointAgenda(etat.memoire, suivies, reglages.visiteAgenda, LocalDate.now())) add(Onglet.AGENDA)
        if (onglet != Onglet.DOCUMENTS && pointDocuments(etat.memoire, suivies, reglages.visiteDocuments)) add(Onglet.DOCUMENTS)
    }
    Column(Modifier.fillMaxSize().background(Kit.couleurs.fond)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Fondu(onglet.name) {
                etats.SaveableStateProvider(onglet.name) {
                    when (onglet) {
                        Onglet.FIL -> EcranAccueil(
                            reglages, onReglages = onReglages, onAnnonce = onAnnonce, onSources = onSources, onSource = onSource,
                            onNouvelleVersion = onNouvelleVersion,
                        )
                        Onglet.AGENDA -> EcranAgenda(reglages, onReglages = onReglages, onAnnonce = onAnnonce, onPasses = onPasses)
                        Onglet.DOCUMENTS -> EcranDocumentsSuivis(reglages, onReglages = onReglages)
                    }
                }
            }
        }
        BarreOnglets(onglet, points, onOnglet)
    }
}

@Composable
private fun BarreOnglets(choisi: Onglet, points: Set<Onglet>, onOnglet: (Onglet) -> Unit) {
    val c = Kit.couleurs
    val duNouveau = stringResource(R.string.onglet_du_nouveau)
    NavigationBar(containerColor = c.carte, contentColor = c.texte) {
        Onglet.entries.forEach { o ->
            val actif = o == choisi
            val point = o in points
            NavigationBarItem(
                selected = actif,
                onClick = { onOnglet(o) },
                // Le point d'accent, sans chiffre ; le lecteur d'écran dit « du nouveau » après le nom de l'onglet.
                modifier = if (point) Modifier.semantics { stateDescription = duNouveau } else Modifier,
                icon = {
                    BadgedBox(badge = { if (point) Badge(containerColor = c.accent) }) { Icon(o.icone(), contentDescription = null) }
                },
                label = { Text(stringResource(o.nom), fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = c.texteAccentDoux, selectedTextColor = c.texte, indicatorColor = c.accentDoux,
                    unselectedIconColor = c.texte, unselectedTextColor = c.texte,
                ),
            )
        }
    }
}
