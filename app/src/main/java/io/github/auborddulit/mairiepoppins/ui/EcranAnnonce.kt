package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Paragraphe
import io.github.auborddulit.mairiepoppins.flux.Pdfs
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

/**
 * Écran Annonce (maquettes 02 et 16 à 21) : la source et la date, le titre, l'image, le texte entier,
 * les pièces jointes, et « Voir sur le site d'origine ». Partager envoie le titre et le lien.
 */
@Composable
fun EcranAnnonce(id: String, onRetour: () -> Unit) {
    val appli = LocalContext.current.applicationContext as Application
    val modele: AnnonceModele = viewModel(key = "annonce:$id") { AnnonceModele(appli, id) }
    val etat by modele.etat.collectAsState()
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val liens = LocalUriHandler.current
    val bandeau = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    var pdfSansLecteur by rememberSaveable { mutableStateOf<String?>(null) }
    val texteLienImpossible = stringResource(R.string.lien_impossible)
    val textePdfRate = stringResource(R.string.pdf_rate)

    fun ouvrirLien(adresse: String) {
        try {
            liens.openUri(adresse)
        } catch (_: Exception) {
            portee.launch { bandeau.showSnackbar(texteLienImpossible) }
        }
    }

    LaunchedEffect(modele) {
        modele.evenements.collect { e ->
            when (e) {
                is EvenementAnnonce.OuvrirPdf -> if (!ouvrirPdf(contexte, e.fichier)) pdfSansLecteur = e.adresse
                EvenementAnnonce.PdfRate -> bandeau.showSnackbar(textePdfRate)
            }
        }
    }

    val a = etat.annonce
    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(
                titre = stringResource(R.string.annonce_titre), onRetour = onRetour,
                actions = {
                    if (a != null) {
                        IconButton(onClick = { partager(contexte, a) }) {
                            Icon(Icones.Partager, contentDescription = stringResource(R.string.partager), tint = c.texte)
                        }
                    }
                },
            )
            if (a == null) {
                if (etat.chargee) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.annonce_introuvable), color = c.texteSecondaire, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                return@Column
            }
            val source = Sources.parId(a.source)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Tete(a, source)
                val image = a.image?.let { modele.vignettes.fichier(it) }
                if (image != null) GrandeImage(image)
                Corps(a, source, etat.page, onReessayer = modele::lirePage, onLien = ::ouvrirLien)
                if (a.pdfs.isNotEmpty()) PiecesJointes(a.pdfs, etat.pdfEnCours, modele::ouvrirPdf)
                Spacer(Modifier.height(24.dp))
            }
            if (a.lien.isNotEmpty()) {
                BoutonPrincipal(
                    stringResource(R.string.voir_site_origine), onClick = { ouvrirLien(a.lien) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }

    pdfSansLecteur?.let { adresse ->
        AlertDialog(
            onDismissRequest = { pdfSansLecteur = null },
            containerColor = if (c.sombre) c.carte else c.fond,
            title = { Text(stringResource(R.string.pas_de_lecteur_pdf_titre), color = c.texte) },
            text = { Text(stringResource(R.string.pas_de_lecteur_pdf_texte), color = c.texteSecondaire) },
            confirmButton = {
                TextButton(onClick = { pdfSansLecteur = null; ouvrirLien(adresse) }) {
                    Text(stringResource(R.string.ouvrir_navigateur), color = c.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pdfSansLecteur = null }) { Text(stringResource(R.string.fermer), color = c.accent) }
            },
        )
    }
}

@Composable
private fun Tete(a: Annonce, source: Source?) {
    val c = Kit.couleurs
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (source != null) {
            RondSource(source.genre)
            Spacer(Modifier.width(10.dp))
        }
        Column {
            if (source != null) {
                Text(stringResource(source.nom), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte)
            }
            Text(dateLongue(a.date, System.currentTimeMillis()), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(a.titre, style = MaterialTheme.typography.headlineSmall, fontSize = 22.sp, lineHeight = 29.sp, color = c.texte)
    Spacer(Modifier.height(20.dp))
}

/** L'image de l'annonce, gardée sur le téléphone depuis la vérification ; rien tant qu'elle n'est pas là. */
@Composable
private fun GrandeImage(fichier: File) {
    val image by produceState<ImageBitmap?>(null, fichier.path) {
        value = withContext(Dispatchers.IO) { Vignettes.lireReduite(fichier, 360)?.asImageBitmap() }
    }
    val i = image ?: return
    val rapport = (i.width.toFloat() / i.height.coerceAtLeast(1)).coerceIn(0.75f, 3f)
    Image(
        i, contentDescription = null, contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().aspectRatio(rapport).heightIn(max = 420.dp).clip(RoundedCornerShape(16.dp)),
    )
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun Corps(a: Annonce, source: Source?, page: LecturePageEtat, onReessayer: () -> Unit, onLien: (String) -> Unit) {
    val c = Kit.couleurs
    val site = site(a.lien)
    val paragraphes = a.textePage ?: a.texte.ifEmpty { if (a.extrait.isNotEmpty()) listOf(Paragraphe(a.extrait)) else emptyList() }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        paragraphes.forEach { TexteParagraphe(it, onLien) }
        when (page) {
            LecturePageEtat.EN_COURS -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, trackColor = c.accentDoux, strokeWidth = 2.5.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.lecture_page, site), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
            }
            LecturePageEtat.HORS_LIGNE ->
                Bandeau(Icones.HorsLigne, stringResource(R.string.pas_de_connexion), stringResource(R.string.texte_entier_sur, site), onReessayer)
            LecturePageEtat.SITE_MUET ->
                Bandeau(Icones.Alerte, stringResource(R.string.site_ne_repond_pas), stringResource(R.string.texte_entier_sur, site), onReessayer)
            LecturePageEtat.ILLISIBLE ->
                Bandeau(Icones.Alerte, stringResource(R.string.texte_introuvable_titre), stringResource(R.string.texte_introuvable, site), null)
            LecturePageEtat.INUTILE, LecturePageEtat.LUE -> Unit
        }
        if (source?.fluxFabrique != true && !a.texteComplet && finitCoupe(paragraphes)) {
            Text(stringResource(R.string.suite_sur, site), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
        }
    }
}

/** Un paragraphe, avec ses liens qu'on peut toucher. */
@Composable
private fun TexteParagraphe(p: Paragraphe, onLien: (String) -> Unit) {
    val c = Kit.couleurs
    val style = TextLinkStyles(SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline))
    val texte: AnnotatedString = buildAnnotatedString {
        append(p.texte)
        p.liens.forEach { l ->
            if (l.debut in 0 until l.fin && l.fin <= p.texte.length) {
                addLink(LinkAnnotation.Url(l.adresse, style) { onLien(l.adresse) }, l.debut, l.fin)
            }
        }
    }
    val corps = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, lineHeight = 23.sp, color = c.texte)
    if (p.puce) {
        Row {
            Text("•", style = corps, modifier = Modifier.width(18.dp))
            Text(texte, style = corps)
        }
    } else {
        Text(texte, style = corps)
    }
}

