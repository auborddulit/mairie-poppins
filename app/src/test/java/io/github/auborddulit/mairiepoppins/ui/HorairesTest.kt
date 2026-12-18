package io.github.auborddulit.mairiepoppins.ui

import io.github.auborddulit.mairiepoppins.flux.Intervalle
import io.github.auborddulit.mairiepoppins.flux.Plage
import org.junit.Assert.assertEquals
import org.junit.Test

class HorairesTest {
    private val fr = MotsHoraires(
        jours = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche"),
        et = "et",
        duAu = { a, b -> "du $a au $b" },
        heure = { m -> if (m % 60 == 0) "${m / 60}\u00A0h" else "${m / 60}\u00A0h\u00A0%02d".format(m % 60) },
        intervalle = { a, b -> "$a – $b" },
    )
    private val matin = Intervalle(8 * 60, 12 * 60)
    private val apresMidi = Intervalle(14 * 60, 18 * 60)

    @Test
    fun joursAuxMemesHeuresReunis() {
        // Comme Fillols : mardi et vendredi, le matin.
        assertEquals(listOf("Mardi et vendredi, 8\u00A0h – 12\u00A0h"), lignesHoraires(listOf(Plage(2, 2, listOf(matin)), Plage(5, 5, listOf(matin))), fr))
    }

    @Test
    fun suiteDeJours() {
        assertEquals(
            listOf("Du lundi au vendredi, 8\u00A0h – 12\u00A0h et 14\u00A0h – 18\u00A0h"),
            lignesHoraires(listOf(Plage(1, 5, listOf(matin, apresMidi))), fr),
        )
        assertEquals(listOf("Lundi et mardi, 8\u00A0h – 12\u00A0h"), lignesHoraires(listOf(Plage(1, 2, listOf(matin))), fr))
        assertEquals(
            listOf("Du lundi au mercredi et vendredi, 8\u00A0h – 12\u00A0h"),
            lignesHoraires(listOf(Plage(1, 3, listOf(matin)), Plage(5, 5, listOf(matin))), fr),
        )
    }

    @Test
    fun heuresDifferentesSurDeuxLignes() {
        val court = Intervalle(9 * 60, 11 * 60 + 30)
        val long = listOf(court, Intervalle(15 * 60, 18 * 60))
        assertEquals(
            listOf("Lundi et jeudi, 9\u00A0h – 11\u00A0h\u00A030 et 15\u00A0h – 18\u00A0h", "Mardi et vendredi, 9\u00A0h – 11\u00A0h\u00A030"),
            lignesHoraires(listOf(Plage(1, 1, long), Plage(2, 2, listOf(court)), Plage(4, 4, long), Plage(5, 5, listOf(court))), fr),
        )
    }

    @Test
    fun commentaireGarde() {
        assertEquals(
            listOf("Mercredi, 8\u00A0h – 12\u00A0h · sur rendez-vous"),
            lignesHoraires(listOf(Plage(3, 3, listOf(matin), "sur rendez-vous")), fr),
        )
        assertEquals(emptyList<String>(), lignesHoraires(emptyList(), fr))
    }
}
