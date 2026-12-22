package io.github.auborddulit.mairiepoppins.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.BoutonPrincipal
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneInterrupteur
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.TypeAlerte
import io.github.auborddulit.mairiepoppins.notif.Notifications
import io.github.auborddulit.mairiepoppins.notif.TravailVerification
import io.github.auborddulit.kit.base.R as KitR

private const val ETAPES = 3

/** La place de « Passer » et de sa phrase : sans eux, le bouton principal reste au même endroit d'une étape à l'autre. */
internal val SOUS_LE_BOUTON = 76.dp

/**
 * L'accompagnement de la première ouverture (maquettes 99 à 101 et 103) : la commune, les alertes, les notifications.
 * Rien n'est enregistré avant la fin de la dernière étape : quitter en route ne change rien.
 * [onQuitter] : on revoit ses choix depuis Réglages (déjà remplis) ; absent à la première ouverture.
 */
@Composable
fun Accompagnement(reglages: Reglages, onQuitter: (() -> Unit)? = null) {
    val contexte = LocalContext.current
    val revoir = onQuitter != null
    var etape by rememberSaveable { mutableIntStateOf(1) }
    // Seulement ce qu'on a touché : le reste garde sa valeur de départ, même si le catalogue arrive en route.
    var touches by rememberSaveable { mutableStateOf(mapOf<String, Boolean>()) }
    fun choisie(s: Source): Boolean = touches[s.id] ?: if (revoir) reglages.suivie(s) else s.genre == Genre.ALERTE

    fun terminer() {
        if (onQuitter == null) {
            val (alertes, autres) = Sources.toutes.partition { it.genre == Genre.ALERTE }
            reglages.choisirAuDepart(autres.filter(::choisie).ids(), alertes.filterNot(::choisie).ids())
        } else if (reglages.revoirLesChoix(touches)) {
            // Une commune ou une alerte de plus : ses annonces arrivent tout de suite dans le Fil.
            TravailVerification.maintenant(contexte)
        }
        // La question des notifications a eu sa réponse : la carte du Fil ne la repose pas.
        reglages.oublierCarteNotifications()
        onQuitter?.invoke()
    }

    val precedente = { etape-- ; Unit }
    BackHandler(enabled = etape > 1) { precedente() }

    Box(Modifier.fillMaxSize().background(Kit.couleurs.fond)) {
        Fondu("etape-$etape") {
            when (etape) {
                1 -> {
                    val mairies = Sources.toutes.filter { it.genre == Genre.MAIRIE }
                    EtapeCommune(
                        choisies = mairies.filter(::choisie).ids(),
                        onChange = { id, oui -> touches = touches + (id to oui) },
                        onContinuer = { etape = 2 },
                        onPasser = if (revoir) null else ({
                            touches = touches - mairies.ids()
                            etape = 2
                        }),
                        onRetour = onQuitter,
                    )
                }
                2 -> EtapeAlertes(::choisie, { s, oui -> touches = touches + (s.id to oui) }, onContinuer = { etape = 3 }, onRetour = precedente)
                else -> EtapeNotifications(revoir, onTerminer = ::terminer, onRetour = precedente)
            }
        }
    }
}

private fun List<Source>.ids(): Set<String> = map { it.id }.toSet()

/** « Quelles alertes ? » (maquette 100) : un interrupteur par alerte connue, toutes allumées à la première ouverture. */
@Composable
private fun EtapeAlertes(choisie: (Source) -> Boolean, onChange: (Source, Boolean) -> Unit, onContinuer: () -> Unit, onRetour: () -> Unit) {
    CadreEtape(
        etape = 2, onRetour = onRetour,
        bas = {
            BoutonPrincipal(stringResource(R.string.depart_continuer), onClick = onContinuer)
            Spacer(Modifier.height(SOUS_LE_BOUTON))
        },
    ) {
        TeteEtape(stringResource(R.string.depart_alertes_titre), stringResource(R.string.depart_alertes_texte)) { RondEtape(Icones.Alerte) }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                Sources.toutes.filter { it.genre == Genre.ALERTE }.forEachIndexed { i, s ->
                    if (i > 0) Separateur()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icones.pour(s), contentDescription = null, tint = Kit.couleurs.texte, modifier = Modifier.padding(start = 16.dp))
                        LigneInterrupteur(nomDAlerte(s), choisie(s), { onChange(s, it) }, Modifier.weight(1f).heightIn(min = 72.dp), precisionDAlerte(s))
                    }
                }
            }
            Aide(stringResource(R.string.depart_alertes_aide), Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 16.dp))
        }
    }
}

/** Le nom court et sans département des trois alertes connues ; celui du catalogue pour une alerte à venir. */
@Composable
private fun nomDAlerte(s: Source): String = when (s.alerte) {
    TypeAlerte.METEO -> stringResource(R.string.source_meteo)
    TypeAlerte.CRUES -> stringResource(R.string.source_crues_tet)
    TypeAlerte.FEUX -> stringResource(R.string.source_feux)
    null -> s.nom.texte()
}

@Composable
private fun precisionDAlerte(s: Source): String? = when (s.alerte) {
    TypeAlerte.METEO -> stringResource(R.string.depart_meteo)
    TypeAlerte.CRUES -> stringResource(R.string.depart_crues)
    TypeAlerte.FEUX -> stringResource(R.string.depart_feux)
    null -> null
}

