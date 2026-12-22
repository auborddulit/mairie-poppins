package io.github.auborddulit.mairiepoppins.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.BoutonSecondaire
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.LigneInterrupteur
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.maj.Ennui
import io.github.auborddulit.mairiepoppins.maj.Etape
import io.github.auborddulit.mairiepoppins.maj.EtatMiseAJour
import io.github.auborddulit.mairiepoppins.maj.NouvelleVersion
import io.github.auborddulit.mairiepoppins.maj.Provenance
import io.github.auborddulit.mairiepoppins.maj.Versions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** La carte du Fil (maquette 92), au gabarit de celle des notifications : « Voir » ouvre l'écran, rien n'est encore téléchargé. */
@Composable
internal fun CarteNouvelleVersion(version: NouvelleVersion, onVoir: () -> Unit, onPlusTard: () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.carte).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.accentDoux), contentAlignment = Alignment.Center) {
                Icon(Icones.Telecharger, contentDescription = null, tint = c.texteAccentDoux, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.version_carte_titre), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium, color = c.texte,
                )
                Text(
                    stringResource(R.string.version_carte_texte, version.numero, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onPlusTard) {
                Text(stringResource(R.string.version_plus_tard), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            Spacer(Modifier.width(4.dp))
            Button(onClick = onVoir, colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.surAccent)) {
                Text(stringResource(R.string.version_voir), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * « Nouvelle version » (maquettes 93 à 96) : ce qui change depuis la version du téléphone, puis « Mettre à jour »,
 * « Plus tard » et « Ignorer cette version ». Quitter l'écran n'arrête pas un téléchargement ; « Annuler », si.
 */
@Composable
fun EcranNouvelleVersion(onRetour: () -> Unit) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val miseAJour = Services.de(contexte).miseAJour
    val etat by miseAJour.etat.collectAsState()
    val version = etat.nouvelle
    val etape = etat.etape
    LifecycleResumeEffect(Unit) {
        miseAJour.auRetour()
        onPauseOrDispose { }
    }
    // Android veut une confirmation : sa fenêtre s'ouvre toute seule une fois, quand l'écran est devant.
    val cycle = LocalLifecycleOwner.current
    LaunchedEffect(etape) {
        if (etape is Etape.Confirmation && !etape.montree) {
            cycle.withResumed {
                miseAJour.confirmationMontree()
                ouvrir(contexte, etape.demande)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(R.string.version_titre), onRetour)
        if (version == null) {
            Aide(stringResource(R.string.version_a_jour), Modifier.padding(horizontal = 26.dp, vertical = 16.dp))
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(Modifier.padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texte, modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.version_nom, version.numero), style = MaterialTheme.typography.titleMedium, color = c.texte)
                    Text(details(version), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                }
            }
            CeQuiChange(version)
            Spacer(Modifier.height(16.dp))
            when (etape) {
                Etape.Proposee -> Aide(stringResource(R.string.version_aide), Modifier.padding(horizontal = 10.dp))
                Etape.Autorisation -> Encadre(stringResource(R.string.version_accord_titre), stringResource(R.string.version_accord_texte))
                is Etape.Telechargement -> {
                    EnTelechargement(etape)
                    Aide(stringResource(R.string.version_fermeture), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
                }
                Etape.Installation -> {
                    EnInstallation()
                    Aide(stringResource(R.string.version_fermeture), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
                }
                is Etape.Confirmation -> Encadre(stringResource(R.string.version_confirmation_titre), stringResource(R.string.version_confirmation_texte))
                is Etape.Arretee -> Bandeau(
                    if (etape.ennui == Ennui.HORS_LIGNE) Icones.HorsLigne else Icones.Alerte,
                    stringResource(titre(etape.ennui)), stringResource(texte(etape.ennui)), onReessayer = null, annonce = true,
                    teinte = if (etape.ennui == Ennui.HORS_LIGNE) c.texte else c.erreur,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        fun plusTard() {
            miseAJour.plusTard()
            onRetour()
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (etape) {
                Etape.Proposee -> {
                    BoutonPrincipal(stringResource(R.string.version_mettre_a_jour), miseAJour::mettreAJour)
                    DeuxBoutons(
                        stringResource(R.string.version_plus_tard), ::plusTard,
                        stringResource(R.string.version_ignorer), { miseAJour.ignorer(); onRetour() },
                    )
                }
                Etape.Autorisation -> {
                    BoutonPrincipal(stringResource(R.string.version_ouvrir_reglages), { ouvrirReglagesInstallation(contexte) })
                    BoutonSecondaire(stringResource(R.string.version_plus_tard), ::plusTard)
                }
                is Etape.Telechargement -> BoutonSecondaire(stringResource(R.string.version_annuler), miseAJour::annuler)
                Etape.Installation -> Unit
                is Etape.Confirmation -> {
                    BoutonPrincipal(stringResource(R.string.version_continuer), { ouvrir(contexte, etape.demande) })
                    BoutonSecondaire(stringResource(R.string.version_annuler), miseAJour::annuler)
                }
                is Etape.Arretee -> {
                    BoutonPrincipal(stringResource(R.string.reessayer), miseAJour::mettreAJour)
                    BoutonSecondaire(stringResource(R.string.version_plus_tard), ::plusTard)
                }
            }
        }
    }
}

/** « 22 décembre · 2,4 Mo · tu as la 0.1.62 ». */
@Composable
private fun details(version: NouvelleVersion): String {
    val date = version.publieeLe?.let { jourEtMoisEntier(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate(), LocalDate.now()) }
    val taille = stringResource(R.string.version_mo, enMo(version.taille))
    val actuelle = stringResource(R.string.version_actuelle, BuildConfig.VERSION_NAME)
    return listOfNotNull(date, taille, actuelle).joinToString(" · ")
}

/** Une taille en mégaoctets, avec un chiffre après la virgule, à la façon de la langue (« 2,4 »). */
@Composable
private fun enMo(octets: Long): String = String.format(langue(), "%.1f", octets / 1_000_000.0)

/** Les lignes du journal que la version du téléphone n'a pas, dans la langue de l'appli. */
@Composable
private fun CeQuiChange(version: NouvelleVersion) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val enFrancais = langue().language == "fr"
    val lignes by produceState<List<String>?>(null, version, enFrancais) {
        value = withContext(Dispatchers.IO) {
            val journal = runCatching { contexte.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrDefault("")
            Versions.nouveautes(version.notes, journal, enFrancais)
        }
    }
    val liste = lignes ?: return
    TitreSection(stringResource(R.string.version_ce_qui_change))
    Carte(espacement = 10.dp) {
        if (liste.isEmpty()) Text(stringResource(R.string.version_sans_detail), style = MaterialTheme.typography.bodyMedium, color = c.texte)
        liste.forEach { ligne ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(c.accent))
                Text(ligne, style = MaterialTheme.typography.bodyMedium, color = c.texte)
            }
        }
    }
}

@Composable
private fun EnTelechargement(etape: Etape.Telechargement) {
    val c = Kit.couleurs
    Carte {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.pdf_telechargement), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                stringResource(R.string.version_progres, enMo(etape.recus), enMo(etape.total)),
                style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
            )
        }
        LinearProgressIndicator(
            progress = { if (etape.total > 0) (etape.recus.toFloat() / etape.total).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth(), color = c.accent, trackColor = c.separateur,
        )
    }
}

@Composable
private fun EnInstallation() {
    val c = Kit.couleurs
    Carte {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.version_installation), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = c.texte,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            CircularProgressIndicator(Modifier.size(24.dp), color = c.accent, strokeWidth = 2.5.dp)
        }
    }
}

/** Ce qu'Android attend de la personne, sur fond d'accent doux. */
@Composable
private fun Encadre(titre: String, texte: String) {
    val c = Kit.couleurs
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.accentDoux).padding(16.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(titre, style = MaterialTheme.typography.titleMedium, color = c.texteAccentDoux)
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = c.texteAccentDoux)
    }
}

