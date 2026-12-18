package io.github.auborddulit.mairiepoppins.flux

import io.github.auborddulit.mairiepoppins.Adresses
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.net.URLEncoder

/** Des heures d'ouverture, en minutes depuis minuit (8 h 30 = 510). */
@Serializable
data class Intervalle(val debut: Int, val fin: Int)

/** Une plage d'ouverture : du jour [jourDebut] au jour [jourFin] (1 = lundi … 7 = dimanche). */
@Serializable
data class Plage(val jourDebut: Int, val jourFin: Int, val heures: List<Intervalle>, val commentaire: String = "")

/** Les infos pratiques d'une source, lues dans l'annuaire du service public. */
@Serializable
data class InfosPratiques(
    val plages: List<Plage> = emptyList(),
    /** Commentaire de l'annuaire sur les horaires (« Et sur rendez-vous. »), en français. */
    val commentaire: String = "",
    val telephone: String? = null,
    val courriel: String? = null,
    /** « Le Village » ; puis « 66820 Fillols ». */
    val voie: String = "",
    val commune: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** Lues dans l'annuaire à cette date (millisecondes). */
    val verifieLe: Long = 0,
) {
    val vides: Boolean get() = plages.isEmpty() && telephone == null && courriel == null && voie.isEmpty() && commune.isEmpty()
}

/** Ce que l'appli sait de l'annuaire pour une source. */
@Serializable
data class EtatInfos(
    val infos: InfosPratiques? = null,
    /** La dernière lecture n'a pas trouvé la fiche de la source. */
    val introuvable: Boolean = false,
    val derniereTentative: Long? = null,
)

/** Ce que donne une lecture de l'annuaire. */
sealed interface LectureAnnuaire {
    data class Lue(val infos: InfosPratiques) : LectureAnnuaire
    data object Introuvable : LectureAnnuaire
    data object SiteMuet : LectureAnnuaire
    data object Illisible : LectureAnnuaire
}

/**
 * Les infos pratiques des sources (horaires, téléphone, courriel, adresse), lues dans l'API ouverte de
 * l'annuaire du service public au plus une fois par semaine, et rangées dans un fichier (infos.json).
 */
