package io.github.auborddulit.mairiepoppins.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.EnTeteAccueil
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Crues
import io.github.auborddulit.mairiepoppins.flux.Feux
import io.github.auborddulit.mairiepoppins.flux.Meteo
import io.github.auborddulit.mairiepoppins.flux.Echec
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import io.github.auborddulit.mairiepoppins.notif.Notifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import io.github.auborddulit.kit.base.R as KitR

/**
 * Accueil (maquettes 11 à 15) : l'en-tête du kit, les puces de filtre, puis les annonces de la plus
 * récente à la plus ancienne. Sans réseau, l'appli montre ce qu'elle a, avec « Réessayer ».
 */
@Composable
fun EcranAccueil(reglages: Reglages, onReglages: () -> Unit, onAnnonce: (String) -> Unit, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    var filtre by rememberSaveable { mutableStateOf<String?>(null) }
    val texteToutLu = stringResource(R.string.tout_marque_lu)
    val texteAnnuler = stringResource(KitR.string.kit_annuler)
    // Seules les sources suivies ont leur puce et leurs annonces sur l'accueil.
    val suivies = reglages.sourcesSuivies()
    val idsSuivies = suivies.map { it.id }.toSet()
    val annonces = etat.memoire.annonces.filter { it.source in idsSuivies }
    val filtreActif = filtre?.takeIf { it in idsSuivies }

    fun ouvrir(a: Annonce) = onAnnonce(a.id)

    // Carte « Une notification par nouvelle annonce ? » (maquette 30) : Android 13 et plus, une seule fois.
    val contexte = LocalContext.current
    var autorisees by remember { mutableStateOf(Notifications.autorisees(contexte)) }
    LifecycleResumeEffect(Unit) {
        autorisees = Notifications.autorisees(contexte)
        onPauseOrDispose { }
    }
    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        autorisees = Notifications.autorisees(contexte)
        reglages.oublierCarteNotifications()
    }
    val carteNotifications = Notifications.permissionADemander && !autorisees && !reglages.carteNotificationsVue
    fun autoriser() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) demande.launch(Manifest.permission.POST_NOTIFICATIONS)
        else reglages.oublierCarteNotifications()
    }

    fun toutLu() {
        val ids = modele.toutMarquerLu(idsSuivies)
        portee.launch {
            val r = bandeau.showSnackbar(texteToutLu, actionLabel = texteAnnuler, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) modele.annulerToutLu(ids)
        }
    }

    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteAccueil(
                icone = painterResource(R.drawable.ic_trait),
                debutNom = stringResource(R.string.nom_debut),
                finNom = stringResource(R.string.nom_fin),
                onReglages = onReglages,
                actions = {
                    MenuAccueil(
                        peutVerifier = !etat.enCours && reglages.sourcesAVerifier().isNotEmpty(),
                        peutToutLire = annonces.any { !it.lue },
                        onVerifier = modele::verifier,
                        onToutLu = ::toutLu,
                    )
                },
            )
            when {
                !etat.chargee -> Unit
                suivies.isEmpty() -> AucuneSource(onReglages)
                annonces.isEmpty() && etat.enCours -> PremiereVerification()
                annonces.isEmpty() && etat.horsLigne -> PremiereHorsLigne(onReessayer = modele::verifier)
                else -> ListeAnnonces(
                    etat, annonces, suivies, filtreActif, { filtre = it }, modele, ::ouvrir,
                    carteNotifications = carteNotifications, onAutoriser = ::autoriser, onPlusTard = reglages::oublierCarteNotifications,
                )
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.ListeAnnonces(
    etat: EtatAccueil,
    annonces: List<Annonce>,
    suivies: List<Source>,
    filtre: String?,
    onFiltre: (String?) -> Unit,
    modele: AccueilModele,
    onOuvrir: (Annonce) -> Unit,
    carteNotifications: Boolean,
    onAutoriser: () -> Unit,
    onPlusTard: () -> Unit,
) {
    val memoire = etat.memoire
    val maintenant = remember(memoire, etat.horsLigne) { System.currentTimeMillis() }
    val visibles = annonces.filter { filtre == null || it.source == filtre }
    val enEchec = if (etat.horsLigne) emptyList() else suivies.filter { memoire.sources[it.id]?.echec != null }

    Puces(suivies, filtre, onFiltre)
    PullToRefreshBox(isRefreshing = etat.enCours, onRefresh = modele::verifier, modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (carteNotifications) item(key = "notifications") { CarteNotifications(onAutoriser, onPlusTard) }
            // Vigilance météo jaune ou plus, aujourd'hui ou demain (maquette 41) : la plus forte, en tête.
            if (suivies.any { it.id == Sources.VIGILANCE_66.id }) {
                val aujourdhui = jourA(maintenant)
                val v = Meteo.plusForte(Meteo.enCours(memoire.annonces, Sources.VIGILANCE_66.id, aujourdhui))
                if (v != null) {
                    item(key = "meteo") {
                        Bandeau(
                            Icones.Nuage, titreMeteo(v), stringResource(R.string.feux_meteo_france, jourMeteo(v, aujourdhui)),
                            onReessayer = { onOuvrir(v.annonce) }, action = stringResource(R.string.voir), fort = true,
                        )
                    }
                }
            }
            // Vigilance crues jaune ou plus (maquette 35) : en tête, tant qu'elle dure.
            val crues = Crues.etat(memoire.annonces, Sources.CRUES_TET.id)
            val annonceCrues = crues.annonce
            if (suivies.any { it.id == Sources.CRUES_TET.id } && crues.couleur.enVigilance && annonceCrues != null) {
                item(key = "crues") {
                    Bandeau(
                        Icones.Alerte, stringResource(titreVigilance(crues.couleur)),
                        stringResource(R.string.crues_depuis_vigicrues, depuisLe(crues.depuis ?: annonceCrues.date, maintenant)),
                        onReessayer = { onOuvrir(annonceCrues) }, action = stringResource(R.string.voir), fort = true,
                    )
                }
            }
            // Feux de forêt (maquette 38) : massif du Conflent en orange ou rouge, danger élevé ou plus, aujourd'hui ou demain.
            if (suivies.any { it.id == Sources.FEUX_66.id }) {
                val aujourdhui = jourA(maintenant)
                items(Feux.enCours(memoire.annonces, Sources.FEUX_66.id, aujourdhui).filter { it.forte }, key = { "feux-" + it.serie }) { a ->
                    Bandeau(
                        Icones.Flamme, stringResource(titreFeux(a)), detailFeux(a, aujourdhui),
                        onReessayer = { onOuvrir(a.annonce) }, action = stringResource(R.string.voir), fort = true,
                    )
                }
            }
            if (etat.horsLigne) {
                item(key = "hors-ligne") {
                    Bandeau(
                        Icones.HorsLigne, stringResource(R.string.pas_de_connexion),
                        memoire.derniereVerification?.let { annoncesDeLaVerification(it, maintenant) },
                        onReessayer = modele::verifier,
                    )
                }
            }
            items(enEchec, key = { "echec-" + it.id }) { s ->
                val e = memoire.sources[s.id]
                val nom = stringResource(s.nom)
                Bandeau(
                    Icones.Alerte,
                    stringResource(if (e?.echec == Echec.FLUX_ILLISIBLE) R.string.flux_illisible else R.string.site_muet, nom),
                    e?.derniereReussite?.let { annoncesDeLaVerification(it, maintenant) } ?: stringResource(R.string.source_jamais_lue),
                    onReessayer = modele::verifier,
                )
            }
            if (visibles.isEmpty()) item(key = "vide") { ListeVide(filtre == null) }
            items(visibles, key = { it.id }) { a ->
                val source = Sources.parId(a.source)
                if (source != null) {
                    CarteAnnonce(
                        a, source, maintenant,
                        vignette = a.image?.let { modele.vignettes.fichier(it) },
                        versionVignettes = memoire.derniereVerification,
                        onClick = { onOuvrir(a) },
                    )
                }
            }
            item(key = "pied") { Pied(memoire.derniereVerification, maintenant) }
        }
    }
}