/** Deux boutons côte à côte ; l'un sous l'autre avec de grands textes, pour ne pas couper « Ignorer cette version ». */
@Composable
private fun DeuxBoutons(premier: String, onPremier: () -> Unit, second: String, onSecond: () -> Unit) {
    if (LocalDensity.current.fontScale > 1.1f) {
        BoutonSecondaire(premier, onPremier)
        BoutonSecondaire(second, onSecond)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BoutonSecondaire(premier, onPremier, Modifier.weight(0.8f))
            BoutonSecondaire(second, onSecond, Modifier.weight(1f))
        }
    }
}

private fun titre(ennui: Ennui): Int = when (ennui) {
    Ennui.HORS_LIGNE -> R.string.pas_de_connexion
    Ennui.SITE_MUET -> R.string.version_muet_titre
    Ennui.LIMITE -> R.string.version_limite_titre
    Ennui.PLACE -> R.string.version_place_titre
    Ennui.FICHIER_REFUSE, Ennui.INSTALLATION -> R.string.version_arretee_titre
}

private fun texte(ennui: Ennui): Int = when (ennui) {
    Ennui.HORS_LIGNE -> R.string.version_hors_ligne_texte
    Ennui.SITE_MUET -> R.string.version_muet_texte
    Ennui.LIMITE -> R.string.version_limite_texte
    Ennui.PLACE -> R.string.version_place_texte
    Ennui.FICHIER_REFUSE -> R.string.version_refusee_texte
    Ennui.INSTALLATION -> R.string.version_installation_ratee_texte
}

