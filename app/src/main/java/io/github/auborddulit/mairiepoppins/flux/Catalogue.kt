package io.github.auborddulit.mairiepoppins.flux

import io.github.auborddulit.mairiepoppins.Adresses
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Le catalogue des flux de flux-conflent (docs/demandes-flux-conflent.md, § 7) : une source par commune, qui réunit
 * ses flux fabriqués et ses vrais flux RSS. Une commune ajoutée au catalogue arrive sans nouvelle version de l'appli.
 */
@Serializable
data class CatalogueLu(val version: Int, val sources: List<SourceDuCatalogue> = emptyList())

@Serializable
data class SourceDuCatalogue(
    val id: String,
    val nom: String,
    @SerialName("nom_court") val nomCourt: String? = null,
    val genre: String,
    val alerte: String? = null,
    val insee: String? = null,
    val annuaire: String? = null,
    val site: String? = null,
    val flux: List<FluxDuCatalogue> = emptyList(),
)

@Serializable
data class FluxDuCatalogue(val adresse: String, val rubriques: List<String> = emptyList(), val fabrique: Boolean = false)

object Catalogue {
    /** La seule version du format que l'appli sait lire. */
    const val VERSION = 1

    /** Relu au plus une fois par semaine (cahier des charges, § 6). */
    const val DELAI: Long = 7L * 24 * 3600 * 1000

    private val json = Json { ignoreUnknownKeys = true }

    /** Les sources du catalogue ; null s'il est illisible ou d'une autre version. */
    fun lire(texte: String): List<Source>? {
        val lu = runCatching { json.decodeFromString<CatalogueLu>(texte) }.getOrNull() ?: return null
        if (lu.version != VERSION) return null
        return lu.sources.mapNotNull(::source).distinctBy { it.id }.takeIf { it.isNotEmpty() }
    }

    /**
     * Une source du catalogue. Une source déjà écrite dans l'appli garde son nom traduit, son icône et ses réglages
     * de départ, et prend ses flux dans le catalogue. Un genre ou une alerte inconnus, ou aucun flux : ignorée.
     */
    internal fun source(c: SourceDuCatalogue): Source? {
        val genre = when (c.genre) {
            "alerte" -> Genre.ALERTE
            "intercommunalite" -> Genre.INTERCOMMUNALITE
            "territoire" -> Genre.TERRITOIRE
            "mairie" -> Genre.MAIRIE
            else -> return null
        }
        val alerte = when (c.alerte) {
            "meteo" -> TypeAlerte.METEO
            "crues" -> TypeAlerte.CRUES
            "feux" -> TypeAlerte.FEUX
            null -> null
            else -> return null
        }
        if (genre == Genre.ALERTE && alerte == null) return null
        if (!Regex("""[a-z0-9-]+""").matches(c.id)) return null
        val flux = c.flux.filter { it.adresse.startsWith("https://") }
        // Un flux qui ne donne que des documents va dans « Documents publiés » ; les autres donnent des annonces.
        val (documents, annonces) = flux.partition { it.rubriques.isNotEmpty() && it.rubriques.all { r -> r == "documents" } }
        if (annonces.isEmpty() && documents.isEmpty()) return null
        val ecrite = Sources.ECRITES.firstOrNull { it.id == c.id }
        val rubriques = if (genre == Genre.ALERTE) listOf(Rubrique.ANNONCES) else rubriques(flux.flatMap { it.rubriques })
        val adresses = annonces.map { it.adresse }
        val base = ecrite ?: Source(
            id = c.id, nom = Libelle.Brut(c.nom), nomCourt = Libelle.Brut(c.nomCourt ?: c.nom), genre = genre,
            adresseFlux = null, site = c.site, annuaire = c.annuaire, alerte = alerte, insee = c.insee,
        )
        return base.copy(
            adresseFlux = adresses.firstOrNull(), autresFlux = adresses.drop(1), adressesDocuments = documents.map { it.adresse },
            site = base.site ?: c.site, annuaire = base.annuaire ?: c.annuaire, insee = base.insee ?: c.insee,
            rubriques = if (ecrite?.rubriques?.size == Rubrique.entries.size) ecrite.rubriques else rubriques,
        )
    }

    /** Les rubriques de « Me prévenir pour » d'après celles des flux ; les documents donnent conseil, actes et bulletin. */
    internal fun rubriques(duCatalogue: List<String>): List<Rubrique> {
        val r = buildSet {
            if ("annonces" in duCatalogue || "alertes" in duCatalogue) add(Rubrique.ANNONCES)
            if ("agenda" in duCatalogue) add(Rubrique.AGENDA)
            if ("documents" in duCatalogue) addAll(listOf(Rubrique.CONSEIL, Rubrique.ACTES, Rubrique.BULLETIN))
        }
        return Rubrique.entries.filter { it in r }.ifEmpty { listOf(Rubrique.ANNONCES) }
    }
}

/** Ce qu'a donné la dernière tentative de lire le catalogue en ligne. */
enum class EtatCatalogue { JAMAIS_ESSAYE, LU, INJOIGNABLE }

/**
 * Le catalogue gardé sur le téléphone ([fichier]) et relu en ligne au plus une fois par semaine. Sans lui, l'appli
 * ne connaît que les six sources écrites ([Sources.ECRITES]).
 */
class CatalogueLocal(
    private val fichier: File,
    private val telechargeur: Telechargeur,
    private val adresse: String = Adresses.CATALOGUE,
    private val horloge: () -> Long = System::currentTimeMillis,
) {
    @Volatile
    var etat: EtatCatalogue = EtatCatalogue.JAMAIS_ESSAYE
        private set

    /** Reprend le catalogue gardé sur le téléphone, s'il y en a un. */
    fun charger() {
        val texte = runCatching { fichier.readText() }.getOrNull() ?: return
        Catalogue.lire(texte)?.let(Sources::utiliser)
    }

    /**
     * Le relit en ligne s'il date de plus d'une semaine, ou s'il n'a jamais été lu ; [force] : tout de suite.
     * Une seule lecture à la fois : l'ouverture de l'appli, l'écran Sources et les vérifications peuvent la demander ensemble.
     */
    @Synchronized
    fun mettreAJour(force: Boolean = false): Boolean {
        val age = if (fichier.exists()) horloge() - fichier.lastModified() else Long.MAX_VALUE
        if (!force && age in 0 until Catalogue.DELAI) return true
        val r = telechargeur.telecharger(adresse) as? Reponse.Recue
        val sources = r?.let { Catalogue.lire(it.octets.decodeToString()) }
        if (sources == null) {
            etat = EtatCatalogue.INJOIGNABLE
            return false
        }
        fichier.parentFile?.mkdirs()
        val provisoire = File(fichier.path + ".tmp")
        provisoire.writeBytes(r.octets)
        provisoire.renameTo(fichier)
        fichier.setLastModified(horloge())
        Sources.utiliser(sources)
        etat = EtatCatalogue.LU
        return true
    }
}