/** « Tout », puis une puce par source suivie, avec son icône. La rangée défile de côté. */
@Composable
private fun Puces(suivies: List<Source>, filtre: String?, onFiltre: (String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 12.dp),
    ) {
        item { Puce(stringResource(R.string.filtre_tout), null, filtre == null) { onFiltre(null) } }
        items(suivies, key = { it.id }) { s ->
            Puce(stringResource(s.nomCourt), Icones.pour(s), filtre == s.id) { onFiltre(s.id) }
        }
    }
}

@Composable
private fun Puce(texte: String, icone: ImageVector?, choisie: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    FilterChip(
        selected = choisie,
        onClick = onClick,
        label = { Text(texte, style = MaterialTheme.typography.bodyMedium, fontWeight = if (choisie) FontWeight.Medium else FontWeight.Normal) },
        leadingIcon = (if (choisie) KitIcones.Fait else icone)?.let { i ->
            { Icon(i, contentDescription = null, modifier = Modifier.size(18.dp)) }
        },
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.fond, labelColor = c.texte, iconColor = c.texte,
            selectedContainerColor = c.accentDoux, selectedLabelColor = c.texteAccentDoux, selectedLeadingIconColor = c.texteAccentDoux,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = choisie,
            borderColor = c.texteAttenue, selectedBorderColor = c.accentDoux, borderWidth = 1.dp, selectedBorderWidth = 0.dp,
        ),
    )
}

