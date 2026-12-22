package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Agenda
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Evenement
import io.github.auborddulit.mairiepoppins.flux.Paragraphe
import io.github.auborddulit.mairiepoppins.flux.Pdfs
import io.github.auborddulit.mairiepoppins.flux.PourLAgenda
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import java.io.File
import java.net.URI
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.auborddulit.kit.KitIcones

/**
 * Écran Annonce (maquettes 16 à 21, 70, 71 et 75) : la source et la date, le titre, pour un événement son jour et
 * « Ajouter à mon agenda », l'image (un toucher l'ouvre en grand), le texte entier, les pièces jointes, puis le
 * lien vers le site. Le gros bouton « Voir sur le site d'origine » ne reste que si le texte manque ou est coupé.
 * Partager envoie le titre et le lien.
 */
@Composable
fun EcranAnnonce(
    id: String, onRetour: () -> Unit, onSource: (String) -> Unit, onFil: () -> Unit = onRetour, onImage: (String) -> Unit = {},
) {
    val appli = LocalContext.current.applicationContext as Application
    val modele: AnnonceModele = viewModel(key = "annonce:$id") { AnnonceModele(appli, id) }
    val etat by modele.etat.collectAsState()
    val pdfEnCours by modele.pdf.enCours.collectAsState()
    val pdfGardes by modele.pdf.gardes.collectAsState()
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val liens = LocalUriHandler.current
    val bandeau = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val texteLienImpossible = stringResource(R.string.lien_impossible)
    val texteSansAgenda = stringResource(R.string.agenda_aucune_appli)

    fun ouvrirLien(adresse: String) {
        try {
            liens.openUri(adresse)
        } catch (_: Exception) {
            portee.launch { bandeau.showSnackbar(texteLienImpossible) }
        }
    }

    SuiviPdf(modele.pdf, bandeau, onNavigateur = ::ouvrirLien)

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
                    // Maquette 68 : on dit pourquoi, et un bouton ramène au Fil (une notification a pu mener ici).
                    Column(
                        Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icones.Fichier, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.annonce_introuvable), style = MaterialTheme.typography.titleMedium, color = c.texte, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.annonce_introuvable_texte), style = MaterialTheme.typography.bodyMedium,
                            color = c.texteSecondaire, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(24.dp))
                        BoutonPrincipal(stringResource(R.string.revenir_au_fil), onFil)
                    }
                }
                return@Column
            }
            val source = Sources.parId(a.source)
            val evenement = remember(a) { if (Agenda.estEvenement(a)) Agenda.evenement(a) else null }
            val grosBouton = a.lien.isNotEmpty() && (texteManque(etat.page) || texteCoupe(a, source))
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Tete(a, source, onSource)
                if (evenement != null) {
                    val ou = lieuEvenement(evenement)
                    BlocEvenement(evenement, ou) {
                        if (!ajouterALAgenda(contexte, Agenda.pourLAgenda(evenement, ou))) portee.launch { bandeau.showSnackbar(texteSansAgenda) }
                    }
                }
                val adresseImage = a.image
                if (adresseImage != null) GrandeImage(modele.vignettes.fichier(adresseImage)) { onImage(adresseImage) }
                Corps(a, source, etat.page, onReessayer = modele::lirePage, onLien = ::ouvrirLien)
                if (a.pdfs.isNotEmpty()) PiecesJointes(a.pdfs, pdfEnCours, modele.pdf::ouvrir) { modele.pdf.estGarde(it, pdfGardes) }
                if (a.lien.isNotEmpty() && !grosBouton) LienVersLeSite(site(a.lien)) { ouvrirLien(a.lien) }
                Spacer(Modifier.height(24.dp))
            }
            if (grosBouton) {
                BoutonPrincipal(
                    stringResource(R.string.voir_site_origine), onClick = { ouvrirLien(a.lien) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
}

/** La taille du texte d'une annonce : 16, pour une lecture longue (lot 8 ; 15,5 avant). Elle suit le réglage du téléphone. */
internal const val TAILLE_DU_TEXTE = 16

@Composable
private fun Tete(a: Annonce, source: Source?, onSource: (String) -> Unit) {
    val c = Kit.couleurs
    Spacer(Modifier.height(8.dp))
    // Toucher la source (rond et nom) ouvre son écran.
    val versSource = if (source != null) {
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = stringResource(R.string.ouvrir_source)) { onSource(source.id) }
    } else Modifier
    // 48 de haut au moins pour le doigt ; le chevron dit que la ligne s'ouvre (maquette 85).
    Row(versSource.heightIn(min = 48.dp).padding(vertical = 4.dp).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (source != null) {
            RondSource(source)
            Spacer(Modifier.width(10.dp))
        }
        Column {
            if (source != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(source.nom.texte(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte)
                    Icon(KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.padding(start = 2.dp).size(18.dp))
                }
            }
            Text(dateLongue(a.date, System.currentTimeMillis()), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(a.titre, style = MaterialTheme.typography.headlineSmall, fontSize = 22.sp, lineHeight = 29.sp, color = c.texte)
    Spacer(Modifier.height(20.dp))
}

/**
 * En tête d'un événement (maquettes 70 et 71) : le jour en clair, l'heure si le flux la donne, le lieu, et
 * « Ajouter à mon agenda », qui passe la main à l'appli d'agenda du téléphone (plus rien à ajouter une fois passé).
 */
@Composable
private fun BlocEvenement(e: Evenement, ou: String, onAjouter: () -> Unit) {
    val c = Kit.couleurs
    val aujourdhui = remember { LocalDate.now() }
    val h = e.heure
    val fin = e.heureDeFin
    val quand = when {
        e.fin != e.debut -> stringResource(R.string.evenement_du_au, jourEtMoisEntier(e.debut, aujourdhui), jourEtMoisEntier(e.fin, aujourdhui))
        h != null && fin != null && fin > h ->
            stringResource(R.string.evenement_jour_heure_long, jourLong(e.debut, aujourdhui), stringResource(R.string.evenement_de_a, heure(h), heure(fin)))
        h != null -> stringResource(R.string.evenement_jour_heure_long, jourLong(e.debut, aujourdhui), heure(h))
        else -> jourLong(e.debut, aujourdhui)
    }
    Carte(espacement = 6.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PaveJour(e.debut)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(quand, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte)
                if (ou.isNotEmpty()) Text(ou, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
            }
        }
        if (e.fin >= aujourdhui) BoutonPilule(stringResource(R.string.ajouter_agenda), Icones.Agenda, onAjouter)
    }
    Spacer(Modifier.height(20.dp))
}

/**
 * L'image de l'annonce, gardée sur le téléphone depuis la vérification ; rien tant qu'elle n'est pas là.
 * Un toucher l'ouvre en grand (maquette 72) : le rond aux deux flèches le montre.
 */
@Composable
private fun GrandeImage(fichier: File, onAgrandir: () -> Unit) {
    val c = Kit.couleurs
    val image by produceState<ImageBitmap?>(null, fichier.path) {
        value = withContext(Dispatchers.IO) { Vignettes.lireReduite(fichier, 360)?.asImageBitmap() }
    }
    val i = image ?: return
    val rapport = (i.width.toFloat() / i.height.coerceAtLeast(1)).coerceIn(0.75f, 3f)
    Box(
        Modifier.fillMaxWidth().aspectRatio(rapport).heightIn(max = 420.dp).clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = stringResource(R.string.image_agrandir), role = Role.Button, onClick = onAgrandir),
    ) {
        Image(i, contentDescription = stringResource(R.string.image_titre), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(
            Modifier.align(Alignment.BottomEnd).padding(10.dp).size(36.dp).clip(CircleShape).background(c.carte.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icones.Agrandir, contentDescription = null, tint = c.texte, modifier = Modifier.size(20.dp))
        }
    }
    Spacer(Modifier.height(20.dp))
}

/** En fin d'écran, quand le texte entier est là (maquette 75) : « Voir sur fillols.fr », sans gros bouton. */
@Composable
private fun LienVersLeSite(site: String, onClick: () -> Unit) {
    val c = Kit.couleurs
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.voir_sur, site), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.accent)
        Spacer(Modifier.width(6.dp))
        Icon(Icones.Externe, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Corps(a: Annonce, source: Source?, page: LecturePageEtat, onReessayer: () -> Unit, onLien: (String) -> Unit) {
    val c = Kit.couleurs
    val site = site(a.lien)
    val paragraphes = paragraphesDe(a)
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
        if (texteCoupe(a, source)) {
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
    val corps = MaterialTheme.typography.bodyLarge.copy(fontSize = TAILLE_DU_TEXTE.sp, lineHeight = 24.sp, color = c.texte)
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
private fun PiecesJointes(pdfs: List<String>, enCours: String?, onOuvrir: (String) -> Unit, estGarde: (String) -> Boolean) {
    Spacer(Modifier.height(8.dp))
    TitreSection(stringResource(if (pdfs.size == 1) R.string.piece_jointe else R.string.pieces_jointes))
    Carte(interieur = androidx.compose.foundation.layout.PaddingValues(0.dp), espacement = 0.dp) {
        pdfs.forEachIndexed { i, adresse ->
            if (i > 0) Separateur()
            LignePdf(stringResource(R.string.pdf_nom, Pdfs.nom(adresse)), null, enCours == adresse, enCours == null, garde = estGarde(adresse)) { onOuvrir(adresse) }
        }
    }
}

/** Le texte entier n'a pas pu être lu sur la page d'origine : le site reste le seul endroit où le lire. */
internal fun texteManque(page: LecturePageEtat): Boolean =
    page == LecturePageEtat.HORS_LIGNE || page == LecturePageEtat.SITE_MUET || page == LecturePageEtat.ILLISIBLE

/** Les paragraphes montrés : ceux de la page d'origine, sinon ceux du flux, sinon l'extrait. */
internal fun paragraphesDe(a: Annonce): List<Paragraphe> =
    a.textePage ?: a.texte.ifEmpty { if (a.extrait.isNotEmpty()) listOf(Paragraphe(a.extrait)) else emptyList() }

/** Le flux n'a donné que le début (CC Conflent Canigó) : « La suite se lit sur… », et le gros bouton vers le site. */
internal fun texteCoupe(a: Annonce, source: Source?): Boolean =
    source?.pageOrigine != true && !a.texteComplet && finitCoupe(paragraphesDe(a))

/** Le dernier paragraphe finit par « … » : le flux n'a donné que le début. */
private fun finitCoupe(p: List<Paragraphe>): Boolean {
    val t = p.lastOrNull()?.texte?.trimEnd() ?: return false
    return t.endsWith("…") || t.endsWith("...")
}

/** « fillols.fr » pour « https://www.fillols.fr/… ». */
internal fun site(adresse: String): String =
    runCatching { URI(adresse).host }.getOrNull()?.removePrefix("www.").orEmpty().ifEmpty { adresse }

/**
 * « Ajouter à mon agenda » : ouvre l'appli d'agenda du téléphone sur un événement déjà rempli (titre, jour, lieu,
 * lien), qu'il reste à enregistrer. Rien n'est écrit dans l'agenda par l'appli, et aucune permission n'est demandée.
 * Renvoie faux s'il n'y a aucune appli d'agenda.
 */
private fun ajouterALAgenda(contexte: Context, p: PourLAgenda): Boolean {
    val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, p.titre)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, p.lieu)
        .putExtra(CalendarContract.Events.DESCRIPTION, p.lien)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, p.journeeEntiere)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, p.debut)
    p.fin?.let { intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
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
