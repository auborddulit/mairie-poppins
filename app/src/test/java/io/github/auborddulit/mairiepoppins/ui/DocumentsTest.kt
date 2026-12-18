package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.DateDuTitre
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Reperes
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Sources
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentsTest {
    private fun d(titre: String, categorie: String? = null, date: Long = 0) =
        DocumentDe(Sources.FILLOLS, Document(titre, "https://exemple.fr/${titre.hashCode()}.pdf", date, listOfNotNull(categorie)))

    private val docs = listOf(
        d("Pv conseil municipal du 09 juin 2026", "Comptes rendus du conseil municipal"),
        d("Pv conseil municipal du 18 novembre 2025", "Comptes rendus du conseil municipal"),
        d("Pv conseil municipal du 15 décembre 2026", "Comptes rendus du conseil municipal"),
        d("La Fulla n° 31", "La Fulla", date = 2),
        d("La Fulla n° 30", "La Fulla", date = 1),
        d("019-2026 arrete permanent limitation 30km_h 12.08.2026", "Documents officiels et arrêtés"),
        d("Affiche loto"),
    )

    @Test
    fun `les puces gardent un type, la recherche ignore accents et majuscules`() {
        assertEquals(3, chercher(docs, Rubrique.CONSEIL, "").size)
        assertEquals(listOf("019-2026 arrete permanent limitation 30km_h 12.08.2026"), chercher(docs, Rubrique.ACTES, "").map { it.document.titre })
        assertEquals(2, chercher(docs, null, "FULLA").size)
        assertEquals(1, chercher(docs, null, "arrêté limitation").size)
        assertEquals(0, chercher(docs, Rubrique.BULLETIN, "conseil").size)
        // Une affiche jointe à une annonce n'est que sous « Tous ».
        assertEquals(7, chercher(docs, null, "").size)
        assertEquals(null, docs.last().type)
    }

    @Test
    fun `par année du titre, la plus récente d'abord, puis sans date`() {
        val groupes = parAnnee(docs)
        assertEquals(listOf(2026, 2025, null), groupes.map { it.first })
        assertEquals(
            listOf("Pv conseil municipal du 15 décembre 2026", "019-2026 arrete permanent limitation 30km_h 12.08.2026", "Pv conseil municipal du 09 juin 2026"),
            groupes[0].second.map { it.document.titre },
        )
        // Sans date : d'après la date du flux, la plus récente d'abord.
        assertEquals(listOf("La Fulla n° 31", "La Fulla n° 30", "Affiche loto"), groupes[2].second.map { it.document.titre })
    }

    @Test
    fun `la date et le type donnés par le flux passent avant le titre`() {
        fun r(titre: String, reperes: Reperes) = DocumentDe(Sources.FILLOLS, Document(titre, "https://exemple.fr/${titre.hashCode()}.pdf", 0, reperes = reperes))
        val seance = r("Compte rendu de la séance", Reperes(type = "conseil", date = "2026-06-09"))
        val fulla = r("La Fulla d'été 2024", Reperes(type = "bulletins", date = "2025-06"))
        val plan = r("Plan du village 2019", Reperes(type = "autres"))
        assertEquals(DateDuTitre(2026, 6, 9), seance.dateDuTitre)
        // Le flux dit juin 2025, le titre dit 2024 : le flux gagne.
        assertEquals(DateDuTitre(2025, 6), fulla.dateDuTitre)
        // Sans date du flux, celle du titre.
        assertEquals(DateDuTitre(2019), plan.dateDuTitre)
        // Une date illisible est ignorée.
        assertEquals(DateDuTitre(2026, 6, 9), r("Pv du 09 juin 2026", Reperes(date = "2026-13-45")).dateDuTitre)
        assertEquals(listOf(Rubrique.CONSEIL, Rubrique.BULLETIN, null), listOf(seance, fulla, plan).map { it.type })
        assertEquals(listOf(2026, 2025, 2019), parAnnee(listOf(plan, fulla, seance)).map { it.first })
    }
}