/** Une annonce : le rond de la source, son nom et la date, « Nouveau », le titre, le début du texte, la vignette. */
@Composable
private fun CarteAnnonce(
    a: Annonce,
    source: Source,
    maintenant: Long,
    vignette: File?,
    versionVignettes: Long?,
    onClick: () -> Unit,
) {
    val c = Kit.couleurs
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte)
            .clickable(onClickLabel = stringResource(R.string.ouvrir_annonce), onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RondSource(source)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(source.nom), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte)
                Text(dateDeCarte(a.date, maintenant), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
            }
            if (!a.lue) PastilleNouveau()
        }
        Spacer(Modifier.height(12.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Text(
                    a.titre, style = MaterialTheme.typography.titleMedium, color = c.texte,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
                if (a.extrait.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        a.extrait, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                        maxLines = if (vignette != null) 2 else 3, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (vignette != null) {
                Spacer(Modifier.width(12.dp))
                Vignette(vignette, versionVignettes)
            }
        }
    }
}

/** Rond de la source : plein (accent doux) pour une mairie, à contour pour l'intercommunalité. */
@Composable
internal fun RondSource(source: Source) {
    val c = Kit.couleurs
    val mairie = source.genre == Genre.MAIRIE
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .then(if (mairie) Modifier.background(c.accentDoux) else Modifier.border(1.5.dp, c.texteAttenue, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icones.pour(source), contentDescription = null, tint = if (mairie) c.texteAccentDoux else c.texte, modifier = Modifier.size(22.dp))
    }
}

/** « Nouveau » : pastille à bordure d'accent, tant que l'annonce n'a pas été ouverte. */
@Composable
private fun PastilleNouveau() {
    val c = Kit.couleurs
    Text(
        stringResource(R.string.nouveau), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = c.accent,
        modifier = Modifier.border(1.5.dp, c.accent, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** Vignette gardée sur le téléphone ; tant qu'elle n'est pas là, un dessin d'image. */
@Composable
private fun Vignette(fichier: File, version: Long?) {
    val c = Kit.couleurs
    val image by produceState<ImageBitmap?>(null, fichier.path, version) {
        value = withContext(Dispatchers.IO) {
            Vignettes.lireReduite(fichier, 240)?.asImageBitmap()
        }
    }
    Box(
        Modifier.size(width = 68.dp, height = 56.dp).clip(RoundedCornerShape(10.dp)).background(c.fond),
        contentAlignment = Alignment.Center,
    ) {
        val i = image
        if (i != null) {
            Image(i, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icones.Image, contentDescription = null, tint = c.texteSecondaire)
        }
    }
}

/** « Une notification par nouvelle annonce ? », avec « Plus tard » et « Autoriser » (fenêtre d'Android). */
@Composable
private fun CarteNotifications(onAutoriser: () -> Unit, onPlusTard: () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.accentDoux), contentAlignment = Alignment.Center) {
                Icon(Icones.Cloche, contentDescription = null, tint = c.texteAccentDoux, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.carte_notifications_titre), style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium, color = c.texte,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.carte_notifications_texte), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPlusTard) {
                Text(stringResource(R.string.plus_tard), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            Spacer(Modifier.width(4.dp))
            Button(onClick = onAutoriser, colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent)) {
                Text(stringResource(R.string.autoriser), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Bandeau en haut de la liste : pas de connexion, un site qui ne répond pas (ou, dans Réglages, notifications bloquées). */
@Composable
internal fun Bandeau(
    icone: ImageVector, titre: String, texte: String?, onReessayer: (() -> Unit)?, action: String? = null, fort: Boolean = false,
) {
    val c = Kit.couleurs
    // « Fort » (vigilance crues) : sur le fond doux de l'accent, pour se distinguer des bandeaux ordinaires.
    val fond = if (fort) c.accentDoux else c.carte
    val encre = if (fort) c.texteAccentDoux else c.texte
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(fond).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = encre)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = encre)
            if (texte != null) Text(texte, style = MaterialTheme.typography.bodySmall, color = if (fort) c.texteAccentDoux else c.texteSecondaire)
        }
        if (onReessayer != null) {
            TextButton(onClick = onReessayer) {
                Text(action ?: stringResource(R.string.reessayer), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

/** Aucune annonce (ou aucune pour la source choisie). */
@Composable
private fun ListeVide(tout: Boolean) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(80.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.accueil_vide_titre), style = MaterialTheme.typography.titleLarge, color = c.texte, textAlign = TextAlign.Center)
        if (tout) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.accueil_vide_texte), style = MaterialTheme.typography.bodyMedium,
                color = c.texteSecondaire, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Bas de la liste : l'heure de la dernière vérification et la mention « non officielle ». */
@Composable
private fun Pied(derniere: Long?, maintenant: Long) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (derniere != null) {
            Text(verifieLe(derniere, maintenant), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire, textAlign = TextAlign.Center)
        }
        Text(
            stringResource(R.string.non_officielle_court), style = MaterialTheme.typography.bodySmall,
            color = c.texteSecondaire, textAlign = TextAlign.Center,
        )
    }
}

/** Aucune source suivie (maquette 29) : un mot, et le chemin vers Réglages. */
@Composable
private fun ColumnScope.AucuneSource(onReglages: () -> Unit) {
    EtatCentral {
        Icon(Icones.Mairie, contentDescription = null, tint = Kit.couleurs.texteAttenue, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        TexteCentral(stringResource(R.string.aucune_source_titre), stringResource(R.string.aucune_source_texte))
        Spacer(Modifier.height(20.dp))
        BoutonSecondaire(stringResource(KitR.string.kit_reglages), onReglages, Modifier.width(150.dp))
    }
}

/** Premier lancement : la première vérification est en cours. */
@Composable
private fun ColumnScope.PremiereVerification() {
    EtatCentral {
        CircularProgressIndicator(color = Kit.couleurs.accent, trackColor = Kit.couleurs.accentDoux)
        Spacer(Modifier.height(24.dp))
        TexteCentral(stringResource(R.string.premiere_verif_titre), stringResource(R.string.premiere_verif_texte))
    }
}

/** Premier lancement sans connexion. */
@Composable
private fun ColumnScope.PremiereHorsLigne(onReessayer: () -> Unit) {
    EtatCentral {
        Icon(Icones.HorsLigne, contentDescription = null, tint = Kit.couleurs.texteAttenue, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        TexteCentral(stringResource(R.string.pas_de_connexion), stringResource(R.string.premiere_hors_ligne_texte))
        Spacer(Modifier.height(20.dp))
        BoutonSecondaire(stringResource(R.string.reessayer), onReessayer, Modifier.width(180.dp))
    }
}

@Composable
private fun ColumnScope.EtatCentral(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
    Text(
        stringResource(R.string.non_officielle_court), style = MaterialTheme.typography.bodySmall,
        color = Kit.couleurs.texteSecondaire, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}

@Composable
private fun TexteCentral(titre: String, texte: String) {
    val c = Kit.couleurs
    Text(titre, style = MaterialTheme.typography.titleLarge, color = c.texte, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(texte, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, textAlign = TextAlign.Center)
}

/** Menu ⋮ de l'accueil : « Vérifier maintenant », « Tout marquer comme lu ». */
@Composable
private fun MenuAccueil(peutVerifier: Boolean, peutToutLire: Boolean, onVerifier: () -> Unit, onToutLu: () -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { ouvert = true }) {
            Icon(KitIcones.PlusDOptions, contentDescription = stringResource(KitR.string.kit_plus_d_options), tint = Kit.couleurs.texte)
        }
        DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_verifier)) }, enabled = peutVerifier,
                onClick = { ouvert = false; onVerifier() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_tout_lu)) }, enabled = peutToutLire,
                onClick = { ouvert = false; onToutLu() },
            )
        }
    }
}
