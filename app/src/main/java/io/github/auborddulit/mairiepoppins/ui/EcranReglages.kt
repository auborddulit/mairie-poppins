package io.github.auborddulit.mairiepoppins.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.work.WorkInfo
import androidx.work.WorkManager
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.PiedDeVersion
import io.github.auborddulit.kit.SectionApparence
import io.github.auborddulit.kit.Selecteur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.Langue
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.choisirLangue
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.langueActuelle
import io.github.auborddulit.mairiepoppins.notif.Notifications
import io.github.auborddulit.mairiepoppins.notif.TravailVerification
import io.github.auborddulit.kit.base.R as KitR

/**
 * Réglages (maquettes 07, 31 et 32), dans l'ordre du guide du kit : d'abord ceux de l'appli (Sources,
 * Notifications), puis Apparence, Langue, L'appli, et la version.
 */
@Composable
fun EcranReglages(
    reglages: Reglages, onRetour: () -> Unit, onAPropos: () -> Unit, onSources: () -> Unit, onNouvelleVersion: () -> Unit = {},
    onRevoir: () -> Unit = {},
) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    var langue by remember { mutableStateOf(langueActuelle()) }
    // Relu à chaque retour sur l'écran : la personne a pu les autoriser dans les réglages du téléphone.
    var autorisees by remember { mutableStateOf(Notifications.autorisees(contexte)) }
    LifecycleResumeEffect(Unit) {
        autorisees = Notifications.autorisees(contexte)
        onPauseOrDispose { }
    }
    val memoire by Services.de(contexte).depot.memoire.collectAsState()
    val travaux by remember { WorkManager.getInstance(contexte).getWorkInfosForUniqueWorkFlow(TravailVerification.MAINTENANT) }
        .collectAsState(initial = emptyList())
    val enCours = travaux.any { it.state == WorkInfo.State.RUNNING }
    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_reglages), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            TitreSection(stringResource(R.string.titre_sources))
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneAvecIcone(
                    Icones.pour(Genre.MAIRIE), stringResource(R.string.section_sources),
                    stringResource(R.string.sources_compte, reglages.sourcesSuivies().size, Sources.toutes.count(reglages::notifiee)),
                    onClick = onSources,
                ) {
                    Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 4.dp, end = 8.dp).size(22.dp))
                }
            }
            Aide(stringResource(R.string.sources_reglages_aide), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))

            TitreSection(stringResource(R.string.titre_notifications))
            if (!autorisees) {
                Bandeau(
                    Icones.Alerte, stringResource(R.string.notifications_bloquees), stringResource(R.string.notifications_bloquees_texte),
                    onReessayer = { ouvrirReglagesNotifications(contexte) }, action = stringResource(R.string.autoriser),
                )
                Spacer(Modifier.height(12.dp))
            }
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneAvecIcone(Icones.Horloge, stringResource(R.string.verifie_quatre_fois), stringResource(R.string.verifie_heures)) {
                    if (enCours) {
                        CircularProgressIndicator(Modifier.padding(horizontal = 16.dp).size(24.dp), color = c.accent, strokeWidth = 2.5.dp)
                    } else {
                        TextButton(onClick = { TravailVerification.maintenant(contexte) }) {
                            Text(stringResource(R.string.verifier), style = MaterialTheme.typography.labelLarge, color = c.accent)
                        }
                    }
                }
            }
            val derniere = memoire?.derniereVerification
            val maintenant = remember(derniere) { System.currentTimeMillis() }
            Aide(
                if (derniere == null) stringResource(R.string.verification_jamais) else derniereVerification(derniere, maintenant),
                Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp),
            )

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
                LignesMiseAJour(onNouvelleVersion)
                LigneReglage(stringResource(R.string.depart_revoir), sousTitre = stringResource(R.string.depart_revoir_texte), onClick = onRevoir)
                Separateur()
                LigneReglage(stringResource(KitR.string.kit_a_propos), onClick = onAPropos)
            }
            AideMiseAJour()

            PiedDeVersion(stringResource(R.string.pied_de_version, BuildConfig.VERSION_NAME))
        }
    }
}

/** Une ligne de Réglages avec une icône, un titre, un sous-titre, et à droite [fin] (chevron, bouton). */
@Composable
private fun LigneAvecIcone(
    icone: ImageVector, titre: String, sousTitre: String, onClick: (() -> Unit)? = null, fin: @Composable () -> Unit,
) {
    val c = Kit.couleurs
    val clic = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().then(clic).heightIn(min = 68.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(sousTitre, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
        fin()
    }
}

/** Les réglages des notifications de l'appli, dans ceux du téléphone. */
internal fun ouvrirReglagesNotifications(contexte: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexte.packageName)
    runCatching { contexte.startActivity(intent) }.getOrNull()
}
