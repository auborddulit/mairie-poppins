package io.github.auborddulit.mairiepoppins.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneInterrupteur
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.InfosPratiques
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.TypeAlerte
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.launch
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import io.github.auborddulit.mairiepoppins.notif.Notifications

/** Combien de documents l'écran d'une source montre avant « Voir les N documents ». */
private const val DOCUMENTS_EN_TETE = 3

@Composable
private fun modeleSource(id: String): SourceModele {
    val appli = LocalContext.current.applicationContext as Application
    return viewModel(key = "source:$id") { SourceModele(appli, id) }
}

/**
 * Écran d'une source (maquettes 23 et 28) : la cloche en haut, les infos pratiques de l'annuaire,
 * les documents publiés, puis « Suivre sur l'accueil » et l'adresse du flux. Pour une alerte (crues,
 * maquettes 36 et 37), la vigilance et ses derniers changements à la place des infos et des documents.
 */
@Composable
fun EcranSource(
    id: String,
    reglages: Reglages,
    onRetour: () -> Unit,
    onDocuments: () -> Unit,
    onAdresseFlux: () -> Unit,
    onAnnonce: (String) -> Unit,
) {
    val source = Sources.parId(id) ?: return
    val modele = modeleSource(id)
    val etat by modele.etat.collectAsState()
    val pdfEnCours by modele.pdf.enCours.collectAsState()
    val pdfGardes by modele.pdf.gardes.collectAsState()
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val bandeau = remember { SnackbarHostState() }
    val ouvrir = rememberOuvreurDeLiens(bandeau)
    val maintenant = remember { System.currentTimeMillis() }
    val alerte = source.genre == Genre.ALERTE
    LaunchedEffect(modele) { if (!alerte) modele.preparerInfos() }
    SuiviPdf(modele.pdf, bandeau, onNavigateur = ouvrir::lien)

    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(titre = source.nom.texte(), onRetour = onRetour)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                // « Suivre » d'abord, les notifications en option (lot 4) : en haut, pas tout en bas de l'écran.
                RangeeSuivi(source, reglages)
                if (alerte && reglages.notifiee(source)) {
                    NotificationForte { ouvrir.dire(Notifications.reglerLeCanalFort(contexte, source)) }
                }
                if (alerte) {
                    // Crues (maquettes 36 et 37) et feux (39 et 40) : ni fiche dans l'annuaire ni documents.
                    // Rien tant que la mémoire n'est pas lue : sinon « Inconnu » passerait à l'écran un instant.
                    if (etat.documentsCharges) when (source.alerte) {
                        TypeAlerte.FEUX -> SectionFeux(source, etat.annonces, etat.derniereReussite, maintenant, ouvrir, onAnnonce)
                        TypeAlerte.METEO -> SectionMeteo(source, etat.annonces, etat.derniereReussite, maintenant, ouvrir, onAnnonce)
                        else -> SectionCrues(source, etat.annonces, etat.derniereReussite, maintenant, ouvrir, onAnnonce)
                    }
                } else {
                    // Ce qu'on vient chercher d'abord : les infos pratiques, le site, les documents ; les réglages ensuite.
                    TitreSection(stringResource(R.string.infos_pratiques))
                    Infos(source, etat, maintenant, ouvrir, onReessayer = { modele.lireInfos() })
                    source.site?.let { adresse ->
                        Spacer(Modifier.height(12.dp))
                        Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                            LigneReglage(stringResource(R.string.site_officiel), sousTitre = site(adresse), onClick = { ouvrir.lien(adresse) })
                        }
                    }

                    // Une commune pas suivie n'est pas lue : pas de « Aucun PDF », qui ferait croire qu'elle n'en publie pas.
                    val suivie = reglages.suivie(source)
                    if (suivie || etat.documents.isNotEmpty()) TitreSection(stringResource(R.string.documents_publies))
                    if (suivie && etat.documentsCharges && etat.documents.isEmpty()) {
                        Text(
                            stringResource(R.string.documents_aucun), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    } else if (etat.documents.isNotEmpty()) {
                        Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                            etat.documents.take(DOCUMENTS_EN_TETE).forEachIndexed { i, d ->
                                if (i > 0) Separateur()
                                LigneDocument(d, maintenant, pdfEnCours, modele.pdf::ouvrir, d.estNouveau(reglages.visiteDocuments), modele.pdf.estGarde(d.adresse, pdfGardes))
                            }
                            if (etat.documents.size > DOCUMENTS_EN_TETE) {
                                Separateur()
                                LigneReglage(pluralStringResource(R.plurals.voir_documents, etat.documents.size, etat.documents.size), onClick = onDocuments)
                            }
                        }
                    }
                }

                if (!alerte && source.rubriques.size > 1 && reglages.suivie(source)) MePrevenirPour(source, reglages, bandeau)

                // « Avancé » : un réglage de dépannage. Une source qui ne publie que des documents n'a pas de flux à changer.
                reglages.adresseFlux(source)?.let { adresse ->
                    TitreSection(stringResource(R.string.avance))
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        LigneReglage(stringResource(R.string.adresse_flux), sousTitre = sansSchema(adresse), onClick = onAdresseFlux)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/**
 * « Documents publiés » (maquettes 27 et 67) : tous les PDF de la source, du plus récent au plus ancien. Ceux qui sont
 * arrivés depuis la visite d'avant de l'onglet Documents sont en tête, sous « Nouveau » : la notification d'un document
 * mène ici, droit à lui.
 */
@Composable
fun EcranDocuments(id: String, reglages: Reglages, onRetour: () -> Unit) {
    val source = Sources.parId(id) ?: return
    val modele = modeleSource(id)
    val etat by modele.etat.collectAsState()
    val pdfEnCours by modele.pdf.enCours.collectAsState()
    val pdfGardes by modele.pdf.gardes.collectAsState()
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val ouvrir = rememberOuvreurDeLiens(bandeau)
    val maintenant = remember { System.currentTimeMillis() }
    SuiviPdf(modele.pdf, bandeau, onNavigateur = ouvrir::lien)

    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(stringResource(R.string.documents_publies), onRetour)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text(
                    pluralStringResource(R.plurals.documents_compte, etat.documents.size, source.nom.texte(), etat.documents.size),
                    style = MaterialTheme.typography.labelLarge, color = c.texteSecondaire,
                    modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 10.dp),
                )
                val visite = reglages.visiteDocuments
                val (nouveaux, autres) = etat.documents.partition { it.estNouveau(visite) }
                if (nouveaux.isNotEmpty()) {
                    TitreSection(stringResource(R.string.documents_nouveaux, nouveaux.size))
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        nouveaux.sortedByDescending { it.nouveauLe }.forEachIndexed { i, d ->
                            if (i > 0) Separateur()
                            LigneDocument(d, maintenant, pdfEnCours, modele.pdf::ouvrir, nouveau = true, garde = modele.pdf.estGarde(d.adresse, pdfGardes))
                        }
                    }
                    if (autres.isNotEmpty()) TitreSection(stringResource(R.string.documents_tous))
                }
                if (autres.isNotEmpty()) {
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        autres.forEachIndexed { i, d ->
                            if (i > 0) Separateur()
                            LigneDocument(d, maintenant, pdfEnCours, modele.pdf::ouvrir, garde = modele.pdf.estGarde(d.adresse, pdfGardes))
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun LigneDocument(
    d: Document, maintenant: Long, enCours: String?, onOuvrir: (String) -> Unit, nouveau: Boolean = false, garde: Boolean = false,
) {
    LignePdf(d.titre, stringResource(R.string.pdf_date, dateCourte(d.date, maintenant)), enCours == d.adresse, enCours == null, nouveau, garde) { onOuvrir(d.adresse) }
}

/** Les infos pratiques, ou ce qui les remplace : lecture en cours, pas de connexion, annuaire muet, pas de fiche. */
@Composable
private fun Infos(source: Source, etat: EtatEcranSource, maintenant: Long, ouvrir: OuvreurDeLiens, onReessayer: () -> Unit) {
    val c = Kit.couleurs
    val infos = etat.infos?.infos
    when {
        infos != null -> {
            CarteInfos(source, infos, ouvrir)
            Aide(stringResource(R.string.infos_source, dateCourte(infos.verifieLe, maintenant)), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
        }
        source.annuaire == null || etat.infos?.introuvable == true ->
            Text(
                stringResource(R.string.infos_introuvables), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        etat.lecture == LectureInfos.HORS_LIGNE ->
            Bandeau(Icones.HorsLigne, stringResource(R.string.pas_de_connexion), stringResource(R.string.infos_annuaire_texte), onReessayer)
        etat.lecture == LectureInfos.MUET ->
            Bandeau(Icones.Alerte, stringResource(R.string.annuaire_muet), stringResource(R.string.infos_annuaire_texte), onReessayer)
        else -> Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, trackColor = c.accentDoux, strokeWidth = 2.5.dp)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.infos_lecture), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
        }
    }
}

@Composable
private fun CarteInfos(source: Source, infos: InfosPratiques, ouvrir: OuvreurDeLiens) {
    val horaires = lignesHoraires(infos.plages, motsHoraires()) + listOf(infos.commentaire).filter { it.isNotEmpty() }
    val nom = source.nom.texte()
    val lignes = buildList<@Composable () -> Unit> {
        if (horaires.isNotEmpty()) add { LigneInfo(Icones.Horloge, horaires, null) {} }
        infos.telephone?.let { t -> add { LigneInfo(Icones.Telephone, listOf(t), stringResource(R.string.appeler)) { ouvrir.telephone(t) } } }
        infos.courriel?.let { m -> add { LigneInfo(Icones.Courriel, listOf(m), stringResource(R.string.ecrire)) { ouvrir.courriel(m) } } }
        val adresse = listOf(infos.voie, infos.commune).filter { it.isNotEmpty() }
        if (adresse.isNotEmpty()) {
            val lat = infos.latitude
            val lon = infos.longitude
            add {
                LigneInfo(Icones.Lieu, adresse, if (lat != null && lon != null) stringResource(R.string.carte) else null) {
                    if (lat != null && lon != null) ouvrir.carte(lat, lon, nom)
                }
            }
        }
    }
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        lignes.forEachIndexed { i, ligne ->
            if (i > 0) Separateur()
            ligne()
        }
    }
}

