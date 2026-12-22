package io.github.auborddulit.mairiepoppins.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Pastille
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Pdfs
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** Ce que l'écran doit faire une fois : ouvrir un PDF téléchargé, ou dire que c'est raté. */
sealed interface EvenementPdf {
    data class OuvrirPdf(val fichier: File, val adresse: String) : EvenementPdf
    data object PdfRate : EvenementPdf
}

/** Télécharge un PDF quand on le touche (jamais d'avance), puis demande à l'écran de l'ouvrir. Un seul à la fois. */
class OuvreurPdf(private val portee: CoroutineScope, private val pdfs: Pdfs) {
    private val _enCours = MutableStateFlow<String?>(null)

    /** Adresse du PDF en cours de téléchargement. */
    val enCours: StateFlow<String?> = _enCours
    private val _evenements = Channel<EvenementPdf>(Channel.BUFFERED)
    val evenements: Flow<EvenementPdf> = _evenements.receiveAsFlow()

    /** Les PDF déjà sur le téléphone (une coche au bout de leur ligne) : la même liste pour tous les écrans. */
    val gardes: StateFlow<Set<String>> = pdfs.gardes

    init {
        portee.launch { withContext(Dispatchers.IO) { runCatching { pdfs.relire() } } }
    }

    fun estGarde(adresse: String, gardes: Set<String>): Boolean = pdfs.estGarde(adresse, gardes)

    fun ouvrir(adresse: String) {
        if (_enCours.value != null) return
        _enCours.value = adresse
        portee.launch {
            val f = withContext(Dispatchers.IO) { runCatching { pdfs.telecharger(adresse) }.getOrNull() }
            _enCours.value = null
            _evenements.send(if (f != null) EvenementPdf.OuvrirPdf(f, adresse) else EvenementPdf.PdfRate)
        }
    }
}

/**
 * Ouvre dans le lecteur du téléphone les PDF que [ouvreur] a téléchargés ; s'il n'y a pas de lecteur,
 * propose le navigateur (maquette 21) ; si le téléchargement a raté, le dit dans [bandeau].
 */
@Composable
fun SuiviPdf(ouvreur: OuvreurPdf, bandeau: SnackbarHostState, onNavigateur: (String) -> Unit) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    var sansLecteur by rememberSaveable { mutableStateOf<String?>(null) }
    val textePdfRate = stringResource(R.string.pdf_rate)
    LaunchedEffect(ouvreur) {
        ouvreur.evenements.collect { e ->
            when (e) {
                is EvenementPdf.OuvrirPdf -> if (!ouvrirPdf(contexte, e.fichier)) sansLecteur = e.adresse
                EvenementPdf.PdfRate -> bandeau.showSnackbar(textePdfRate)
            }
        }
    }
    sansLecteur?.let { adresse ->
        AlertDialog(
            onDismissRequest = { sansLecteur = null },
            containerColor = if (c.sombre) c.carte else c.fond,
            title = { Text(stringResource(R.string.pas_de_lecteur_pdf_titre), color = c.texte) },
            text = { Text(stringResource(R.string.pas_de_lecteur_pdf_texte), color = c.texteSecondaire) },
            confirmButton = {
                TextButton(onClick = { sansLecteur = null; onNavigateur(adresse) }) {
                    Text(stringResource(R.string.ouvrir_navigateur), color = c.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { sansLecteur = null }) { Text(stringResource(R.string.fermer), color = c.accent) }
            },
        )
    }
}

/**
 * Une ligne de PDF dans une carte : l'icône, le titre, une ligne de détail, puis un chevron (ou la roue qui tourne).
 * [nouveau] : arrivé depuis la visite d'avant de l'onglet Documents, « Nouveau » vient avant le chevron.
 * [garde] : le PDF est déjà sur le téléphone, une coche remplace le chevron (maquette 87).
 */
@Composable
fun LignePdf(
    titre: String, detail: String?, enCours: Boolean, actif: Boolean, nouveau: Boolean = false, garde: Boolean = false, onClick: () -> Unit,
) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().clickable(enabled = actif, onClick = onClick).heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.Fichier, contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, fontSize = 15.5.sp, color = c.texte)
            // « Téléchargement… » est annoncé par le lecteur d'écran dès qu'il apparaît.
            if (enCours) {
                Text(
                    stringResource(R.string.pdf_telechargement), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            } else if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
            }
        }
        if (enCours) {
            CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, trackColor = c.accentDoux, strokeWidth = 2.5.dp)
        } else {
            if (nouveau) {
                Spacer(Modifier.width(8.dp))
                Pastille(stringResource(R.string.nouveau))
                Spacer(Modifier.width(4.dp))
            }
            if (garde) Icon(KitIcones.Fait, contentDescription = stringResource(R.string.pdf_garde), tint = c.accent)
            else Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue)
        }
    }
}

/** Ouvre le PDF dans le lecteur du téléphone ; false s'il n'y en a pas. */
fun ouvrirPdf(contexte: Context, fichier: File): Boolean {
    val uri = FileProvider.getUriForFile(contexte, contexte.packageName + ".fichiers", fichier)
    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        contexte.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
