package io.github.auborddulit.mairiepoppins.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.auborddulit.mairiepoppins.R
import java.time.Instant
import java.time.LocalTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Où tombe une date par rapport à aujourd'hui. */
enum class Jour { AUJOURDHUI, HIER, CETTE_ANNEE, AVANT }

fun jour(ms: Long, maintenant: Long, zone: ZoneId = ZoneId.systemDefault()): Jour {
    val d = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val ajd = Instant.ofEpochMilli(maintenant).atZone(zone).toLocalDate()
    return when {
        d == ajd || d.isAfter(ajd) -> Jour.AUJOURDHUI
        d == ajd.minusDays(1) -> Jour.HIER
        d.year == ajd.year -> Jour.CETTE_ANNEE
        else -> Jour.AVANT
    }
}

private fun locale(): Locale = Locale.getDefault()

/** La langue de l'appli (celle choisie dans Réglages, ou celle du téléphone). */
@Composable
internal fun langue(): Locale = LocalConfiguration.current.locales[0] ?: locale()

/** En français, « 11 h 20 » et « 18 h » (typographie française) ; ailleurs, l'heure à la façon de la langue. */
@Composable
fun heure(ms: Long): String = heure(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime())

/** La même, pour une heure déjà lue (celle d'un événement). */
@Composable
fun heure(t: LocalTime): String {
    val l = langue()
    if (!heureALaFrancaise(l)) return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(l).format(t)
    return if (t.minute == 0) stringResource(R.string.horaires_heure_pile, t.hour) else stringResource(R.string.horaires_heure_minutes, t.hour, t.minute)
}

/** L'heure s'écrit « 11 h 20 » dans cette langue (le français, où qu'on le parle). */
internal fun heureALaFrancaise(l: Locale): Boolean = l.language == "fr"

/** « 15 déc. » (ou « 15 déc. 2025 » pour une autre année). */
@Composable
fun jourEtMois(ms: Long, avecAnnee: Boolean): String {
    val l = langue()
    val motif = DateFormat.getBestDateTimePattern(l, if (avecAnnee) "dMMMy" else "dMMM")
    return DateTimeFormatter.ofPattern(motif, l).format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate())
}

/** « 9 oct. », ou « 9 oct. 2025 » pour une autre année (documents, infos pratiques). */
@Composable
fun dateCourte(ms: Long, maintenant: Long): String {
    val zone = ZoneId.systemDefault()
    val memeAnnee = Instant.ofEpochMilli(ms).atZone(zone).year == Instant.ofEpochMilli(maintenant).atZone(zone).year
    return jourEtMois(ms, !memeAnnee)
}

/** Date d'une carte : « Aujourd'hui, 11:20 », « Hier », « 15 déc. ». */
@Composable
fun dateDeCarte(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.date_aujourdhui, heure(ms))
    Jour.HIER -> stringResource(R.string.date_hier)
    Jour.CETTE_ANNEE -> jourEtMois(ms, false)
    Jour.AVANT -> jourEtMois(ms, true)
}

/** « Vérifié aujourd'hui à 12:00 », « Vérifié hier à 18:02 », « Vérifié le 15 déc. à 18:02 ». */
@Composable
fun verifieLe(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.verifie_aujourdhui, heure(ms))
    Jour.HIER -> stringResource(R.string.verifie_hier, heure(ms))
    Jour.CETTE_ANNEE -> stringResource(R.string.verifie_le, jourEtMois(ms, false), heure(ms))
    Jour.AVANT -> stringResource(R.string.verifie_le, jourEtMois(ms, true), heure(ms))
}

/** Sous « Vérifié 4 fois par jour » : « Seulement avec du réseau. Dernière vérification : aujourd'hui à 12:00. » */
@Composable
fun derniereVerification(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.verification_aujourdhui, heure(ms))
    Jour.HIER -> stringResource(R.string.verification_hier, heure(ms))
    Jour.CETTE_ANNEE -> stringResource(R.string.verification_le, jourEtMois(ms, false), heure(ms))
    Jour.AVANT -> stringResource(R.string.verification_le, jourEtMois(ms, true), heure(ms))
}

/** « aujourd'hui à 10:00 », « hier à 18:02 », « le 15 déc. à 18:02 » (après « depuis », « retour au vert »). */
@Composable
fun depuisLe(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.quand_aujourdhui, heure(ms))
    Jour.HIER -> stringResource(R.string.quand_hier, heure(ms))
    Jour.CETTE_ANNEE -> stringResource(R.string.quand_le, jourEtMois(ms, false), heure(ms))
    Jour.AVANT -> stringResource(R.string.quand_le, jourEtMois(ms, true), heure(ms))
}

/** « Annonces de la vérification d'aujourd'hui à 8:02. », etc. */
@Composable
fun annoncesDeLaVerification(ms: Long, maintenant: Long): String = when (jour(ms, maintenant)) {
    Jour.AUJOURDHUI -> stringResource(R.string.annonces_verif_aujourdhui, heure(ms))
    Jour.HIER -> stringResource(R.string.annonces_verif_hier, heure(ms))
    Jour.CETTE_ANNEE -> stringResource(R.string.annonces_verif_le, jourEtMois(ms, false), heure(ms))
    Jour.AVANT -> stringResource(R.string.annonces_verif_le, jourEtMois(ms, true), heure(ms))
}

/** Le jour d'un événement, en tête de sa carte : « Samedi 26 décembre » (avec l'année si ce n'est pas celle-ci). */
@Composable
fun jourLong(d: LocalDate, aujourdhui: LocalDate): String {
    val l = langue()
    val motif = DateFormat.getBestDateTimePattern(l, if (d.year == aujourdhui.year) "EEEEdMMMM" else "EEEEdMMMMy")
    return DateTimeFormatter.ofPattern(motif, l).format(d).replaceFirstChar { it.titlecase(l) }
}

/** « 15 décembre » (avec l'année si ce n'est pas celle-ci) : les jours d'un événement qui en dure plusieurs. */
@Composable
fun jourEtMoisEntier(d: LocalDate, aujourdhui: LocalDate): String {
    val l = langue()
    val motif = DateFormat.getBestDateTimePattern(l, if (d.year == aujourdhui.year) "dMMMM" else "dMMMMy")
    return DateTimeFormatter.ofPattern(motif, l).format(d)
}

/** Date de l'écran Annonce : « mardi 15 décembre » (ou « mardi 15 décembre 2025 » pour une autre année). */
@Composable
fun dateLongue(ms: Long, maintenant: Long): String {
    val l = langue()
    val zone = ZoneId.systemDefault()
    val d = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val memeAnnee = d.year == Instant.ofEpochMilli(maintenant).atZone(zone).year
    val motif = DateFormat.getBestDateTimePattern(l, if (memeAnnee) "EEEEdMMMM" else "EEEEdMMMMy")
    return DateTimeFormatter.ofPattern(motif, l).format(d)
}
