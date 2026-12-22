package io.github.auborddulit.mairiepoppins.flux

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

/** Un événement de l'agenda : une annonce de la rubrique « agenda » (ou une séance du conseil datée), et ses jours. */
data class Evenement(
    val annonce: Annonce, val debut: LocalDate, val fin: LocalDate,
    /** L'heure de début et de fin, seulement si le flux les donne (lot 6) : l'appli ne les devine jamais dans le texte. */
    val heure: LocalTime? = null, val heureDeFin: LocalTime? = null,
) {
    /** Le lieu que donne le flux (`ev:location`), tel qu'écrit ; null s'il n'y en a pas. */
    val lieu: String? get() = annonce.reperes.lieu?.trim()?.takeIf { it.isNotEmpty() }
}

/** Ce qu'on passe à l'appli d'agenda du téléphone (« Ajouter à mon agenda »). */
data class PourLAgenda(
    val titre: String, val lieu: String, val lien: String,
    /** Journée entière : [debut] et [fin] sont à minuit en temps universel, [fin] le lendemain du dernier jour. */
    val journeeEntiere: Boolean, val debut: Long, val fin: Long?,
)

/** Les groupes de l'agenda (maquette 50). */
enum class Periode { CETTE_SEMAINE, SEMAINE_PROCHAINE, PLUS_TARD }

/**
 * L'agenda (choix du 18 décembre 2026) : rangé par date de l'événement, et non de publication.
 * Les flux fabriqués de flux-conflent donnent cette date dans `ev:startdate` et `ev:enddate` ([Reperes]), et aussi en
 * tête du texte : « Le 26/12/2026. » ou « Du 15/12/2026 au 15/01/2027. ». Sans elle, c'est le jour de publication.
 */
object Agenda {
    private val LE = Regex("""^\s*Le (\d{1,2})/(\d{1,2})/(\d{4})\b""")
    private val DU_AU = Regex("""^\s*Du (\d{1,2})/(\d{1,2})/(\d{4}) au (\d{1,2})/(\d{1,2})/(\d{4})\b""")

    /** Les événements passés restent dans l'appli trois mois (maquette 51). */
    const val MOIS_PASSES = 3L

    /** Va dans l'agenda (et non dans le Fil) : la rubrique agenda, ou une séance du conseil dont la date est donnée. */
    fun estEvenement(a: Annonce): Boolean {
        val s = Sources.parId(a.source) ?: return false
        return when (Rubriques.annonce(s, a)) {
            Rubrique.AGENDA -> true
            Rubrique.CONSEIL -> jours(a) != null
            else -> false
        }
    }

    /** Les jours de l'événement : ceux que donne le flux, sinon ceux écrits en tête du texte ; null s'il n'y en a pas. */
    fun jours(a: Annonce): Pair<LocalDate, LocalDate>? =
        a.reperes.jourDeDebut?.let { it to a.reperes.jourDeFin!! } ?: jours(a.extrait)

    /** Les jours écrits en tête du texte ; null s'il n'y en a pas (ou s'ils sont impossibles). */
    fun jours(texte: String): Pair<LocalDate, LocalDate>? {
        DU_AU.find(texte)?.let { m ->
            val (j1, m1, a1, j2, m2, a2) = m.destructured
            val debut = date(a1, m1, j1) ?: return null
            val fin = date(a2, m2, j2) ?: return null
            return if (fin < debut) null else debut to fin
        }
        LE.find(texte)?.let { m ->
            val (j, mo, an) = m.destructured
            val d = date(an, mo, j) ?: return null
            return d to d
        }
        return null
    }

    private fun date(an: String, mois: String, jour: String): LocalDate? =
        runCatching { LocalDate.of(an.toInt(), mois.toInt(), jour.toInt()) }.getOrNull()

    fun evenement(a: Annonce, zone: ZoneId = ZoneId.systemDefault()): Evenement {
        val (debut, fin) = jours(a) ?: Instant.ofEpochMilli(a.date).atZone(zone).toLocalDate().let { it to it }
        return Evenement(a, debut, fin, a.reperes.heureDeDebut, a.reperes.heureDeFin)
    }

    /**
     * Faut-il écrire la commune après le lieu ? Pour une mairie, oui (« église, Fillols »), sauf si le lieu la nomme
     * déjà ; pour l'office de tourisme ou le Parc, le lieu dit déjà la commune (« Prades »).
     */
    fun communeApresLeLieu(lieu: String, commune: String, mairie: Boolean): Boolean =
        mairie && commune.isNotBlank() && !sansAccents(lieu).contains(sansAccents(commune))

    private fun sansAccents(t: String): String =
        Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "").lowercase()

    /**
     * Pour l'appli d'agenda du téléphone. Sans heure : la journée entière (ou plusieurs). Avec une heure : elle est
     * celle du Conflent ([FUSEAU]) ; sans heure de fin, l'appli d'agenda choisit la durée.
     */
    fun pourLAgenda(e: Evenement, lieu: String): PourLAgenda {
        val h = e.heure
        if (h == null) {
            return PourLAgenda(
                e.annonce.titre, lieu, e.annonce.lien, journeeEntiere = true,
                debut = e.debut.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                fin = e.fin.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            )
        }
        val debut = e.debut.atTime(h).atZone(FUSEAU).toInstant().toEpochMilli()
        val fin = e.heureDeFin?.let { e.fin.atTime(it).atZone(FUSEAU).toInstant().toEpochMilli() }?.takeIf { it > debut }
        return PourLAgenda(e.annonce.titre, lieu, e.annonce.lien, journeeEntiere = false, debut = debut, fin = fin)
    }

    /** Les heures des flux sont celles d'ici. */
    val FUSEAU: ZoneId = ZoneId.of("Europe/Paris")

    /** À venir (ou en cours) : du plus proche au plus lointain ; un événement commencé compte pour aujourd'hui. */
    fun aVenir(annonces: List<Annonce>, aujourdhui: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Evenement> =
        annonces.filter(::estEvenement).map { evenement(it, zone) }.filter { it.fin >= aujourdhui }
            .sortedWith(compareBy<Evenement> { maxOf(it.debut, aujourdhui) }.thenBy { it.annonce.titre })

    /** Passés depuis moins de trois mois : du plus récent au plus ancien. */
    fun passes(annonces: List<Annonce>, aujourdhui: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Evenement> {
        val limite = aujourdhui.minusMonths(MOIS_PASSES)
        return annonces.filter(::estEvenement).map { evenement(it, zone) }.filter { it.fin < aujourdhui && it.fin >= limite }
            .sortedWith(compareByDescending<Evenement> { it.debut }.thenBy { it.annonce.titre })
    }

    /** Cette semaine (jusqu'à dimanche), la semaine prochaine, ou plus tard. */
    fun periode(e: Evenement, aujourdhui: LocalDate): Periode {
        val jour = maxOf(e.debut, aujourdhui)
        val dimanche = aujourdhui.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        return when {
            jour <= dimanche -> Periode.CETTE_SEMAINE
            jour <= dimanche.plusWeeks(1) -> Periode.SEMAINE_PROCHAINE
            else -> Periode.PLUS_TARD
        }
    }

    fun parPeriode(evenements: List<Evenement>, aujourdhui: LocalDate): Map<Periode, List<Evenement>> =
        evenements.groupBy { periode(it, aujourdhui) }.toSortedMap()

    fun parMois(evenements: List<Evenement>): Map<YearMonth, List<Evenement>> =
        evenements.groupBy { YearMonth.from(it.debut) }
}
