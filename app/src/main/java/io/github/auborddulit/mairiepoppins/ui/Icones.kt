package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.auborddulit.mairiepoppins.flux.Genre
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.TypeAlerte

/**
 * Icônes propres à l'appli, au trait comme celles du kit (24 × 24, trait de 1,8, bouts ronds).
 * Elles prennent la couleur qu'on leur donne (`tint`). Le kit n'a pas (encore) ces dessins.
 */
object Icones {
    val Mairie: ImageVector by lazy {
        icone("Mairie", "M3.5 20.5h17M5.5 20.5V11h13v9.5M4 11l8-5 8 5", "M9 20.5v-5.5M12 20.5v-5.5M15 20.5v-5.5", "M12 6V2.5l3 1-3 1")
    }
    val Montagne: ImageVector by lazy {
        icone("Montagne", "M2.5 19.5l6.5-10 3.5 5 2.5-3.5 6.5 8.5z", "M7 12.6l2-3 1.5 2.2M13.6 12.5l1.4-1.5 1.6 2")
    }
    val Image: ImageVector by lazy {
        icone("Image", "M5.5 5h13a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
            "M7.4 10a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0z", "M4 17l5-4.5 4 3.5 2.5-2 4.5 3.5")
    }
    val HorsLigne: ImageVector by lazy {
        icone("HorsLigne", "M7 18h10.5a3.5 3.5 0 0 0 .6-6.95A5.5 5.5 0 0 0 7.6 9.2 4.4 4.4 0 0 0 7 18z", "M4 4l16 16")
    }
    val Alerte: ImageVector by lazy { icone("Alerte", "M12 4l9 16H3z", "M12 10v4.5M12 17.2v.1") }
    val Partager: ImageVector by lazy {
        icone("Partager", "M14.7 5.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0z", "M4.2 12a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0z",
            "M14.7 18.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0z", "M8.6 10.8l6.3-4M8.6 13.2l6.3 4")
    }
    val Fichier: ImageVector by lazy { icone("Fichier", "M6 3h8l4 4v14H6z", "M14 3v4h4") }
    private const val CLOCHE = "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z"
    private const val BATTANT = "M10 20.5a2 2 0 0 0 4 0"
    val Cloche: ImageVector by lazy { icone("Cloche", CLOCHE, BATTANT) }
    val ClocheCoupee: ImageVector by lazy { icone("ClocheCoupee", CLOCHE, BATTANT, "M4 4l16 16") }
    val Horloge: ImageVector by lazy { icone("Horloge", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0z", "M12 7.5V12l3 2") }
    val Telephone: ImageVector by lazy {
        icone("Telephone", "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A16 16 0 0 1 4 5a1 1 0 0 1 1-1z")
    }
    val Courriel: ImageVector by lazy {
        icone("Courriel", "M5.5 6h13a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z", "M4 7l8 6 8-6")
    }
    val Lieu: ImageVector by lazy {
        icone("Lieu", "M12 21s-6-5.5-6-11a6 6 0 0 1 12 0c0 5.5-6 11-6 11z", "M9.8 10a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0-4.4 0z")
    }

    /** Hauteur d'eau : deux vagues et une flèche vers le niveau. */
    val Vague: ImageVector by lazy {
        icone("Vague", "M3 15c3-3 6 3 9 0s6 3 9 0", "M3 19.5c3-3 6 3 9 0s6 3 9 0", "M12 3v8M8.5 7.5L12 11l3.5-3.5")
    }

    /** Feux de forêt : une flamme. */
    val Flamme: ImageVector by lazy {
        icone(
            "Flamme",
            "M12 21c-3.9 0-6.5-2.6-6.5-6.2 0-3.4 2.4-5.4 3.6-8.3.9 1.6 1.2 2.9 1.1 4.2 1.7-1.3 2.9-3.6 2.7-7.2 3.2 2.3 5.6 6 5.6 10.6 0 4-2.7 6.9-6.5 6.9z",
            "M12 21c-1.7 0-2.8-1.2-2.8-2.8 0-1.8 1.6-2.7 2.3-4.3 1.6 1.2 3.3 2.5 3.3 4.4 0 1.6-1.1 2.7-2.8 2.7z",
        )
    }

    /** Onglets du bas (maquettes 49 à 53). */
    /** Un chevron vers le bas (la puce « Commune » ouvre une liste, un bandeau se déplie) et vers le haut (il se replie). */
    val Bas: ImageVector by lazy { icone("Bas", "M6.5 9.5l5.5 5.5 5.5-5.5") }
    val Haut: ImageVector by lazy { icone("Haut", "M6.5 14.5l5.5-5.5 5.5 5.5") }
    /** Une flèche qui descend sur une ligne : une nouvelle version de l'appli à télécharger. */
    val Telecharger: ImageVector by lazy { icone("Telecharger", "M12 4v10.5M7.5 10.5L12 15l4.5-4.5M5 19.5h14") }
    /** Une flèche qui sort d'un cadre : le lien ouvre le navigateur. */
    val Externe: ImageVector by lazy { icone("Externe", "M14 5h5v5M19 5l-8 8M11 7H6v11h11v-5") }
    /** Deux flèches qui s'écartent : l'image s'ouvre en grand. */
    val Agrandir: ImageVector by lazy { icone("Agrandir", "M14.5 4.5h5v5M19.5 4.5l-6 6M9.5 19.5h-5v-5M4.5 19.5l6-6") }
    val Fil: ImageVector by lazy { icone("Fil", "M4 6.5h16M4 12h16M4 17.5h10") }
    val Agenda: ImageVector by lazy { icone("Agenda", "M6 5.5h12a2 2 0 0 1 2 2v10.5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7.5a2 2 0 0 1 2-2z", "M4 10h16M8.5 3.5v4M15.5 3.5v4") }

    /** Vigilance météo : un nuage et un éclair. */
    val Nuage: ImageVector by lazy { icone("Nuage", "M7 15h10.5a3.5 3.5 0 0 0 .3-7 5.5 5.5 0 0 0-10.6 1A3 3 0 0 0 7 15z", "M12.5 12.5l-2 4h3l-2 4") }

    /**
     * L'icône d'une source : celle de son alerte (flamme pour les feux, nuage pour la météo, eau pour les crues), sinon
     * de son genre. Le triangle [Alerte] reste pour les problèmes (site muet, pas un flux…).
     */
    fun pour(source: Source): ImageVector = when (source.alerte) {
        TypeAlerte.CRUES -> Vague
        TypeAlerte.FEUX -> Flamme
        TypeAlerte.METEO -> Nuage
        else -> pour(source.genre)
    }

    fun pour(genre: Genre): ImageVector = when (genre) {
        Genre.MAIRIE -> Mairie
        Genre.INTERCOMMUNALITE -> Montagne
        Genre.ALERTE -> Alerte
        Genre.TERRITOIRE -> Lieu
    }

    /** Une icône au trait, faite ailleurs dans l'appli (recherche). */
    fun trait(nom: String, vararg chemins: String): ImageVector = icone(nom, *chemins)

    private fun icone(nom: String, vararg chemins: String): ImageVector =
        ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f).apply {
            chemins.forEach {
                addPath(
                    pathData = addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
