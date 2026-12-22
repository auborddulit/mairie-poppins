package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.Separateur
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Reglages
import io.github.auborddulit.mairiepoppins.Visite
import io.github.auborddulit.mairiepoppins.flux.DateDuTitre
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Rubriques
import io.github.auborddulit.mairiepoppins.flux.Source
import java.time.Month
import java.time.format.TextStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clip

/**
 * Un document, avec la source qui l'a publié, son type (null : sous « Tous » seulement) et sa date : celle de la séance
 * ou de l'acte que donne le flux, sinon celle écrite dans son titre.
 */
data class DocumentDe(val source: Source, val document: Document) {
    val type: Rubrique? by lazy { Rubriques.typeDeDocument(document.reperes, document.categories, document.titre) }
    val dateDuTitre: DateDuTitre? by lazy { document.reperes.dateDuDocument ?: DateDuTitre.lire(document.titre) }
}

/** Les documents des sources suivies (hors alertes), du plus récent au plus ancien d'après le flux. */
fun documentsSuivis(memoire: Memoire, suivies: List<Source>): List<DocumentDe> =
    suivies.filter { it.genre != Genre.ALERTE }.flatMap { s -> memoire.documentsDe(s.id).map { DocumentDe(s, it) } }
        .sortedByDescending { it.document.date }

/** Les puces de l'onglet (maquettes 54 à 56) : Tous, puis les types. */
val TYPES_DE_DOCUMENTS = listOf(Rubrique.CONSEIL, Rubrique.ACTES, Rubrique.BULLETIN)

/** Le type choisi (null : tous), puis chaque mot cherché dans le titre, sans accents ni majuscules. */
fun chercher(documents: List<DocumentDe>, type: Rubrique?, recherche: String): List<DocumentDe> {
    val mots = Rubriques.simplifier(recherche).split(Regex("""\s+""")).filter { it.isNotEmpty() }
    return documents.filter { d ->
        (type == null || d.type == type) && Rubriques.simplifier(d.document.titre).let { t -> mots.all { it in t } }
    }
}

/** Par année du titre, la plus récente d'abord, puis « Sans date » (null) ; dans une année, d'après la date du titre. */
fun parAnnee(documents: List<DocumentDe>): List<Pair<Int?, List<DocumentDe>>> =
    documents.groupBy { it.dateDuTitre?.annee }.toList()
        .sortedWith(compareBy(nullsLast(reverseOrder<Int>())) { it.first })
        .map { (annee, liste) ->
            annee to liste.sortedWith(compareByDescending<DocumentDe, DateDuTitre?>(nullsFirst()) { it.dateDuTitre }.thenByDescending { it.document.date })
        }

/**
 * Ce que montre l'onglet : les nouveaux documents en tête (aucun pendant une recherche : chacun reste à sa place), puis
 * les autres par année.
 */
fun enTeteEtParAnnee(trouves: List<DocumentDe>, visite: Visite, recherche: String): Pair<List<DocumentDe>, List<Pair<Int?, List<DocumentDe>>>> {
    val nouveaux = if (recherche.isBlank()) documentsNouveaux(trouves, visite) else emptyList()
    val enTete = nouveaux.toSet()
    return nouveaux to parAnnee(trouves.filter { it !in enTete })
}

