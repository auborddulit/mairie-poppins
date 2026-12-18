package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Intervalle
import io.github.auborddulit.mairiepoppins.flux.Plage

/** Les mots pour écrire des horaires dans la langue de l'appli (voir [motsHoraires]). */
class MotsHoraires(
    /** Lundi … dimanche, tels qu'au milieu d'une phrase (« lundi », « Monday »). */
    val jours: List<String>,
    /** « et », « and ». */
    val et: String,
    /** « du lundi au vendredi », « Monday to Friday ». */
    val duAu: (String, String) -> String,
    /** « 8 h 30 », « 8:30 » (minutes depuis minuit). */
    val heure: (Int) -> String,
    /** « 8 h – 12 h ». */
    val intervalle: (String, String) -> String,
)

/**
 * Les horaires de l'annuaire en lignes lisibles : les jours qui ont les mêmes heures sont réunis.
 * « Mardi et vendredi, 8 h – 12 h » ; « Du lundi au vendredi, 8 h – 12 h et 14 h – 18 h ».
 */
fun lignesHoraires(plages: List<Plage>, mots: MotsHoraires): List<String> {
    // Jour → (heures, commentaire), dans l'ordre de la semaine.
    val parJour = sortedMapOf<Int, Pair<List<Intervalle>, String>>()
    plages.forEach { p ->
        (p.jourDebut..p.jourFin).forEach { j ->
            val avant = parJour[j]
            parJour[j] = if (avant == null) p.heures to p.commentaire
            else (avant.first + p.heures).sortedBy { it.debut } to listOf(avant.second, p.commentaire).filter { it.isNotEmpty() }.joinToString(" · ")
        }
    }
    val groupes = parJour.entries.groupBy({ it.value }, { it.key })
    return groupes.map { (cle, jours) ->
        val (heures, commentaire) = cle
        val texteJours = texteDesJours(jours, mots)
        val texteHeures = heures.joinToString(" ${mots.et} ") { mots.intervalle(mots.heure(it.debut), mots.heure(it.fin)) }
        val ligne = listOf(texteJours, texteHeures).filter { it.isNotEmpty() }.joinToString(", ")
        (if (commentaire.isEmpty()) ligne else "$ligne · $commentaire").replaceFirstChar { it.uppercaseChar() }
    }
}

/** « lundi, mercredi et vendredi », « du lundi au jeudi et samedi ». */
private fun texteDesJours(jours: List<Int>, mots: MotsHoraires): String {
    val suites = mutableListOf<MutableList<Int>>()
    jours.sorted().forEach { j -> if (suites.lastOrNull()?.last() == j - 1) suites.last() += j else suites += mutableListOf(j) }
    val morceaux = suites.flatMap { s ->
        if (s.size >= 3) listOf(mots.duAu(mots.jours[s.first() - 1], mots.jours[s.last() - 1])) else s.map { mots.jours[it - 1] }
    }
    return if (morceaux.size <= 1) morceaux.joinToString() else morceaux.dropLast(1).joinToString(", ") + " ${mots.et} " + morceaux.last()
}