/** Une ligne d'infos : l'icône, une ou plusieurs lignes de texte, et l'action à droite (« Appeler »). Toute la ligne se touche. */
@Composable
private fun LigneInfo(icone: ImageVector, textes: List<String>, action: String?, onAction: () -> Unit) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth()
            .then(if (action != null) Modifier.clickable(onClickLabel = action, role = Role.Button, onClick = onAction) else Modifier)
            .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            textes.forEachIndexed { i, t ->
                Text(
                    t, style = if (i == 0 || icone == Icones.Horloge) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodySmall,
                    fontSize = if (i == 0 || icone == Icones.Horloge) 15.5.sp else MaterialTheme.typography.bodySmall.fontSize,
                    color = if (i == 0 || icone == Icones.Horloge) c.texte else c.texteSecondaire,
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            Text(action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = c.accent)
        }
    }
}

/** Les mots des horaires dans la langue de l'appli. */
@Composable
private fun motsHoraires(): MotsHoraires {
    val l = langue()
    val res = LocalResources.current
    return remember(l, res) {
        MotsHoraires(
            jours = DayOfWeek.entries.map { it.getDisplayName(TextStyle.FULL, l) },
            et = res.getString(R.string.horaires_et),
            duAu = { a, b -> res.getString(R.string.horaires_du_au, a, b) },
            heure = { m -> if (m % 60 == 0) res.getString(R.string.horaires_heure_pile, m / 60) else res.getString(R.string.horaires_heure_minutes, m / 60, m % 60) },
            intervalle = { a, b -> res.getString(R.string.horaires_intervalle, a, b) },
        )
    }
}

