package io.github.auborddulit.mairiepoppins.flux

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Ce que dit une entrée du flux des feux : le danger de feux du département, ou l'accès au massif du Conflent. */
enum class SerieFeux { DANGER, MASSIF }

/**
 * Une annonce du flux des feux, lue : sa série, son niveau (danger : 2 modéré, 3 élevé, 4 très élevé ;
 * massif : 2 orange, 3 rouge) et sa période (des jours qui se suivent au même niveau).
 */
data class AlerteFeux(val serie: SerieFeux, val niveau: Int, val debut: LocalDate, val fin: LocalDate, val annonce: Annonce) {
    /** Assez fort pour le bandeau de l'accueil : danger élevé ou plus, massif orange ou rouge. */
    val forte: Boolean get() = if (serie == SerieFeux.DANGER) niveau >= 3 else niveau >= 2
}

/**
 * Lecture du flux des feux fabriqué par auborddulit/flux-conflent (`feux-66.xml`). Guid :
 * `feux-66-<danger|massif>-<niveau>-<AAAAMMJJ du premier jour>` ; la période est écrite dans le texte
 * (« prévu le 18/07/2026 » ou « prévu du 18/07/2026 au 19/07/2026 »), et peut s'allonger d'une vérification
 * à l'autre sans changer de guid.
 */
object Feux {
    private val GUID = Regex("""(?:^|-)(danger|massif)-(\d)-(\d{8})$""")
    private val PERIODE = Regex("""\b(?:du (\d\d/\d\d/\d{4}) au|le) (\d\d/\d\d/\d{4})""")
    private val JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val JOUR_GUID = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun lire(a: Annonce): AlerteFeux? {
        val m = GUID.find(a.id.substringAfter(':')) ?: return null
        val serie = if (m.groupValues[1] == "danger") SerieFeux.DANGER else SerieFeux.MASSIF
        val niveau = m.groupValues[2].toInt()
        val premier = try {
            LocalDate.parse(m.groupValues[3], JOUR_GUID)
        } catch (_: DateTimeParseException) {
            return null
        }
        val texte = (a.texte.map { it.texte } + a.extrait).joinToString(" ")
        val p = PERIODE.find(texte)
        val (debut, fin) = try {
            if (p == null) premier to premier
            else (if (p.groupValues[1].isEmpty()) LocalDate.parse(p.groupValues[2], JOUR) else LocalDate.parse(p.groupValues[1], JOUR)) to
                LocalDate.parse(p.groupValues[2], JOUR)
        } catch (_: DateTimeParseException) {
            premier to premier
        }
        return AlerteFeux(serie, niveau, debut, if (fin.isBefore(debut)) debut else fin, a)
    }

    /**
     * Ce qui vaut aujourd'hui ou demain : pour chaque série, le niveau le plus fort dont la période touche
     * ces deux jours (à niveau égal, le plus proche). Le massif d'abord.
     */
    fun enCours(annonces: List<Annonce>, source: String, aujourdhui: LocalDate): List<AlerteFeux> {
        val demain = aujourdhui.plusDays(1)
        return annonces.asSequence().filter { it.source == source }.mapNotNull(::lire)
            .filter { !it.debut.isAfter(demain) && !it.fin.isBefore(aujourdhui) }
            .groupBy { it.serie }
            .mapNotNull { (_, liste) -> liste.sortedWith(compareByDescending<AlerteFeux> { it.niveau }.thenBy { it.debut }).firstOrNull() }
            .sortedBy { if (it.serie == SerieFeux.MASSIF) 0 else 1 }
    }
}
