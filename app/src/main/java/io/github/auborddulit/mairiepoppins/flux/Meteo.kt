package io.github.auborddulit.mairiepoppins.flux

import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Couleurs de la vigilance Météo-France à partir du jaune (le vert n'a pas d'entrée dans le flux). */
enum class CouleurMeteo { JAUNE, ORANGE, ROUGE }

/**
 * Une entrée du flux de vigilance, lue : le jour, le phénomène (numéro Météo-France : 1 vent, 2 pluie-inondation,
 * 3 orages, 4 crues, 5 neige-verglas, 6 canicule, 7 grand froid, 8 avalanches, 9 vagues-submersion), la couleur
 * et ses plages horaires telles que les écrit la fabrique (« Jaune de 6 h à 14 h, orange de 14 h à minuit »).
 */
data class VigilanceMeteo(val jour: LocalDate, val phenomene: Int, val couleur: CouleurMeteo, val plages: String?, val annonce: Annonce)

/**
 * Lecture du flux de vigilance fabriqué par auborddulit/flux-conflent (`vigilance-66.xml`). Guid :
 * `vigilance-66-<AAAA-MM-JJ>-<phénomène>-<couleur>` ; texte : « Pyrénées-Orientales. <plages>. Source : … ».
 * Le flux ne garde que la vigilance en cours : une entrée qui en sort est levée (ou a changé de couleur).
 */
object Meteo {
    private val GUID = Regex("""-(\d{4}-\d\d-\d\d)-([1-9])-(jaune|orange|rouge)$""")
    private val PLAGES = Regex("""^[^.]*\.\s+(.+?)\.\s+Source\s*:""")

    fun lire(a: Annonce): VigilanceMeteo? {
        val m = GUID.find(a.id) ?: return null
        val jour = try {
            LocalDate.parse(m.groupValues[1])
        } catch (_: DateTimeParseException) {
            return null
        }
        val couleur = when (m.groupValues[3]) {
            "jaune" -> CouleurMeteo.JAUNE
            "orange" -> CouleurMeteo.ORANGE
            else -> CouleurMeteo.ROUGE
        }
        val plages = PLAGES.find(a.extrait)?.groupValues?.get(1)?.takeUnless { it.startsWith("Source") }
        return VigilanceMeteo(jour, m.groupValues[2].toInt(), couleur, plages, a)
    }

    /**
     * La vigilance d'aujourd'hui et de demain, encore dans le flux : une par jour et phénomène (la couleur la plus
     * forte), aujourd'hui d'abord, puis de la plus forte à la plus faible.
     */
    fun enCours(annonces: List<Annonce>, source: String, aujourdhui: LocalDate): List<VigilanceMeteo> {
        val demain = aujourdhui.plusDays(1)
        return annonces.asSequence().filter { it.source == source && !it.horsFlux }.mapNotNull(::lire)
            .filter { it.jour == aujourdhui || it.jour == demain }
            .groupBy { it.jour to it.phenomene }
            .map { (_, liste) -> liste.maxBy { it.couleur } }
            .sortedWith(compareBy<VigilanceMeteo> { it.jour }.thenByDescending { it.couleur }.thenBy { it.phenomene })
    }

    /** Ce que dit le bandeau de l'accueil : la plus forte, la plus proche à couleur égale. */
    fun plusForte(enCours: List<VigilanceMeteo>): VigilanceMeteo? =
        enCours.sortedWith(compareByDescending<VigilanceMeteo> { it.couleur }.thenBy { it.jour }.thenBy { it.phenomene }).firstOrNull()
}