/** « auborddulit.github.io/flux-conflent/fillols.xml » pour l'adresse entière. */
internal fun sansSchema(adresse: String): String = adresse.removePrefix("https://").removePrefix("http://")

/** Ouvre un lien, un numéro, un courriel ou une carte ; s'il n'y a pas d'appli pour ça, le dit dans le bandeau. */
class OuvreurDeLiens(
    private val contexte: Context,
    private val ouvrirAdresse: (String) -> Boolean,
    private val direImpossible: () -> Unit,
) {
    fun lien(adresse: String) {
        if (!ouvrirAdresse(adresse)) direImpossible()
    }

    /** Dit « impossible » si ce qu'on vient de tenter (ouvrir un réglage du téléphone) n'a pas [reussi]. */
    fun dire(reussi: Boolean) {
        if (!reussi) direImpossible()
    }

    fun telephone(numero: String) = lancer(Intent(Intent.ACTION_DIAL, ("tel:" + numero.filter { it.isDigit() || it == '+' }).toUri()))

    fun courriel(adresse: String) = lancer(Intent(Intent.ACTION_SENDTO, "mailto:$adresse".toUri()))

    /** L'appli de cartes du téléphone (geo:), sinon OpenStreetMap dans le navigateur. */
    fun carte(latitude: Double, longitude: Double, nom: String) {
        val geo = Intent(Intent.ACTION_VIEW, "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(nom)})".toUri())
        if (!essayer(geo)) lien(Adresses.carteOsm(latitude, longitude))
    }

    private fun lancer(intent: Intent) {
        if (!essayer(intent)) direImpossible()
    }

    private fun essayer(intent: Intent): Boolean = try {
        contexte.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

@Composable
internal fun rememberOuvreurDeLiens(bandeau: SnackbarHostState): OuvreurDeLiens {
    val contexte = LocalContext.current
    val liens = LocalUriHandler.current
    val portee = rememberCoroutineScope()
    val texte = stringResource(R.string.lien_impossible)
    return remember(contexte, liens) {
        OuvreurDeLiens(
            contexte,
            ouvrirAdresse = { a -> runCatching { liens.openUri(a) }.isSuccess },
            direImpossible = { portee.launch { bandeau.showSnackbar(texte) } },
        )
    }
}

/**
 * Sous « Notifications », sur l'écran d'une alerte (maquette 90) : l'orange et le rouge s'affichent en haut de l'écran,
 * et un lien ouvre ce réglage dans le téléphone.
 */
@Composable
private fun NotificationForte(onRegler: () -> Unit) {
    val c = Kit.couleurs
    Aide(stringResource(R.string.alerte_forte), Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp))
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onRegler).heightIn(min = 48.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.regler_dans_telephone), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.accent)
        Spacer(Modifier.width(6.dp))
        Icon(Icones.Externe, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
    }
}