class Annuaire(
    private val fichier: File,
    private val telechargeur: Telechargeur,
    private val adresseApi: String = Adresses.ANNUAIRE,
    private val horloge: () -> Long = System::currentTimeMillis,
) {
    private val verrou = Mutex()
    private val _etats = MutableStateFlow<Map<String, EtatInfos>?>(null)

    /** L'état de chaque source, pour les écrans ; null tant que le fichier n'a pas été lu. */
    val etats: StateFlow<Map<String, EtatInfos>?> = _etats

    suspend fun lire(): Map<String, EtatInfos> = verrou.withLock { _etats.value ?: lireFichier().also { _etats.value = it } }

    /** Faut-il relire l'annuaire pour cette source ? Jamais lu, ou lu il y a plus d'une semaine. */
    fun aRelire(etat: EtatInfos?): Boolean {
        val vu = etat?.infos?.verifieLe ?: etat?.derniereTentative?.takeIf { etat.introuvable } ?: return true
        val maintenant = horloge()
        return maintenant - vu >= SEMAINE || maintenant < vu
    }

    /** Lit la fiche de [source] dans l'annuaire et range ce qui a été lu (ou garde l'ancien si c'est raté). */
    suspend fun mettreAJour(source: Source): LectureAnnuaire {
        val id = source.annuaire ?: return LectureAnnuaire.Introuvable
        val maintenant = horloge()
        val lecture = when (val r = telechargeur.telecharger(adresseRequete(id), tailleMax = 512 * 1024, accepte = "application/json")) {
            is Reponse.Recue -> analyser(String(r.octets, Charsets.UTF_8), maintenant)
            else -> LectureAnnuaire.SiteMuet
        }
        changer { etats ->
            val ancien = etats[source.id] ?: EtatInfos()
            val nouveau = when (lecture) {
                is LectureAnnuaire.Lue -> EtatInfos(lecture.infos, false, maintenant)
                LectureAnnuaire.Introuvable -> EtatInfos(null, true, maintenant)
                else -> ancien.copy(derniereTentative = maintenant)
            }
            etats + (source.id to nouveau)
        }
        return lecture
    }

    private fun adresseRequete(id: String): String {
        fun enc(t: String) = URLEncoder.encode(t, "UTF-8")
        return "$adresseApi?where=" + enc("id=\"$id\"") + "&select=" + enc(CHAMPS) + "&limit=1"
    }

    private suspend fun changer(transformation: (Map<String, EtatInfos>) -> Map<String, EtatInfos>) = verrou.withLock {
        val nouveau = transformation(_etats.value ?: lireFichier())
        fichier.parentFile?.mkdirs()
        val temporaire = File(fichier.parentFile, fichier.name + ".tmp")
        temporaire.writeText(json.encodeToString(Rangement.serializer(), Rangement(nouveau)))
        if (!temporaire.renameTo(fichier)) {
            fichier.delete()
            temporaire.renameTo(fichier)
        }
        _etats.value = nouveau
    }

    private fun lireFichier(): Map<String, EtatInfos> = try {
        if (fichier.exists()) json.decodeFromString(Rangement.serializer(), fichier.readText()).sources else emptyMap()
    } catch (_: Exception) {
        emptyMap()
    }

    @Serializable
    private class Rangement(val sources: Map<String, EtatInfos> = emptyMap())

    companion object {
        const val SEMAINE: Long = 7L * 24 * 3600 * 1000
        private const val CHAMPS = "nom,telephone,adresse_courriel,plage_ouverture,commentaire_plage_ouverture,adresse"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        private val JOURS = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")

        /**
         * La réponse de l'API (format v2.1 d'Opendatasoft) : `{"total_count": 1, "results": [{…}]}`.
         * Plusieurs champs y sont du JSON rangé dans du texte (plage_ouverture, telephone, adresse).
         */
        fun analyser(texte: String, maintenant: Long): LectureAnnuaire {
            val racine = try {
                json.parseToJsonElement(texte).jsonObject
            } catch (_: Exception) {
                return LectureAnnuaire.Illisible
            }
            val resultats = (racine["results"] as? JsonArray) ?: return LectureAnnuaire.Illisible
            val fiche = resultats.firstOrNull() as? JsonObject ?: return LectureAnnuaire.Introuvable
            val adresse = liste(fiche["adresse"]).let { l -> l.firstOrNull { texte(it, "type_adresse") == "Adresse" } ?: l.firstOrNull() }
            val infos = InfosPratiques(
                plages = liste(fiche["plage_ouverture"]).mapNotNull(::plage),
                commentaire = texte(fiche, "commentaire_plage_ouverture"),
                telephone = liste(fiche["telephone"]).map { texte(it, "valeur") }.firstOrNull { it.isNotEmpty() },
                courriel = texte(fiche, "adresse_courriel").split(';', ',').map { it.trim() }.firstOrNull { it.contains('@') },
                voie = adresse?.let { a -> listOf("numero_voie", "complement1", "complement2").map { texte(a, it) }.filter { it.isNotEmpty() }.joinToString(", ") }.orEmpty(),
                commune = adresse?.let { a -> listOf(texte(a, "code_postal"), texte(a, "nom_commune")).filter { it.isNotEmpty() }.joinToString(" ") }.orEmpty(),
                latitude = adresse?.let { texte(it, "latitude").toDoubleOrNull() },
                longitude = adresse?.let { texte(it, "longitude").toDoubleOrNull() },
                verifieLe = maintenant,
            )
            return if (infos.vides) LectureAnnuaire.Introuvable else LectureAnnuaire.Lue(infos)
        }

        private fun plage(o: JsonObject): Plage? {
            val debut = jour(texte(o, "nom_jour_debut")) ?: return null
            val fin = jour(texte(o, "nom_jour_fin"))?.takeIf { it >= debut } ?: debut
            val heures = listOf(1, 2).mapNotNull { i ->
                val d = minutes(texte(o, "valeur_heure_debut_$i")) ?: return@mapNotNull null
                val f = minutes(texte(o, "valeur_heure_fin_$i")) ?: return@mapNotNull null
                Intervalle(d, f)
            }
            val commentaire = texte(o, "commentaire")
            if (heures.isEmpty() && commentaire.isEmpty()) return null
            return Plage(debut, fin, heures, commentaire)
        }

        private fun jour(nom: String): Int? = JOURS.indexOf(nom.trim().lowercase()).takeIf { it >= 0 }?.plus(1)

        /** « 08:30:00 » → 510. */
        private fun minutes(t: String): Int? {
            val m = Regex("""^(\d{1,2}):(\d{2})""").find(t.trim()) ?: return null
            val h = m.groupValues[1].toInt()
            val mn = m.groupValues[2].toInt()
            return if (h in 0..24 && mn in 0..59) h * 60 + mn else null
        }

        /** Un champ qui est une liste JSON, parfois rangée dans du texte. */
        private fun liste(e: JsonElement?): List<JsonObject> {
            val tableau = when (e) {
                null, JsonNull -> return emptyList()
                is JsonArray -> e
                is JsonPrimitive -> try {
                    json.parseToJsonElement(e.content).jsonArray
                } catch (_: Exception) {
                    return emptyList()
                }
                else -> return emptyList()
            }
            return tableau.filterIsInstance<JsonObject>()
        }

        private fun texte(o: JsonObject, cle: String): String = (o[cle] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim().orEmpty()
    }
}
