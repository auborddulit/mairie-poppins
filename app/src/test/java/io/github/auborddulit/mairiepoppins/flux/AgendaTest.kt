package io.github.auborddulit.mairiepoppins.flux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** Les débuts de texte viennent des vrais flux de flux-conflent (relevés le 18 décembre 2026). */
class AgendaTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val vendredi = LocalDate.of(2026, 12, 18)

    private fun annonce(id: String, titre: String, extrait: String, categorie: String = "Calendrier", source: String = "fillols") =
        Annonce(id = "$source:$id", source = source, titre = titre, lien = "", date = 0, vueLe = 0, extrait = extrait, categories = listOf(categorie))

    @Test
    fun `la date de l'événement est lue en tête du texte`() {
        assertEquals(LocalDate.of(2026, 12, 26) to LocalDate.of(2026, 12, 26), Agenda.jours("Le 26/12/2026. rifla del curs de català"))
        assertEquals(LocalDate.of(2026, 12, 15) to LocalDate.of(2027, 1, 15), Agenda.jours("Du 15/12/2026 au 15/01/2027. Pour accéder…"))
        assertNull(Agenda.jours("Travaux le 26/12/2026 route du Col."))
        assertNull(Agenda.jours("Le 31/02/2026. Date impossible."))
        assertNull(Agenda.jours("Du 15/01/2027 au 15/12/2026. À l'envers."))
    }

    @Test
    fun `l'agenda et les séances datées du conseil vont dans l'agenda, pas les annonces`() {
        assertTrue(Agenda.estEvenement(annonce("1", "Rifla del curs de català", "Le 26/12/2026. rifla")))
        assertTrue(Agenda.estEvenement(annonce("2", "Conseil municipal 15 décembre 2026", "Le 15/12/2026. Ordre du jour")))
        assertFalse(Agenda.estEvenement(annonce("3", "Achats groupés", "Le 15/12/2026. La CC lance…", categorie = "Actualités")))
        // Un compte rendu du conseil sans date en tête reste dans le Fil.
        assertFalse(Agenda.estEvenement(annonce("4", "Compte rendu", "Le conseil a voté…", categorie = "Comptes rendus du conseil municipal")))
        // Une source à une seule rubrique n'a pas d'agenda.
        assertFalse(Agenda.estEvenement(annonce("5", "Marché de Noël", "Le 20/12/2026. Place", source = "catllar")))
    }

    @Test
    fun `à venir, passés, et rangés par semaine`() {
        val annonces = listOf(
            annonce("noel", "Concert de Noël", "Le 19/12/2026. À l'église"),
            annonce("rifla", "Rifla", "Le 26/12/2026. Salle des fêtes"),
            annonce("voeux", "Vœux", "Le 09/01/2027. Salle des fêtes"),
            annonce("expo", "Exposition", "Du 12/12/2026 au 03/01/2027. Mairie"),
            annonce("conseil", "Conseil municipal 15 décembre 2026", "Le 15/12/2026. Ordre du jour"),
            annonce("vieux", "Fête d'été", "Le 14/07/2026. Place"),
        )
        val aVenir = Agenda.aVenir(annonces, vendredi, zone)
        assertEquals(listOf("Exposition", "Concert de Noël", "Rifla", "Vœux"), aVenir.map { it.annonce.titre })
        val periodes = aVenir.associate { it.annonce.titre to Agenda.periode(it, vendredi) }
        assertEquals(Periode.CETTE_SEMAINE, periodes["Exposition"])
        assertEquals(Periode.CETTE_SEMAINE, periodes["Concert de Noël"])
        assertEquals(Periode.SEMAINE_PROCHAINE, periodes["Rifla"])
        assertEquals(Periode.PLUS_TARD, periodes["Vœux"])
        // Passés depuis moins de trois mois : le conseil ; la fête de juillet est trop vieille.
        val passes = Agenda.passes(annonces, vendredi, zone)
        assertEquals(listOf("Conseil municipal 15 décembre 2026"), passes.map { it.annonce.titre })
        assertEquals(setOf(YearMonth.of(2026, 12)), Agenda.parMois(passes).keys)
    }

    @Test
    fun `le dimanche est encore cette semaine, le lundi la semaine prochaine`() {
        val dimanche = Agenda.evenement(annonce("d", "D", "Le 20/12/2026. x"), zone)
        val lundi = Agenda.evenement(annonce("l", "L", "Le 21/12/2026. x"), zone)
        assertEquals(Periode.CETTE_SEMAINE, Agenda.periode(dimanche, vendredi))
        assertEquals(Periode.SEMAINE_PROCHAINE, Agenda.periode(lundi, vendredi))
    }

    @Test
    fun `les dates données par le flux passent avant celles du texte`() {
        val lues = LecteurFlux.lire(org.kxml2.io.KXmlParser(), javaClass.getResourceAsStream("/flux/fillols-balises.xml")!!, Sources.FILLOLS.adresseFlux!!)
        val annonces = Fusion.fusionner(emptyList(), Sources.FILLOLS.id, lues, 0, premiereLecture = true)
        val parTitre = annonces.associateBy { it.titre }
        // Le texte dit le 27, le flux le 29 (avec l'heure) : c'est le 29.
        assertEquals(LocalDate.of(2026, 12, 29) to LocalDate.of(2026, 12, 29), Agenda.jours(parTitre.getValue("Veillée des contes")))
        assertEquals(LocalDate.of(2026, 12, 20) to LocalDate.of(2027, 1, 3), Agenda.jours(parTitre.getValue("Exposition de crèches")))
        // La séance (type conseil) est dans l'agenda ; l'annonce dont le titre dit « Calendrier » n'y est pas.
        assertEquals(listOf("Exposition de crèches", "Veillée des contes", "Séance publique"), Agenda.aVenir(annonces, vendredi, zone).map { it.annonce.titre })
        // Une fin avant le début, ou un début illisible : on s'en tient à ce qui se lit.
        assertEquals(LocalDate.of(2027, 1, 3) to LocalDate.of(2027, 1, 3),
            Agenda.jours(annonce("x", "X", "").copy(reperes = Reperes(debut = "2027-01-03", fin = "2026-12-20"))))
        assertEquals(LocalDate.of(2026, 12, 26) to LocalDate.of(2026, 12, 26),
            Agenda.jours(annonce("y", "Y", "Le 26/12/2026. Salle").copy(reperes = Reperes(debut = "bientôt"))))
    }

    /** Lot 6 : l'heure et le lieu ne viennent que du flux (`ev:startdate`, `ev:enddate`, `ev:location`), jamais du texte. */
    @Test
    fun `l'heure et le lieu sont ceux que donne le flux`() {
        val rifla = annonce("1", "Rifla del curs de català", "Le 26/12/2026. rifla del curs de català 26 desembre a les 15 hores")
        // Aujourd'hui : le jour seul. L'heure écrite dans le texte n'est pas devinée.
        val sansHeure = Agenda.evenement(rifla.copy(reperes = Reperes(debut = "2026-12-26")), zone)
        assertNull(sansHeure.heure)
        assertNull(sansHeure.lieu)
        assertNull(Agenda.evenement(rifla, zone).heure)
        val avecHeure = Agenda.evenement(
            rifla.copy(reperes = Reperes(debut = "2026-12-26T15:00:00+01:00", fin = "2026-12-26T18:30:00+01:00", lieu = " Salle Pepa Bonafé ")), zone,
        )
        assertEquals(LocalDate.of(2026, 12, 26), avecHeure.debut)
        assertEquals(LocalTime.of(15, 0), avecHeure.heure)
        assertEquals(LocalTime.of(18, 30), avecHeure.heureDeFin)
        assertEquals("Salle Pepa Bonafé", avecHeure.lieu)
        // Une heure mal écrite ne donne pas d'heure, mais le jour reste.
        val malEcrite = Agenda.evenement(rifla.copy(reperes = Reperes(debut = "2026-12-26T25:00:00+01:00", lieu = " ")), zone)
        assertEquals(LocalDate.of(2026, 12, 26), malEcrite.debut)
        assertNull(malEcrite.heure)
        assertNull(malEcrite.lieu)
    }

    @Test
    fun `la commune suit le lieu pour une mairie, sauf si le lieu la nomme déjà`() {
        assertTrue(Agenda.communeApresLeLieu("église", "Fillols", mairie = true))
        assertFalse(Agenda.communeApresLeLieu("Église de Fillols", "Fillols", mairie = true))
        assertFalse(Agenda.communeApresLeLieu("FILLOLS", "Fillols", mairie = true))
        // L'office de tourisme donne la commune comme lieu : rien à ajouter.
        assertFalse(Agenda.communeApresLeLieu("Prades", "Tourisme", mairie = false))
        // Sans accents ni majuscules.
        assertFalse(Agenda.communeApresLeLieu("salle des fetes de Campome", "Campôme", mairie = true))
    }

    @Test
    fun `pour l'agenda du téléphone, la journée entière sans heure, l'heure d'ici sinon`() {
        val rifla = annonce("1", "Rifla del curs de català", "Le 26/12/2026. rifla").copy(lien = "https://www.fillols.fr/rifla")
        fun minuit(jour: LocalDate) = jour.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val entiere = Agenda.pourLAgenda(Agenda.evenement(rifla, zone), "Fillols")
        assertTrue(entiere.journeeEntiere)
        assertEquals(minuit(LocalDate.of(2026, 12, 26)), entiere.debut)
        assertEquals(minuit(LocalDate.of(2026, 12, 27)), entiere.fin)
        assertEquals("Rifla del curs de català", entiere.titre)
        assertEquals("Fillols", entiere.lieu)
        assertEquals("https://www.fillols.fr/rifla", entiere.lien)

        // Plusieurs jours : jusqu'au lendemain du dernier.
        val expo = Agenda.pourLAgenda(Agenda.evenement(annonce("2", "Exposition", "Du 15/12/2026 au 15/01/2027. Entrée libre"), zone), "Fillols")
        assertTrue(expo.journeeEntiere)
        assertEquals(minuit(LocalDate.of(2026, 12, 15)), expo.debut)
        assertEquals(minuit(LocalDate.of(2027, 1, 16)), expo.fin)

        // 15 h dans le Conflent, c'est 14 h en temps universel l'hiver ; sans heure de fin, pas de fin.
        val a15h = Agenda.pourLAgenda(Agenda.evenement(rifla.copy(reperes = Reperes(debut = "2026-12-26T15:00:00+01:00")), zone), "Fillols")
        assertFalse(a15h.journeeEntiere)
        assertEquals(Instant.parse("2026-12-26T14:00:00Z").toEpochMilli(), a15h.debut)
        assertNull(a15h.fin)
        // L'été, 18 h 30 est 16 h 30 en temps universel.
        val ete = Agenda.pourLAgenda(
            Agenda.evenement(rifla.copy(reperes = Reperes(debut = "2026-07-21T18:30:00+02:00", fin = "2026-07-21T20:00:00+02:00")), zone), "Fillols",
        )
        assertEquals(Instant.parse("2026-07-21T16:30:00Z").toEpochMilli(), ete.debut)
        assertEquals(Instant.parse("2026-07-21T18:00:00Z").toEpochMilli(), ete.fin)
    }
}
