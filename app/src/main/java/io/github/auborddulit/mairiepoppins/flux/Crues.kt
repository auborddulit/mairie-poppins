package io.github.auborddulit.mairiepoppins.flux

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Couleur de vigilance crues d'un tronçon (Vigicrues). */
enum class CouleurCrues {
    VERT, JAUNE, ORANGE, ROUGE;

    /** Jaune ou plus : le bandeau de l'accueil s'affiche. */
    val enVigilance: Boolean get() = this != VERT
}

/** La hauteur d'eau donnée par le flux des crues : la station, en mètres, et quand elle a été mesurée. */
data class Hauteur(val station: String, val metres: Double, val mesureeLe: Long?)

/**
 * Où en sont les crues : la couleur actuelle (vert s'il n'y a encore aucun changement), depuis quand,
 * l'annonce de ce dernier changement et la hauteur d'eau qu'elle donne.
 */
data class EtatCrues(val couleur: CouleurCrues, val depuis: Long?, val annonce: Annonce?, val hauteur: Hauteur?)

/**
 * Lecture du flux des crues fabriqué par auborddulit/flux-conflent (`crues-tet.xml`) : une entrée à chaque
 * changement de couleur, de guid `crues-tet-<couleur>-<AAAAMMJJhhmm de la mise à jour Vigicrues>` (heure
 * de Paris), dont le texte dit « Hauteur de la Têt à Marquixanes : 1,42 m le 18/12 à 9 h 55. ».
 * Le flux est vide tant que la rivière est restée au vert.
 */
object Crues {
    private val PARIS: ZoneId = ZoneId.of("Europe/Paris")
    private val HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMddHHmm")
    private val HAUTEUR = Regex(
        """Hauteur de .+? à (.+?)\s*:\s*(\d+(?:,\d+)?)\s*m(?: le (\d{1,2})/(\d{1,2}) à (minuit|(\d{1,2}) h(?: (\d{2}))?))?""",
    )

    private fun guid(a: Annonce) = a.id.substringAfter(':')

    /** La couleur annoncée par ce changement, lue dans son guid (ou, à défaut, dans son titre). */
    fun couleur(a: Annonce): CouleurCrues? {
        val morceaux = guid(a).split('-')
        if (morceaux.size >= 2) CouleurCrues.entries.firstOrNull { it.name.equals(morceaux[morceaux.size - 2], ignoreCase = true) }?.let { return it }
        val titre = a.titre.lowercase()
        return when {
            "retour au vert" in titre -> CouleurCrues.VERT
            else -> CouleurCrues.entries.firstOrNull { it != CouleurCrues.VERT && "vigilance " + it.name.lowercase() in titre }
        }
    }

    /** L'heure de la mise à jour Vigicrues de ce changement (dans son guid), sinon sa date dans le flux. */
    fun depuis(a: Annonce): Long {
        val horodatage = guid(a).substringAfterLast('-')
        return try {
            LocalDateTime.parse(horodatage, HORODATAGE).atZone(PARIS).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            a.date
        }
    }

    /** La hauteur d'eau écrite dans le texte du changement, s'il la donne. */
    fun hauteur(a: Annonce): Hauteur? {
        val texte = (a.texte.map { it.texte } + a.extrait).joinToString(" ")
        val m = HAUTEUR.find(texte) ?: return null
        val metres = m.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
        val mesureeLe = if (m.groupValues[3].isEmpty()) null else runCatching {
            val annee = java.time.Instant.ofEpochMilli(a.date).atZone(PARIS).year
            val (h, min) = if (m.groupValues[5] == "minuit") 0 to 0 else m.groupValues[6].toInt() to (m.groupValues[7].toIntOrNull() ?: 0)
            var t = LocalDateTime.of(annee, m.groupValues[4].toInt(), m.groupValues[3].toInt(), h, min).atZone(PARIS)
            // Une mesure du 31 décembre lue dans une annonce datée du 1er janvier.
            if (t.toInstant().toEpochMilli() > a.date + 2 * 24 * 3600_000L) t = t.minusYears(1)
            t.toInstant().toEpochMilli()
        }.getOrNull()
        return Hauteur(m.groupValues[1].trim(), metres, mesureeLe)
    }

    /** L'état des crues d'après les annonces de [source] : le changement le plus récent. */
    fun etat(annonces: List<Annonce>, source: String): EtatCrues {
        val dernier = annonces.filter { it.source == source && couleur(it) != null }.maxByOrNull { depuis(it) }
            ?: return EtatCrues(CouleurCrues.VERT, null, null, null)
        return EtatCrues(couleur(dernier)!!, depuis(dernier), dernier, hauteur(dernier))
    }
}
