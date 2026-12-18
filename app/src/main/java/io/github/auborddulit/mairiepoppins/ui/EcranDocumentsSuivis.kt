package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Source

/** Un document, avec la source qui l'a publié. */
data class DocumentDe(val source: Source, val document: Document)

/** Les documents des sources suivies (hors alertes), du plus récent au plus ancien. */
fun documentsSuivis(memoire: Memoire, suivies: List<Source>): List<DocumentDe> =
    suivies.filter { it.genre != Genre.ALERTE }.flatMap { s -> memoire.documentsDe(s.id).map { DocumentDe(s, it) } }
        .sortedByDescending { it.document.date }

/**
 * Onglet Documents (maquette 53), en attendant la recherche et le tri par type : tous les documents des sources
 * suivies. Un toucher télécharge le PDF et l'ouvre.
 */
@Composable
fun EcranDocumentsSuivis(reglages: Reglages, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val pdfEnCours by modele.pdf.enCours.collectAsState()
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val ouvrir = rememberOuvreurDeLiens(bandeau)
    val maintenant = remember(etat.memoire) { System.currentTimeMillis() }
    SuiviPdf(modele.pdf, bandeau, onNavigateur = ouvrir::lien)
    val documents = documentsSuivis(etat.memoire, reglages.sourcesSuivies())

    Box(Modifier.fillMaxSize().hautDOnglet()) {
        Column(Modifier.fillMaxSize()) {
            TitreOnglet(stringResource(R.string.onglet_documents), stringResource(R.string.documents_onglet_intro))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(12.dp))
                if (documents.isEmpty()) {
                    Text(
                        stringResource(R.string.documents_onglet_aucun), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 24.dp),
                    )
                } else {
                    Carte(interieur = PaddingValues(0.dp), espacement = 0.dp) {
                        documents.forEachIndexed { i, (s, d) ->
                            if (i > 0) Separateur()
                            LignePdf(
                                d.titre, stringResource(R.string.document_detail, stringResource(s.nomCourt), dateDeDocument(d.date, maintenant)),
                                pdfEnCours == d.adresse, pdfEnCours == null,
                            ) { modele.pdf.ouvrir(d.adresse) }
                        }
                    }
                    Aide(stringResource(R.string.pdf_au_toucher), Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** « aujourd'hui », « hier » ou « 12 déc. ». */
@Composable
private fun dateDeDocument(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.document_aujourdhui)
    Jour.HIER -> stringResource(R.string.document_hier)
    else -> dateCourte(ms, maintenant)
}
