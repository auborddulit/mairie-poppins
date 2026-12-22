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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import io.github.auborddulit.kit.Pastille
import io.github.auborddulit.kit.base.R as KitR
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Agenda
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Echec
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import io.github.auborddulit.mairiepoppins.notif.Notifications
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.kit.Separateur
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion

/**
 * Accueil (maquettes 11 à 15) : l'en-tête du kit, les puces de filtre, puis les annonces de la plus
 * récente à la plus ancienne. Sans réseau, l'appli montre ce qu'elle a, avec « Réessayer ».
 */
@Composable
fun EcranAccueil(
    reglages: Reglages,
    onReglages: () -> Unit,
    onAnnonce: (String) -> Unit,
    onSources: () -> Unit = {},
    onSource: (String) -> Unit = {},
    onNouvelleVersion: () -> Unit = {},
    modele: AccueilModele = viewModel(),
) {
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
    val filtreActif = filtre?.takeIf { it in idsSuivies || (it == FILTRE_ALERTES && suivies.any { s -> s.genre == Genre.ALERTE }) }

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

    Box(Modifier.fillMaxSize().background(c.fond).hautDOnglet()) {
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
                suivies.isEmpty() -> AucuneSource(onSources)
                annonces.isEmpty() && etat.enCours -> PremiereVerification()
                annonces.isEmpty() && etat.horsLigne -> PremiereHorsLigne(onReessayer = modele::verifier)
                else -> ListeAnnonces(
                    etat, annonces, suivies, filtreActif, { filtre = it }, modele, ::ouvrir,
                    carteNotifications = carteNotifications, onAutoriser = ::autoriser, onPlusTard = reglages::oublierCarteNotifications,
                    onSources = onSources, onSource = onSource, onNouvelleVersion = onNouvelleVersion,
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
    onSources: () -> Unit,
    onSource: (String) -> Unit,
    onNouvelleVersion: () -> Unit,
) {
    val memoire = etat.memoire
    val maintenant = remember(memoire, etat.horsLigne) { System.currentTimeMillis() }
    val visibles = auFil(filtrer(annonces, filtre), maintenant)
    val sansMairie = filtre == null && suivies.none { it.genre == Genre.MAIRIE }
    val enEchec = if (etat.horsLigne) emptyList() else suivies.filter { memoire.sources[it.id]?.echec != null }

    val miseAJour = Services.de(LocalContext.current).miseAJour
    val etatVersion by miseAJour.etat.collectAsState()
    val nouvelle = etatVersion.nouvelle?.takeIf { etatVersion.carteAMontrer(System.currentTimeMillis()) }
    val service = carteDeService(etat.horsLigne, carteNotifications, nouvelle != null, sansMairie)

    // La carte « Nouvelle version » arrive après coup : en haut du Fil, elle se glisserait au-dessus de l'écran sans se montrer.
    val liste = rememberLazyListState()
    LaunchedEffect(service) {
        if (service != CarteDeService.NOUVELLE_VERSION) return@LaunchedEffect
        withFrameNanos { }
        if (liste.firstVisibleItemIndex <= 1 && liste.firstVisibleItemScrollOffset == 0) liste.scrollToItem(0)
    }

    val alertes = alertesDeLAccueil(suivies, memoire.annonces, maintenant)
    Puces(suivies, filtre, onFiltre, onSources)
    PullToRefreshBox(isRefreshing = etat.enCours, onRefresh = modele::verifier, modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            Modifier.fillMaxSize(), state = liste,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Alertes en cours (maquettes 35, 38, 41, 44, 45) : une seule carte en tête, avec « Tout » et « Alertes ».
            if ((filtre == null || filtre == FILTRE_ALERTES) && alertes.isNotEmpty()) {
                // L'heure montrée est celle de l'alerte la moins fraîche de la carte.
                val misAJourLe = alertes.mapNotNull { memoire.sources[it.source]?.derniereReussite }.minOrNull()
                item(key = "alertes") { CarteAlertes(alertes, misAJourLe, maintenant, onSource) }
            }
            // Une seule carte de service à la fois, la plus utile (lot 7) : les autres attendent leur tour.
            when (service) {
                CarteDeService.HORS_LIGNE -> item(key = "hors-ligne") {
                    Bandeau(
                        Icones.HorsLigne, stringResource(R.string.pas_de_connexion),
                        memoire.derniereVerification?.let { annoncesDeLaVerification(it, maintenant) },
                        onReessayer = modele::verifier, annonce = true,
                    )
                }
                CarteDeService.NOTIFICATIONS -> item(key = "notifications") { CarteNotifications(onAutoriser, onPlusTard) }
                CarteDeService.NOUVELLE_VERSION -> item(key = "nouvelle-version") {
                    if (nouvelle != null) CarteNouvelleVersion(nouvelle, onVoir = onNouvelleVersion, onPlusTard = miseAJour::plusTard)
                }
                // Aucune mairie suivie (maquette 59) : « Ta commune ? » passé, ou toutes retirées.
                CarteDeService.SANS_MAIRIE -> item(key = "sans-mairie") { CarteSansMairie(onSources) }
                null -> Unit
            }
            // Un site qui ne répond pas : son bandeau, comme avant. Plusieurs : un seul bandeau, qui se déplie (maquettes 82 et 83).
            if (enEchec.size == 1) {
                item(key = "echec") {
                    val s = enEchec.first()
                    val e = memoire.sources[s.id]
                    Bandeau(
                        Icones.Alerte,
                        stringResource(if (e?.echec == Echec.FLUX_ILLISIBLE) R.string.flux_illisible else R.string.site_muet, s.nom.texte()),
                        e?.derniereReussite?.let { annoncesDeLaVerification(it, maintenant) } ?: stringResource(R.string.source_jamais_lue),
                        onReessayer = modele::verifier,
                    )
                }
            } else if (enEchec.size > 1) {
                item(key = "echecs") { BandeauSitesMuets(enEchec, memoire, maintenant, onReessayer = modele::verifier) }
            }
            if (visibles.isEmpty() && service != CarteDeService.SANS_MAIRIE) item(key = "vide") { ListeVide(filtre == null) }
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

/** Les cartes de service du haut du Fil, de la plus utile à la moins utile. La carte « Alertes en cours » n'en est pas une. */
internal enum class CarteDeService { HORS_LIGNE, NOTIFICATIONS, NOUVELLE_VERSION, SANS_MAIRIE }

/**
 * La seule carte de service à montrer (lot 7) : « Pas de connexion » d'abord (elle explique pourquoi rien ne bouge),
 * sinon la carte des notifications (elle ne vient qu'une fois), sinon « Aucune mairie suivie ».
 */
internal fun carteDeService(horsLigne: Boolean, notifications: Boolean, nouvelleVersion: Boolean, sansMairie: Boolean): CarteDeService? = when {
    horsLigne -> CarteDeService.HORS_LIGNE
    notifications -> CarteDeService.NOTIFICATIONS
    nouvelleVersion -> CarteDeService.NOUVELLE_VERSION
    sansMairie -> CarteDeService.SANS_MAIRIE
    else -> null
}

/**
 * Plusieurs sites ne répondent pas : un seul bandeau (« 3 sites ne répondent pas », leurs noms), à la place d'un
 * bandeau par site. Un toucher le déplie : chaque site, et la date de sa dernière lecture réussie.
 */
@Composable
private fun BandeauSitesMuets(enEchec: List<Source>, memoire: Memoire, maintenant: Long, onReessayer: () -> Unit) {
    val c = Kit.couleurs
    var ouvert by rememberSaveable { mutableStateOf(false) }
    val noms = enEchec.map { it.nomCourt.texte() }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClickLabel = stringResource(if (ouvert) R.string.replier else R.string.voir_lesquels), role = Role.Button) { ouvert = !ouvert }
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icones.Alerte, contentDescription = null, tint = c.texte)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    pluralStringResource(R.plurals.sites_muets, enEchec.size, enEchec.size),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte,
                )
                Text(noms.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onReessayer) {
                Text(stringResource(R.string.reessayer), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            Icon(if (ouvert) Icones.Haut else Icones.Bas, contentDescription = null, tint = c.texteAttenue)
        }
        if (ouvert) {
            Separateur()
            Spacer(Modifier.height(4.dp))
            enEchec.forEachIndexed { i, s ->
                val e = memoire.sources[s.id]
                Column(Modifier.fillMaxWidth().padding(start = 52.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)) {
                    Text(
                        if (e?.echec == Echec.FLUX_ILLISIBLE) stringResource(R.string.flux_illisible, noms[i]) else noms[i],
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte,
                    )
                    Text(
                        e?.derniereReussite?.let { annoncesDeLaVerification(it, maintenant) } ?: stringResource(R.string.source_jamais_lue),
                        style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** La puce « Alertes » : toutes les sources d'alerte suivies (météo, feux, crues) ensemble. */
internal const val FILTRE_ALERTES = "alertes"

/** Une annonce déjà publiée quand on s'est mis à suivre sa source ne va dans le Fil que si elle a moins de 30 jours. */
internal const val FIL_DE_DEPART: Long = 30L * 24 * 3600 * 1000

/**
 * Ce qui va dans le Fil : les annonces. L'agenda et les séances du conseil datées sont dans l'onglet Agenda ; un
 * document (la rubrique « documents » du flux, avec son PDF) dans l'onglet Documents ; ce qui était déjà publié
 * quand on s'est mis à suivre la source, seulement s'il a moins de 30 jours (premier suivi en douceur).
 */
internal fun auFil(annonces: List<Annonce>, maintenant: Long): List<Annonce> = annonces.filter { a ->
    !Agenda.estEvenement(a) && !(a.reperes.rubrique == "documents" && a.pdfs.isNotEmpty()) &&
        !(a.deDepart && maintenant - a.date > FIL_DE_DEPART)
}

/** « Tout » (filtre nul) : les mairies, l'intercommunalité et le territoire ; « Alertes » : les annonces des alertes ; sinon une source. */
internal fun filtrer(annonces: List<Annonce>, filtre: String?): List<Annonce> = annonces.filter { a ->
    val alerte = Sources.parId(a.source)?.genre == Genre.ALERTE
    when (filtre) {
        null -> !alerte
        FILTRE_ALERTES -> alerte
        else -> a.source == filtre
    }
}

/**
 * « Tout », « Alertes » si une alerte est suivie, puis une puce par mairie ou intercommunalité suivie, et « + Commune ».
 * Au-delà de [PUCES_DU_FIL] communes (lot 7, maquettes 76 à 78) : une seule puce « Commune », qui ouvre leur liste ;
 * « Ajouter une commune » en est la dernière ligne.
 */
@Composable
private fun Puces(suivies: List<Source>, filtre: String?, onFiltre: (String?) -> Unit, onAjouter: () -> Unit) {
    val autres = suivies.filter { it.genre != Genre.ALERTE }
    val uneSeulePuce = puceCommuneAuFil(suivies)
    var listeOuverte by rememberSaveable { mutableStateOf(false) }
    if (uneSeulePuce && listeOuverte) {
        ListeCommunes(
            autres, communeChoisie(filtre, autres), onChoisir = { onFiltre(it?.id); listeOuverte = false }, onFermer = { listeOuverte = false },
            onAjouter = { listeOuverte = false; onAjouter() },
        )
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 12.dp),
    ) {
        item { Puce(stringResource(R.string.filtre_tout), null, filtre == null) { onFiltre(null) } }
        if (suivies.any { it.genre == Genre.ALERTE }) {
            item { Puce(stringResource(R.string.filtre_alertes), Icones.Alerte, filtre == FILTRE_ALERTES) { onFiltre(FILTRE_ALERTES) } }
        }
        if (uneSeulePuce) {
            item { PuceCommune(communeChoisie(filtre, autres)) { listeOuverte = true } }
        } else {
            items(autres, key = { it.id }) { s ->
                Puce(s.nomCourt.texte(), Icones.pour(s), filtre == s.id) { onFiltre(s.id) }
            }
            // La dernière puce n'est pas un filtre : elle ouvre « Communes et alertes » (maquette 65).
            item { PuceAjouter(onAjouter) }
        }
    }
}

/** « + Commune » : une action, en couleur d'accent, au bout de la rangée des puces. */
@Composable
private fun PuceAjouter(onClick: () -> Unit) {
    val c = Kit.couleurs
    val description = stringResource(R.string.ajouter_commune)
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(R.string.puce_commune), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) },
        leadingIcon = { Icon(KitIcones.Ajouter, contentDescription = null, modifier = Modifier.size(18.dp)) },
        shape = RoundedCornerShape(10.dp),
        colors = AssistChipDefaults.assistChipColors(containerColor = c.fond, labelColor = c.accent, leadingIconContentColor = c.accent),
        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = c.accent, borderWidth = 1.dp),
        modifier = Modifier.semantics { contentDescription = description },
    )
}

@Composable
internal fun Puce(texte: String, icone: ImageVector?, choisie: Boolean, onClick: () -> Unit) {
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
                Text(source.nom.texte(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte)
                Text(dateDeCarte(a.date, maintenant), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
            }
            if (!a.lue) Pastille(stringResource(R.string.nouveau))
        }
        Spacer(Modifier.height(12.dp))
        Row {
            Column(Modifier.weight(1f)) {
                // Une annonce déjà lue a un titre un peu moins noir (maquette 84) : ce qui reste à lire se repère d'un coup d'œil.
                Text(
                    a.titre, style = MaterialTheme.typography.titleMedium, color = if (a.lue) c.texteSecondaire else c.texte,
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

/** Aucune mairie suivie (maquette 59) : « Choisir une commune » ouvre l'écran Sources. */
@Composable
private fun CarteSansMairie(onChoisir: () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.accentDoux), contentAlignment = Alignment.Center) {
                Icon(Icones.Mairie, contentDescription = null, tint = c.texteAccentDoux, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.fil_sans_mairie_titre), style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium, color = c.texte,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.fil_sans_mairie_texte), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            Button(onClick = onChoisir, colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent)) {
                Text(stringResource(R.string.fil_sans_mairie_bouton), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Bandeau en haut de la liste : pas de connexion, un site qui ne répond pas (ou, dans Réglages, notifications bloquées). */
@Composable
internal fun Bandeau(
    icone: ImageVector, titre: String, texte: String?, onReessayer: (() -> Unit)?, action: String? = null, annonce: Boolean = false,
    teinte: Color = Kit.couleurs.texte,
) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = teinte)
        Spacer(Modifier.width(12.dp))
        // [annonce] : le lecteur d'écran dit le bandeau dès qu'il apparaît (« Pas de connexion »), sans attendre qu'on le trouve.
        Column(if (annonce) Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite } else Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.texte)
            if (texte != null) Text(texte, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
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

/** Rien de suivi (maquette 29) : un mot, et le bouton qui ouvre l'écran « Communes et alertes ». */
@Composable
private fun ColumnScope.AucuneSource(onChoisir: () -> Unit) {
    EtatCentral {
        Icon(Icones.Mairie, contentDescription = null, tint = Kit.couleurs.texteAttenue, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        TexteCentral(stringResource(R.string.aucune_source_titre), stringResource(R.string.aucune_source_texte))
        Spacer(Modifier.height(20.dp))
        BoutonSecondaire(stringResource(R.string.fil_sans_mairie_bouton), onChoisir, Modifier.widthIn(max = 260.dp))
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
        // Une largeur minimale : avec de grands textes, le bouton s'élargit au lieu de couper son mot (lot 8).
        BoutonSecondaire(stringResource(R.string.reessayer), onReessayer, Modifier.widthIn(min = 180.dp))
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
