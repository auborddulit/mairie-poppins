package io.github.auborddulit.mairiepoppins.maj

import io.github.auborddulit.mairiepoppins.JournalDesChangements
import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Ce que l'API de GitHub dit d'une version publiée (« release »). Seulement ce que l'appli utilise. */
@Serializable
data class VersionPubliee(
    @SerialName("tag_name") val etiquette: String = "",
    @SerialName("draft") val brouillon: Boolean = false,
    @SerialName("prerelease") val essai: Boolean = false,
    @SerialName("published_at") val publieeLe: String? = null,
    @SerialName("body") val notes: String? = null,
    @SerialName("assets") val fichiers: List<FichierPublie> = emptyList(),
)

/** Un fichier joint à une version publiée. */
@Serializable
data class FichierPublie(
    @SerialName("name") val nom: String = "",
    @SerialName("browser_download_url") val adresse: String = "",
    @SerialName("size") val taille: Long = 0,
)

/** Une version plus récente que celle du téléphone, avec ce qu'il faut pour l'installer. Gardée d'une ouverture à l'autre. */
@Serializable
data class NouvelleVersion(
    val numero: String,
    val publieeLe: Long?,
    val notes: String,
    val nomApk: String,
    val adresseApk: String,
    val taille: Long,
    val adresseEmpreinte: String,
)

object Versions {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** La réponse de l'API (une liste de versions) ; null si ce n'en est pas une. */
    fun lire(reponse: String): List<VersionPubliee>? = try {
        json.decodeFromString(ListSerializer(VersionPubliee.serializer()), reponse)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /**
     * La version la plus récente de [publiees], si elle est plus récente que [installee] ; null s'il n'y en a pas.
     * Sont ignorés : les brouillons, les versions d'essai, l'étiquette « latest » (qui ne dit pas son numéro) et les
     * versions sans APK pour ce téléphone, sans fichier SHA-256, ou dont les fichiers ne sont pas sous [debutAdresse].
     */
    fun plusRecente(publiees: List<VersionPubliee>, installee: NumeroDeVersion, abis: List<String>, debutAdresse: String): NouvelleVersion? =
        publiees.asSequence()
            .filter { !it.brouillon && !it.essai }
            .mapNotNull { v -> NumeroDeVersion.deLEtiquette(v.etiquette)?.let { it to v } }
            .filter { (numero, _) -> numero > installee }
            .sortedByDescending { (numero, _) -> numero }
            .firstNotNullOfOrNull { (numero, v) -> installable(numero, v, abis, debutAdresse) }

    private fun installable(numero: NumeroDeVersion, v: VersionPubliee, abis: List<String>, debutAdresse: String): NouvelleVersion? {
        val surs = v.fichiers.filter { it.adresse.startsWith(debutAdresse) }
        val apk = choisirApk(surs, abis) ?: return null
        val empreinte = surs.firstOrNull { it.nom == apk.nom + ".sha256" } ?: return null
        val date = try { v.publieeLe?.let { Instant.parse(it).toEpochMilli() } } catch (_: DateTimeParseException) { null }
        return NouvelleVersion(numero.toString(), date, v.notes.orEmpty(), apk.nom, apk.adresse, apk.taille, empreinte.adresse)
    }

    /** Les sortes de processeur d'Android, de la plus longue à la plus courte (« x86 » est aussi dans « x86_64 »). */
    private val PROCESSEURS = listOf("armeabi-v7a", "arm64-v8a", "x86_64", "x86")

    /**
     * L'APK de ce téléphone : celui de son processeur, dans l'ordre de préférence d'Android ([abis]), sinon celui qui
     * n'en nomme aucun (il va partout ; aujourd'hui, le seul publié).
     */
    fun choisirApk(fichiers: List<FichierPublie>, abis: List<String>): FichierPublie? {
        val apks = fichiers.filter { it.nom.endsWith(".apk", ignoreCase = true) && it.taille > 0 }
            .map { f -> f to PROCESSEURS.firstOrNull { f.nom.contains(it, ignoreCase = true) } }
        return abis.firstNotNullOfOrNull { abi -> apks.firstOrNull { it.second == abi }?.first }
            ?: apks.firstOrNull { it.second == null }?.first
    }

    /**
     * Ce qui change : les lignes du journal de la nouvelle version ([notes]) qui ne sont pas dans celui du téléphone
     * ([journal], copié dans l'APK). Le journal publié reprend tout depuis le début : le montrer en entier cacherait
     * les nouveautés.
     */
    fun nouveautes(notes: String, journal: String, enFrancais: Boolean): List<String> {
        fun lignes(texte: String) = JournalDesChangements.lire(texte).flatMap { if (enFrancais) it.francais else it.anglais }
        val connues = lignes(journal).toSet()
        return lignes(notes).filter { it !in connues }.distinct()
    }
}