/** L'écran d'Android « Installer des applis inconnues », pour cette appli. */
private fun ouvrirReglagesInstallation(contexte: Context) =
    ouvrir(contexte, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${contexte.packageName}".toUri()))

private fun ouvrir(contexte: Context, intention: Intent) {
    runCatching { contexte.startActivity(intention) }
}

// ----- Réglages → « L'appli » (maquettes 97 et 98)

/** « Mise à jour de l'appli » (« Rechercher », ou « Voir » quand une version est là), puis l'interrupteur de la recherche automatique. */
@Composable
internal fun LignesMiseAJour(onNouvelleVersion: () -> Unit) {
    val c = Kit.couleurs
    val miseAJour = Services.de(LocalContext.current).miseAJour
    if (!miseAJour.possible) return
    val etat by miseAJour.etat.collectAsState()
    val portee = rememberCoroutineScope()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.version_reglage), style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(
                resultat(etat), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        when {
            etat.rechercheEnCours -> CircularProgressIndicator(Modifier.padding(horizontal = 16.dp).size(24.dp), color = c.accent, strokeWidth = 2.5.dp)
            // Trouvée un autre jour : il y en a peut-être une plus récente, « Rechercher » le dira avant de l'ouvrir.
            etat.nouvelle != null && jour(etat.chercheeLe, System.currentTimeMillis()) == Jour.AUJOURDHUI -> TextButton(onClick = onNouvelleVersion) {
                Text(stringResource(R.string.version_voir), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
            else -> TextButton(onClick = { portee.launch { if (miseAJour.rechercher()) onNouvelleVersion() } }) {
                Text(stringResource(R.string.version_rechercher), style = MaterialTheme.typography.labelLarge, color = c.accent)
            }
        }
    }
    Separateur()
    LigneInterrupteur(
        stringResource(R.string.version_automatique), etat.automatique, miseAJour::changerAutomatique,
        sousTitre = stringResource(R.string.version_automatique_texte),
    )
    Separateur()
}

/** Ce qu'a donné la dernière recherche. « Tu as la dernière version » ne vaut que le jour même : après, sa date. */
@Composable
private fun resultat(etat: EtatMiseAJour): String {
    val maintenant = System.currentTimeMillis()
    val nouvelle = etat.nouvelle
    return when {
        etat.rechercheEnCours -> stringResource(R.string.version_recherche_en_cours)
        nouvelle != null -> stringResource(R.string.version_disponible, nouvelle.numero)
        etat.rechercheRatee != null -> stringResource(titre(etat.rechercheRatee))
        etat.chercheeLe == 0L -> stringResource(R.string.version_jamais_cherchee)
        jour(etat.chercheeLe, maintenant) == Jour.AUJOURDHUI -> stringResource(R.string.version_a_jour)
        else -> stringResource(R.string.version_cherchee_le, dateCourte(etat.chercheeLe, maintenant))
    }
}

/** Sous la carte « L'appli » : d'où viennent les nouvelles versions, et pourquoi rien n'est automatique avec Obtainium. */
@Composable
internal fun AideMiseAJour() {
    val miseAJour = Services.de(LocalContext.current).miseAJour
    val provenance = miseAJour.provenance
    val texte = when {
        !miseAJour.possible -> stringResource(R.string.version_essai)
        provenance is Provenance.Magasin && provenance.nom != null -> stringResource(R.string.version_magasin, provenance.nom)
        provenance is Provenance.Magasin -> stringResource(R.string.version_magasin_inconnu)
        else -> stringResource(R.string.version_origine)
    }
    Aide(texte, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
}