@Composable
private fun PiecesJointes(pdfs: List<String>, enCours: String?, onOuvrir: (String) -> Unit) {
    val c = Kit.couleurs
    Spacer(Modifier.height(8.dp))
    TitreSection(stringResource(if (pdfs.size == 1) R.string.piece_jointe else R.string.pieces_jointes))
    Carte(interieur = androidx.compose.foundation.layout.PaddingValues(0.dp), espacement = 0.dp) {
        pdfs.forEachIndexed { i, adresse ->
            if (i > 0) Separateur()
            Row(
                Modifier.fillMaxWidth().clickable(enabled = enCours == null) { onOuvrir(adresse) }.heightIn(min = 60.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icones.Fichier, contentDescription = null, tint = c.texte)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.pdf_nom, Pdfs.nom(adresse)), style = MaterialTheme.typography.bodyLarge, fontSize = 15.5.sp, color = c.texte)
                    if (enCours == adresse) {
                        Text(stringResource(R.string.pdf_telechargement), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                    }
                }
                if (enCours == adresse) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, trackColor = c.accentDoux, strokeWidth = 2.5.dp)
                } else {
                    Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue)
                }
            }
        }
    }
}

/** Le dernier paragraphe finit par « … » : le flux n'a donné que le début. */
private fun finitCoupe(p: List<Paragraphe>): Boolean {
    val t = p.lastOrNull()?.texte?.trimEnd() ?: return false
    return t.endsWith("…") || t.endsWith("...")
}

/** « fillols.fr » pour « https://www.fillols.fr/… ». */
internal fun site(adresse: String): String =
    runCatching { URI(adresse).host }.getOrNull()?.removePrefix("www.").orEmpty().ifEmpty { adresse }

/** Ouvre le PDF dans le lecteur du téléphone ; false s'il n'y en a pas. */
private fun ouvrirPdf(contexte: Context, fichier: File): Boolean {
    val uri = FileProvider.getUriForFile(contexte, contexte.packageName + ".fichiers", fichier)
    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return try {
        contexte.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** Partager : le titre et le lien de la page d'origine, par la feuille de partage d'Android. */
private fun partager(contexte: Context, a: Annonce) {
    val texte = if (a.lien.isEmpty()) a.titre else a.titre + "\n" + a.lien
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, a.titre).putExtra(Intent.EXTRA_TEXT, texte)
    try {
        contexte.startActivity(Intent.createChooser(intent, null))
    } catch (_: ActivityNotFoundException) {
        // Aucune appli pour partager : rien à faire.
    }
}
