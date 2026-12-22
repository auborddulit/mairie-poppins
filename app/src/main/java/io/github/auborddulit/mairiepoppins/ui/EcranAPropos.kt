package io.github.auborddulit.mairiepoppins.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.KitIcones
import io.github.auborddulit.kit.LigneReglage
import io.github.auborddulit.kit.Outfit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.BIBLIOTHEQUES
import io.github.auborddulit.mairiepoppins.BuildConfig
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Sources
import io.github.auborddulit.mairiepoppins.flux.sitesDesSources
import kotlinx.coroutines.launch
import io.github.auborddulit.kit.base.R as KitR

/** À propos (maquettes 08 et 09), au modèle du guide du kit (§ 8), avec la mention « non officielle ». */
@Composable
fun EcranAPropos(sitesDesSources: String, onRetour: () -> Unit, onQuoiDeNeuf: () -> Unit) {
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val portee = rememberCoroutineScope()
    val liens = LocalUriHandler.current
    val messageLien = stringResource(R.string.lien_impossible)
    val hoteAnnuaire = remember { sitesDesSources(listOf(Adresses.ANNUAIRE)) }
    fun ouvrirLien(adresse: String) {
        try {
            liens.openUri(adresse)
        } catch (_: Exception) {
            portee.launch { bandeau.showSnackbar(messageLien) }
        }
    }
    var bibliothequesOuvertes by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            EnTeteSecondaire(stringResource(KitR.string.kit_a_propos), onRetour)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                // 1. Icône, nom et signature
                Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(painterResource(R.drawable.ic_trait), contentDescription = null, tint = c.texte, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Light, color = c.texteSecondaire)) {
                                append(stringResource(R.string.nom_debut))
                            }
                            withStyle(SpanStyle(fontFamily = Outfit, fontWeight = FontWeight.Bold, color = c.accent)) {
                                append(stringResource(R.string.nom_fin))
                            }
                        },
                        fontSize = 28.sp,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.signature), style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic, color = c.texteSecondaire, textAlign = TextAlign.Center,
                    )
                }

                // Encadré « non officielle »
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.accentDoux).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(R.string.non_officielle_titre), style = MaterialTheme.typography.titleMedium, color = c.texteAccentDoux)
                    Text(stringResource(R.string.non_officielle_texte), style = MaterialTheme.typography.bodySmall, color = c.texteAccentDoux)
                    Text(stringResource(R.string.non_officielle_alertes), style = MaterialTheme.typography.bodySmall, color = c.texteAccentDoux)
                }
                Spacer(Modifier.height(12.dp))

                // 2. Version et « Quoi de neuf »
                Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                    LigneReglage(stringResource(KitR.string.kit_version), valeur = BuildConfig.VERSION_NAME, chevron = false)
                    Separateur()
                    LigneReglage(stringResource(KitR.string.kit_quoi_de_neuf), onClick = onQuoiDeNeuf)
                }

                // 3. Ce que l'appli envoie sur Internet
                TitreSection(stringResource(KitR.string.kit_envoi_internet))
                Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                    LigneEnvoi(stringResource(R.string.envoi_sources_titre), stringResource(R.string.envoi_sources_texte, sitesDesSources))
                    Separateur()
                    LigneEnvoi(stringResource(R.string.envoi_images_titre), stringResource(R.string.envoi_images_texte))
                    Separateur()
                    LigneEnvoi(stringResource(R.string.envoi_pages_titre), stringResource(R.string.envoi_pages_texte))
                    Separateur()
                    LigneEnvoi(stringResource(R.string.envoi_pdf_titre), stringResource(R.string.envoi_pdf_texte))
                    Separateur()
                    LigneEnvoi(stringResource(R.string.envoi_annuaire_titre), stringResource(R.string.envoi_annuaire_texte, hoteAnnuaire))
                    Separateur()
                    LigneEnvoi(stringResource(R.string.envoi_version_titre), stringResource(R.string.envoi_version_texte))
                }
                Aide(stringResource(R.string.envoi_ua), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
                Spacer(Modifier.height(12.dp))

                // 4. Licence, code source, auteur ; 5. bibliothèques (à repli)
                Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                    LigneReglage(
                        stringResource(KitR.string.kit_licence), valeur = stringResource(R.string.licence_valeur),
                        onClick = { ouvrirLien(Adresses.LICENCE) },
                    )
                    Separateur()
                    LigneReglage(
                        stringResource(KitR.string.kit_code_source), valeur = stringResource(R.string.code_source_valeur),
                        onClick = { ouvrirLien(Adresses.CODE_SOURCE) },
                    )
                    Separateur()
                    LigneReglage(stringResource(KitR.string.kit_auteur), valeur = stringResource(R.string.auteur_valeur), chevron = false)
                    Separateur()
                    // Licence Ouverte 2.0 : citer Service-Public.gouv.fr / DILA et l'adresse des données.
                    LigneReglage(
                        stringResource(R.string.donnees_annuaire_titre), sousTitre = stringResource(R.string.donnees_annuaire_texte),
                        onClick = { ouvrirLien(Adresses.ANNUAIRE_JEU) },
                    )
                    Separateur()
                    // Licence Ouverte (etalab-2.0) : citer « © Vigicrues » ; la hauteur vient de Hub'Eau.
                    LigneReglage(
                        stringResource(R.string.donnees_crues_titre), sousTitre = stringResource(R.string.donnees_crues_texte),
                        onClick = { ouvrirLien(Adresses.VIGICRUES) },
                    )
                    Separateur()
                    // Licence Ouverte : Météo des forêts (Météo-France) et carte d'accès aux massifs (préfecture).
                    LigneReglage(
                        stringResource(R.string.donnees_feux_titre), sousTitre = stringResource(R.string.donnees_feux_texte),
                        onClick = { ouvrirLien(Adresses.METEO_FORETS) },
                    )
                    Separateur()
                    // Licence Ouverte 2.0 : citer Météo-France (vigilance, par la fabrique flux-conflent).
                    LigneReglage(
                        stringResource(R.string.donnees_meteo_titre), sousTitre = stringResource(R.string.donnees_meteo_texte),
                        onClick = { Sources.VIGILANCE_66.site?.let { ouvrirLien(it) } },
                    )
                    Separateur()
                    LigneBibliotheques(bibliothequesOuvertes, onClick = { bibliothequesOuvertes = !bibliothequesOuvertes })
                    if (bibliothequesOuvertes) {
                        BIBLIOTHEQUES.forEach { b ->
                            Separateur()
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text(stringResource(b.nom), style = MaterialTheme.typography.bodyMedium, color = c.texte)
                                Text(stringResource(b.licence), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire)
                            }
                        }
                    }
                }

                // 6. Crédits
                Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.credits_icone), style = MaterialTheme.typography.labelSmall,
                        color = c.texteSecondaire, textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.credits_police), style = MaterialTheme.typography.labelSmall,
                        color = c.texteSecondaire, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Une connexion à Internet : vers qui, et pourquoi. */
@Composable
private fun LigneEnvoi(titre: String, texte: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titre, style = MaterialTheme.typography.bodyLarge, color = Kit.couleurs.texte)
        Text(texte, style = MaterialTheme.typography.bodySmall, color = Kit.couleurs.texteSecondaire)
    }
}

/** Ligne « Bibliothèques » qui ouvre ou ferme la liste. Le kit n'a pas (encore) de ligne à repli. */
@Composable
private fun LigneBibliotheques(ouverte: Boolean, onClick: () -> Unit) {
    val c = Kit.couleurs
    val etat = stringResource(if (ouverte) R.string.liste_ouverte else R.string.liste_fermee)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = etat }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(KitR.string.kit_bibliotheques), style = MaterialTheme.typography.bodyLarge, color = c.texte, modifier = Modifier.weight(1f))
        Text(
            BIBLIOTHEQUES.size.toString(), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
            modifier = Modifier.padding(start = 12.dp),
        )
        Icon(
            KitIcones.Chevron, contentDescription = null, tint = c.texteAttenue,
            modifier = Modifier.padding(start = 4.dp).size(22.dp).rotate(if (ouverte) 90f else 0f),
        )
    }
}
