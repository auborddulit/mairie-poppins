package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.Visite
import io.github.auborddulit.mairiepoppins.flux.Agenda
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Memoire
import io.github.auborddulit.mairiepoppins.flux.Source
import java.time.LocalDate

/*
 * « Du nouveau visible » (lot 5 de docs/analyse-experience.md, maquettes 49, 50, 67 et 69) : un point sur l'onglet
 * Agenda ou Documents quand il s'y trouve du nouveau depuis la dernière visite, et « Nouveau » sur les documents arrivés
 * depuis la visite d'avant. Un document n'a pas d'état « lu » : c'est la visite de l'onglet qui compte.
 */

/** Arrivé depuis la visite d'avant de l'onglet Documents (jamais à la première lecture d'un flux : `nouveauLe` est vide). */
fun Document.estNouveau(visite: Visite): Boolean = nouveauLe?.let { it > visite.vuAvant } == true

/** Les nouveaux documents, le dernier arrivé d'abord : ils sont réunis en tête, sous « Nouveau ». */
fun documentsNouveaux(documents: List<DocumentDe>, visite: Visite): List<DocumentDe> =
    documents.filter { it.document.estNouveau(visite) }.sortedByDescending { it.document.nouveauLe }

/** Le point de l'onglet Documents : un document des sources suivies est arrivé depuis la dernière visite. */
fun pointDocuments(memoire: Memoire, suivies: List<Source>, visite: Visite): Boolean =
    documentsSuivis(memoire, suivies).any { d -> d.document.nouveauLe?.let { it > visite.vuLe } == true }

/**
 * Le point de l'onglet Agenda : un événement à venir, pas encore ouvert, est arrivé depuis la dernière visite. Ce qui
 * était déjà publié quand on s'est mis à suivre la source ne compte pas.
 */
fun pointAgenda(memoire: Memoire, suivies: List<Source>, visite: Visite, aujourdhui: LocalDate): Boolean =
    Agenda.aVenir(annoncesSuivies(memoire, suivies), aujourdhui).any { e ->
        !e.annonce.lue && !e.annonce.deDepart && e.annonce.vueLe > visite.vuLe
    }