/**
 * « Me prévenir pour » (maquettes 46 et 47) : un interrupteur par rubrique de la source. « Notifications », en haut de
 * l'écran, les coupe tous d'un coup : ils restent alors grisés, avec leur choix gardé pour plus tard. En toucher un
 * fait venir un mot en bas de l'écran, avec « Allumer » (maquette 89) : rien ne change sans ce geste.
 */
@Composable
private fun MePrevenirPour(source: Source, reglages: Reglages, bandeau: SnackbarHostState) {
    val cloche = reglages.notifiee(source)
    val portee = rememberCoroutineScope()
    val coupees = stringResource(R.string.notifications_coupees_pour, source.nomCourt.texte())
    val allumer = stringResource(R.string.allumer)
    fun direCoupees() {
        portee.launch {
            // Un seul mot à la fois, même après plusieurs touchers.
            bandeau.currentSnackbarData?.dismiss()
            val r = bandeau.showSnackbar(coupees, actionLabel = allumer, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) reglages.changerCloche(source, true)
        }
    }
    TitreSection(stringResource(R.string.me_prevenir_pour))
    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
        source.rubriques.forEachIndexed { i, r ->
            if (i > 0) Separateur()
            val sousTitre = if (r == Rubrique.BULLETIN && source.bulletin != null) stringResource(source.bulletin) else stringResource(sousTitreRubrique(r))
            LigneInterrupteur(
                stringResource(titreRubrique(r)), reglages.prevenirPour(source, r),
                { if (cloche) reglages.changerPrevenirPour(source, r, it) else direCoupees() },
                modifier = if (cloche) Modifier else Modifier.alpha(GRISE),
                sousTitre = sousTitre,
            )
        }
    }
    Aide(
        stringResource(if (cloche) R.string.me_prevenir_pour_aide else R.string.me_prevenir_pour_coupee),
        Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp),
    )
}

/** L'opacité d'une ligne qui ne répond plus (Material 3 : 38 %). */
private const val GRISE = 0.38f

@StringRes
private fun titreRubrique(r: Rubrique): Int = when (r) {
    Rubrique.ANNONCES -> R.string.rubrique_annonces
    Rubrique.AGENDA -> R.string.rubrique_agenda
    Rubrique.CONSEIL -> R.string.rubrique_conseil
    Rubrique.ACTES -> R.string.rubrique_actes
    Rubrique.BULLETIN -> R.string.rubrique_bulletin
}

@StringRes
private fun sousTitreRubrique(r: Rubrique): Int = when (r) {
    Rubrique.ANNONCES -> R.string.rubrique_annonces_detail
    Rubrique.AGENDA -> R.string.rubrique_agenda_detail
    Rubrique.CONSEIL -> R.string.rubrique_conseil_detail
    Rubrique.ACTES -> R.string.rubrique_actes_detail
    Rubrique.BULLETIN -> R.string.rubrique_bulletin_detail
}