/**
 * « Te prévenir ? » (maquettes 101 et 103) : ce que l'appli enverra, puis la demande d'Android (Android 13 et plus).
 * Déjà autorisées (toujours le cas avant Android 13, sauf si on les a coupées) : il n'y a qu'à terminer.
 */
@Composable
private fun EtapeNotifications(revoir: Boolean, onTerminer: () -> Unit, onRetour: () -> Unit) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val activite = LocalActivity.current
    // Relu à chaque retour sur l'écran : on a pu les autoriser dans les réglages du téléphone.
    var autorisees by remember { mutableStateOf(Notifications.autorisees(contexte)) }
    LifecycleResumeEffect(Unit) {
        autorisees = Notifications.autorisees(contexte)
        onPauseOrDispose { }
    }
    var expliquerAvant by rememberSaveable { mutableStateOf(false) }
    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        autorisees = Notifications.autorisees(contexte)
        // Refusées pour de bon auparavant : Android ne montre plus sa fenêtre, il ne reste que les réglages du téléphone.
        if (revoir && !autorisees && !expliquerAvant && !demandeEncorePossible(activite)) ouvrirReglagesNotifications(contexte)
        else onTerminer()
    }
    fun autoriser() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            expliquerAvant = demandeEncorePossible(activite)
            demande.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ouvrirReglagesNotifications(contexte)
        }
    }

    CadreEtape(
        etape = 3, onRetour = onRetour,
        bas = {
            if (autorisees) {
                BoutonPrincipal(stringResource(R.string.depart_terminer), onClick = onTerminer)
                Spacer(Modifier.height(SOUS_LE_BOUTON))
            } else {
                BoutonPrincipal(stringResource(R.string.depart_autoriser), onClick = ::autoriser)
                SecondChoix(stringResource(R.string.depart_pas_maintenant), onTerminer)
                if (Notifications.permissionADemander) {
                    Aide(stringResource(R.string.depart_android_confirme), Modifier.padding(top = 4.dp, bottom = 4.dp))
                }
            }
        },
    ) {
        TeteEtape(stringResource(R.string.depart_notifications_titre), stringResource(R.string.depart_notifications_texte)) { RondEtape(Icones.Cloche) }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                LigneDExplication(Icones.Horloge, stringResource(R.string.depart_quatre_fois), stringResource(R.string.depart_heures))
                Separateur()
                LigneDExplication(Icones.Mairie, stringResource(R.string.depart_par_commune), stringResource(R.string.depart_par_commune_texte))
                Separateur()
                LigneDExplication(Icones.ClocheCoupee, stringResource(R.string.depart_anciennes), stringResource(R.string.depart_anciennes_texte))
            }
            if (autorisees) {
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.accentDoux).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Coche, contentDescription = null, tint = c.texteAccentDoux)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.depart_deja_autorisees), style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium, color = c.texteAccentDoux,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Android montrera encore sa fenêtre après un premier refus ; faux aussi quand rien n'a encore été demandé. */
private fun demandeEncorePossible(activite: Activity?): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        activite?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true

/** Une ligne qui explique, sans rien à toucher. */
@Composable
private fun LigneDExplication(icone: ImageVector, titre: String, texte: String) {
    val c = Kit.couleurs
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = c.texte)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, color = c.texte)
            Text(texte, style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
        }
    }
}

/** Le cadre d'une étape : où on en est, le contenu qui défile, et les boutons ([bas]) qui restent en place. */
@Composable
internal fun CadreEtape(etape: Int, onRetour: (() -> Unit)?, bas: @Composable ColumnScope.() -> Unit, contenu: @Composable ColumnScope.() -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, end = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (onRetour != null) {
                    IconButton(onClick = onRetour) { Icon(KitIcones.Retour, contentDescription = stringResource(KitR.string.kit_retour), tint = c.texte) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(ETAPES) { i -> Box(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(if (i < etape) c.accent else c.separateur)) }
            }
            val dit = stringResource(R.string.depart_etape_dite, etape, ETAPES)
            Text(
                stringResource(R.string.depart_etape, etape, ETAPES), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire,
                textAlign = TextAlign.End, modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = dit },
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), content = contenu)
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, content = bas,
        )
    }
}

/** Le haut d'une étape : une image, une question, une phrase. */
@Composable
internal fun TeteEtape(titre: String, texte: String, image: @Composable () -> Unit) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        image()
        Spacer(Modifier.height(16.dp))
        Text(
            titre, style = MaterialTheme.typography.headlineSmall, color = c.texte, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(texte, style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RondEtape(icone: ImageVector) {
    val c = Kit.couleurs
    Box(Modifier.size(52.dp).clip(CircleShape).background(c.accentDoux), contentAlignment = Alignment.Center) {
        Icon(icone, contentDescription = null, tint = c.texteAccentDoux, modifier = Modifier.size(28.dp))
    }
}

/** Le second choix, sous le bouton principal (« Passer pour l'instant », « Pas maintenant »). */
@Composable
internal fun SecondChoix(texte: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(top = 4.dp)) {
        Text(texte, style = MaterialTheme.typography.labelLarge, color = Kit.couleurs.accent)
    }
}
