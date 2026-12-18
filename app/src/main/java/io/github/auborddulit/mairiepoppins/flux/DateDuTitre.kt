package io.github.auborddulit.mairiepoppins.flux

/**
 * La date écrite dans le titre d'un document : la seule fiable, car la date des flux fabriqués est celle où la
 * fabrique a vu le document (choix du 18 décembre 2026 : grouper par l'année du titre, sinon « Sans date »).
 * [mois] et [jour] sont nuls quand le titre ne les donne pas (« Rapport 2024 », « Bulletin décembre 2026 »).
 */
data class DateDuTitre(val annee: Int, val mois: Int? = null, val jour: Int? = null) : Comparable<DateDuTitre> {
    override fun compareTo(other: DateDuTitre): Int =
        compareValuesBy(this, other, { it.annee }, { it.mois ?: 0 }, { it.jour ?: 0 })

    companion object {
        private val MOIS = listOf(
            "janvier", "fevrier", "mars", "avril", "mai", "juin", "juillet", "aout", "septembre", "octobre", "novembre", "decembre",
        )
        private val NOMS = MOIS.joinToString("|")
        private val JOUR_MOIS_AN = Regex("""\b(\d{1,2})(?:er)?\s+($NOMS)\s+(\d{4}|\d{2})\b""")
        private val CHIFFRES = Regex("""\b(\d{1,2})[./](\d{1,2})[./](\d{4}|\d{2})\b""")
        private val MOIS_AN = Regex("""\b($NOMS)\s+(\d{4})\b""")
        private val AN = Regex("""\b(19[89]\d|20\d\d)\b""")

        /** « Pv conseil municipal du 09 juin 2026 à 17h30 », « Deliberations-CM-du-29-mars-23 », « 12.08.2026 »… */
        fun lire(titre: String): DateDuTitre? {
            val t = Rubriques.simplifier(titre).replace('-', ' ')
            JOUR_MOIS_AN.find(t)?.let { m ->
                val (j, mo, an) = m.destructured
                valide(annee(an), MOIS.indexOf(mo) + 1, j.toInt())?.let { return it }
            }
            CHIFFRES.find(t)?.let { m ->
                val (j, mo, an) = m.destructured
                valide(annee(an), mo.toInt(), j.toInt())?.let { return it }
            }
            MOIS_AN.find(t)?.let { m -> return DateDuTitre(m.groupValues[2].toInt(), MOIS.indexOf(m.groupValues[1]) + 1) }
            return AN.findAll(t).lastOrNull()?.let { DateDuTitre(it.value.toInt()) }
        }

        private fun annee(texte: String): Int = if (texte.length == 2) 2000 + texte.toInt() else texte.toInt()

        private fun valide(annee: Int, mois: Int, jour: Int): DateDuTitre? =
            runCatching { java.time.LocalDate.of(annee, mois, jour) }.getOrNull()?.takeIf { annee in 1980..2099 }
                ?.let { DateDuTitre(annee, mois, jour) }
    }
}
