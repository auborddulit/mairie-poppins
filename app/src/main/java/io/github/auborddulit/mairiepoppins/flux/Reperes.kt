package io.github.auborddulit.mairiepoppins.flux

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

/**
 * Ce que les flux de flux-conflent disent eux-mêmes d'une entrée (docs/demandes-flux-conflent.md, § 2), avec des
 * mots fixes : l'appli n'a plus à deviner. Tout est facultatif : sans ces balises, elle devine comme avant.
 *
 * - [rubrique] : `<category domain="rubrique">` (annonces, agenda, documents, alertes) ;
 * - [type] : `<category domain="type">` (conseil, deliberations, arretes, bulletins, autres) ;
 * - [commune] : `<category domain="commune">`, le code INSEE ;
 * - [debut], [fin], [lieu] : `ev:startdate`, `ev:enddate`, `ev:location` (module « événement » du RSS) ;
 * - [date] : `dc:date` d'un document, la date de la séance ou de l'acte (« 2026-06-09 », « 2025-06 », « 2024 »).
 *
 * Les dates sont gardées telles qu'écrites (AAAA-MM-JJ) : elles se lisent avec [jourDeDebut], [jourDeFin], [dateDuDocument].
 */
@Serializable
data class Reperes(
    val rubrique: String? = null,
    val type: String? = null,
    val commune: String? = null,
    val debut: String? = null,
    val fin: String? = null,
    val lieu: String? = null,
    val date: String? = null,
) {
    /** Le premier jour de l'événement ; null si le flux ne le donne pas, ou mal. */
    val jourDeDebut: LocalDate? get() = jour(debut)

    /** Le dernier jour de l'événement : le premier s'il n'y en a pas d'autre (ou s'il est avant le premier). */
    val jourDeFin: LocalDate? get() = jourDeDebut?.let { d -> jour(fin)?.takeIf { it >= d } ?: d }

    /**
     * L'heure de début, quand le flux la donne (« 2026-12-20T18:00:00+01:00 » → 18 h) ; null pour un jour seul.
     * C'est l'heure telle qu'écrite, celle du Conflent, quel que soit le fuseau du téléphone.
     */
    val heureDeDebut: LocalTime? get() = jourDeDebut?.let { heure(debut) }

    /** L'heure de fin, quand le flux la donne. */
    val heureDeFin: LocalTime? get() = jourDeDebut?.let { heure(fin) }

    /** La date de la séance ou de l'acte, à l'année, au mois ou au jour près. */
    val dateDuDocument: DateDuTitre? get() = date?.let(::dateIso)

    companion object {
        const val RUBRIQUE = "rubrique"
        const val TYPE = "type"
        const val COMMUNE = "commune"

        private val ISO = Regex("""^(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?$""")

        /** « 2026-12-20 » ou « 2026-12-20T18:00:00+01:00 » → le 20 décembre 2026. */
        private fun jour(texte: String?): LocalDate? =
            texte?.trim()?.takeIf { it.length >= 10 }?.let { runCatching { LocalDate.parse(it.substring(0, 10)) }.getOrNull() }

        /** « 2026-12-20T18:00:00+01:00 » ou « 2026-12-20T18:00 » → 18 h ; null sans heure, ou si elle est mal écrite. */
        private fun heure(texte: String?): LocalTime? {
            val t = texte?.trim()?.takeIf { it.length >= 16 && it[10] == 'T' } ?: return null
            return runCatching { LocalTime.parse(t.substring(11, 16)) }.getOrNull()
        }

        /** Une date sans heure, à l'année, au mois ou au jour près (et non une date de publication avec l'heure). */
        fun estDateSeule(texte: String): Boolean = ISO.matches(texte.trim())

        private fun dateIso(texte: String): DateDuTitre? {
            val m = ISO.matchEntire(texte.trim()) ?: return null
            val annee = m.groupValues[1].toInt()
            val mois = m.groupValues[2].takeIf { it.isNotEmpty() }?.toInt()
            val jour = m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt()
            return when {
                jour != null -> runCatching { LocalDate.of(annee, mois!!, jour) }.getOrNull()?.let { DateDuTitre(annee, mois, jour) }
                mois != null -> DateDuTitre(annee, mois).takeIf { mois in 1..12 }
                else -> DateDuTitre(annee)
            }
        }
    }
}