/**
 * Onglet Documents (maquettes 54 à 56 et 69) : recherche dans les titres, puces par type, groupes par année. Ce qui est
 * arrivé depuis la visite d'avant est réuni en tête, sous « Nouveau » (pendant une recherche, chaque document reste à sa
 * place, avec la pastille). Tirer vers le bas actualise.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranDocumentsSuivis(reglages: Reglages, onReglages: () -> Unit, modele: AccueilModele = viewModel()) {
    val etat by modele.etat.collectAsState()
    val pdfEnCours by modele.pdf.enCours.collectAsState()
    val pdfGardes by modele.pdf.gardes.collectAsState()
    val c = Kit.couleurs
    val bandeau = remember { SnackbarHostState() }
    val ouvrir = rememberOuvreurDeLiens(bandeau)
    SuiviPdf(modele.pdf, bandeau, onNavigateur = ouvrir::lien)
    var recherche by rememberSaveable { mutableStateOf("") }
    var typeChoisi by rememberSaveable { mutableStateOf<String?>(null) }
    var commune by rememberSaveable { mutableStateOf<String?>(null) }
    var listeOuverte by rememberSaveable { mutableStateOf(false) }
    val type = typeChoisi?.let { n -> Rubrique.entries.firstOrNull { it.name == n } }
    val l = langue()
    val visite = reglages.visiteDocuments
    // Avec 20 communes, il y a plus de 2 000 documents : rien n'est recalculé à chaque lettre tapée, sauf la recherche.
    val suivies = reglages.sourcesSuivies()
    val tous = remember(etat.memoire, suivies) { documentsSuivis(etat.memoire, suivies) }
    val proposees = remember(tous, suivies) { communesAyant(suivies, tous.map { it.source.id }) }
    val choisie = communeChoisie(commune, proposees)
    val trouves = remember(tous, type, recherche, choisie) { chercher(tous.filter { choisie == null || it.source.id == choisie.id }, type, recherche) }
    val (nouveaux, ranges) = remember(trouves, visite, recherche) { enTeteEtParAnnee(trouves, visite, recherche) }
    val groupes = listOfNotNull((stringResource(R.string.documents_nouveaux, nouveaux.size) to nouveaux).takeIf { nouveaux.isNotEmpty() }) +
        ranges.map { (annee, liste) -> (annee?.toString() ?: stringResource(R.string.documents_sans_date)) to liste }

    Box(Modifier.fillMaxSize().hautDOnglet()) {
        Column(Modifier.fillMaxSize()) {
            TitreOnglet(stringResource(R.string.onglet_documents), null, onReglages)
            Spacer(Modifier.height(8.dp))
            ChampRecherche(recherche, stringResource(R.string.documents_chercher)) { recherche = it }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                item { Puce(stringResource(R.string.filtre_tous), null, type == null) { typeChoisi = null } }
                items(TYPES_DE_DOCUMENTS) { r -> Puce(stringResource(nomDeType(r)), null, type == r) { typeChoisi = r.name } }
            }
            PullToRefreshBox(isRefreshing = etat.enCours, onRefresh = modele::verifier, modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Une liste « paresseuse » : seules les lignes à l'écran sont dessinées (lot 7).
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                    item { Column { BandeauHorsLigne(etat, modele::verifier) } }
                    if (tous.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.documents_onglet_aucun), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 24.dp),
                            )
                        }
                    } else {
                        // Le nombre de documents, et à droite la puce « Commune » (maquettes 80 et 81) : elle reste
                        // là même sans résultat, pour pouvoir revenir à « Toutes les communes ».
                        item {
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Aide(if (trouves.isEmpty()) "" else compte(trouves.size, type, recherche), Modifier.weight(1f).padding(start = 10.dp))
                                if (proposees.size > 1) PuceCommune(choisie) { listeOuverte = true }
                            }
                        }
                        if (trouves.isEmpty()) {
                            item { AucunResultat(recherche, type) }
                        } else {
                            // La phrase d'aide est en haut de la liste (maquette 87) : on la lit avant de toucher un document.
                            item { Aide(stringResource(R.string.pdf_au_toucher), Modifier.padding(start = 10.dp, end = 10.dp, bottom = 4.dp)) }
                            groupes.forEach { (titre, liste) ->
                                item { TitreSection(titre) }
                                itemsIndexed(liste) { i, d ->
                                    Column(Modifier.fillMaxWidth().clip(formeDeLigne(i, liste.size)).background(c.carte)) {
                                        if (i > 0) Separateur()
                                        val nom = d.source.nomCourt.texte()
                                        val jour = d.dateDuTitre?.takeIf { it.jour != null && it.mois != null }?.let { t ->
                                            stringResource(R.string.document_jour, t.jour!!, Month.of(t.mois!!).getDisplayName(TextStyle.SHORT, l))
                                        }
                                        LignePdf(
                                            d.document.titre, if (jour != null) stringResource(R.string.document_detail, nom, jour) else nom,
                                            pdfEnCours == d.document.adresse, pdfEnCours == null, nouveau = d.document.estNouveau(visite),
                                            garde = modele.pdf.estGarde(d.document.adresse, pdfGardes),
                                        ) { modele.pdf.ouvrir(d.document.adresse) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (listeOuverte) {
            ListeCommunes(proposees, choisie, onChoisir = { commune = it?.id; listeOuverte = false }, onFermer = { listeOuverte = false })
        }
        SnackbarHost(bandeau, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Le coin d'une ligne dans un groupe dessiné ligne par ligne : arrondi en haut de la première, en bas de la dernière. */
internal fun formeDeLigne(rang: Int, nombre: Int): RoundedCornerShape {
    val haut = if (rang == 0) 16.dp else 0.dp
    val bas = if (rang == nombre - 1) 16.dp else 0.dp
    return RoundedCornerShape(topStart = haut, topEnd = haut, bottomEnd = bas, bottomStart = bas)
}

private fun nomDeType(r: Rubrique): Int = when (r) {
    Rubrique.CONSEIL -> R.string.type_conseil
    Rubrique.ACTES -> R.string.type_actes
    else -> R.string.type_bulletins
}

/** « Conseil · 18 documents », « 3 documents pour « fulla » », « 56 documents ». */
@Composable
private fun compte(n: Int, type: Rubrique?, recherche: String): String {
    val documents = pluralStringResource(R.plurals.documents_nombre, n, n)
    val avecRecherche = if (recherche.isBlank()) documents else stringResource(R.string.documents_pour, documents, recherche.trim())
    return if (type == null) avecRecherche else stringResource(R.string.documents_du_type, stringResource(nomDeType(type)), avecRecherche)
}

/** Recherche sans résultat (maquette 56). */
@Composable
private fun AucunResultat(recherche: String, type: Rubrique?) {
    val c = Kit.couleurs
    Column(Modifier.fillMaxWidth().padding(vertical = 56.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Loupe, contentDescription = null, tint = c.texteAttenue, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        val titre = if (recherche.isBlank()) stringResource(R.string.documents_aucun_du_type, stringResource(nomDeType(type ?: Rubrique.ACTES)))
        else stringResource(R.string.documents_aucun_pour, recherche.trim())
        Text(titre, style = MaterialTheme.typography.titleMedium, color = c.texte, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.documents_recherche_aide), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire, textAlign = TextAlign.Center)
    }
}

