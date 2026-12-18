package io.github.auborddulit.mairiepoppins.notif

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Memoire
import java.time.Instant
import java.time.ZoneId

/** Les heures où l'appli va voir les sources en arrière-plan (cahier des charges, § 4). */
object Creneaux {
    val HEURES = listOf(8, 12, 18, 21)

    /** Le dernier créneau passé (vers 8 h, 12 h, 18 h ou 21 h), en millisecondes. */
    fun dernier(maintenant: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val ici = Instant.ofEpochMilli(maintenant).atZone(zone)
        val aujourdhui = HEURES.map { ici.toLocalDate().atTime(it, 0).atZone(zone) }.lastOrNull { !it.isAfter(ici) }
        val creneau = aujourdhui ?: ici.toLocalDate().minusDays(1).atTime(HEURES.last(), 0).atZone(zone)
        return creneau.toInstant().toEpochMilli()
    }

    /**
     * Faut-il vérifier maintenant ? Oui si aucune vérification n'a eu lieu depuis le dernier créneau
     * (une vérification faite en ouvrant l'appli compte aussi).
     */
    fun aVerifier(derniere: Long?, maintenant: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        derniere == null || derniere < dernier(maintenant, zone) || derniere > maintenant
}

/**
 * Les annonces à notifier après une vérification : nouvelles (absentes avant), pas encore lues (à la première
 * lecture d'une source, elles le sont toutes : rien n'est notifié), et d'une source dont la cloche est active.
 */
fun annoncesANotifier(avant: Memoire, apres: Memoire, cloche: (String) -> Boolean): List<Annonce> {
    val connues = avant.annonces.map { it.id }.toSet()
    return apres.annonces.filter { it.id !in connues && !it.lue && cloche(it.source) }
}
