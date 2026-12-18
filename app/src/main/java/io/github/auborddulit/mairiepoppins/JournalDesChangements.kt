package io.github.auborddulit.mairiepoppins

import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Une version du journal des changements, avec ses lignes en français et en anglais. */
data class VersionDuJournal(
    val version: String,
    val date: LocalDate?,
    val francais: List<String>,
    val anglais: List<String>,
)

/**
 * Lit CHANGELOG.md (copié dans l'APK) pour l'écran « Quoi de neuf ».
 * Forme attendue : « ## version — date », puis « ### Français » et « ### English »,
 * puis une ligne par changement commençant par « - ».
 */
object JournalDesChangements {
    fun lire(texte: String): List<VersionDuJournal> {
        val versions = mutableListOf<VersionDuJournal>()
        var titre: String? = null
        var date: LocalDate? = null
        var fr = mutableListOf<String>()
        var en = mutableListOf<String>()
        var langue: MutableList<String>? = null

        fun terminer() {
            titre?.let { versions += VersionDuJournal(it, date, fr.toList(), en.toList()) }
        }

        for (brute in texte.lines()) {
            val ligne = brute.trim()
            when {
                ligne.startsWith("### ") -> langue = when (ligne.removePrefix("### ").trim().lowercase()) {
                    "français", "francais" -> fr
                    "english" -> en
                    else -> null
                }
                ligne.startsWith("## ") -> {
                    terminer()
                    val morceaux = ligne.removePrefix("## ").split(" — ", " – ", limit = 2)
                    titre = morceaux[0].trim()
                    date = morceaux.getOrNull(1)?.trim()?.let(::lireDate)
                    fr = mutableListOf()
                    en = mutableListOf()
                    langue = null
                }
                ligne.startsWith("- ") -> langue?.add(ligne.removePrefix("- ").trim())
            }
        }
        terminer()
        return versions
    }

    private fun lireDate(texte: String): LocalDate? = try {
        LocalDate.parse(texte)
    } catch (_: DateTimeParseException) {
        null
    }
}
