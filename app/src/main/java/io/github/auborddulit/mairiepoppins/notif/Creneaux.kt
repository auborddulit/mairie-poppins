package io.github.auborddulit.mairiepoppins.notif

import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Rubriques
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources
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
 * lecture d'une source, elles le sont toutes : rien n'est notifié), et dont la source et la rubrique préviennent
 * ([prevenir] : la cloche de la source et l'interrupteur de la rubrique).
 */
fun annoncesANotifier(avant: Memoire, apres: Memoire, prevenir: (Source, Rubrique) -> Boolean): List<Annonce> {
    val connues = avant.annonces.map { it.id }.toSet()
    return apres.annonces.filter { a ->
        val s = Sources.parId(a.source) ?: return@filter false
        a.id !in connues && !a.lue && prevenir(s, Rubriques.annonce(s, a))
    }
}

/** Un document publié à notifier, avec sa source. */
data class DocumentANotifier(val source: Source, val document: Document)

/**
 * Les documents à notifier : nouveaux dans le flux de documents d'une source déjà lu avant (à sa première lecture,
 * rien n'est notifié), pas déjà joints à une annonce (notifiée, elle, avec l'annonce), et dont la rubrique prévient.
 */
fun documentsANotifier(avant: Memoire, apres: Memoire, prevenir: (Source, Rubrique) -> Boolean): List<DocumentANotifier> {
    val joints = apres.annonces.flatMap { it.pdfs }.toSet()
    return apres.documents.flatMap { (id, documents) ->
        val s = Sources.parId(id) ?: return@flatMap emptyList()
        val connus = avant.documents[id]?.map { it.adresse }?.toSet() ?: return@flatMap emptyList()
        documents.filter { it.adresse !in connus && it.adresse !in joints && prevenir(s, Rubriques.document(s, it)) }
            .map { DocumentANotifier(s, it) }
    }
}
