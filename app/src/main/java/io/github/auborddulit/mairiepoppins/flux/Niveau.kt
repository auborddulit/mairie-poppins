package io.github.auborddulit.mairiepoppins.flux

/** Le niveau d'une alerte, du plus faible au plus fort : les couleurs des vigilances officielles. */
enum class Niveau {
    JAUNE, ORANGE, ROUGE;

    /** Orange ou rouge : la carte « Alertes en cours » du Fil est bordée de cette couleur. Le jaune reste discret. */
    val fort: Boolean get() = this != JAUNE
}

val CouleurMeteo.niveau: Niveau
    get() = when (this) {
        CouleurMeteo.JAUNE -> Niveau.JAUNE
        CouleurMeteo.ORANGE -> Niveau.ORANGE
        CouleurMeteo.ROUGE -> Niveau.ROUGE
    }

/** Sans vigilance (vert), pas de niveau. */
val CouleurCrues.niveau: Niveau?
    get() = when (this) {
        CouleurCrues.VERT -> null
        CouleurCrues.JAUNE -> Niveau.JAUNE
        CouleurCrues.ORANGE -> Niveau.ORANGE
        CouleurCrues.ROUGE -> Niveau.ROUGE
    }

/**
 * Massif : orange (2) ou rouge (3), les couleurs de la carte de la préfecture. Danger de feux : modéré (2) en jaune,
 * élevé (3) en orange, très élevé (4) en rouge, les couleurs de la Météo des forêts.
 */
val AlerteFeux.niveauDAlerte: Niveau
    get() = when (serie) {
        SerieFeux.MASSIF -> if (niveau >= 3) Niveau.ROUGE else Niveau.ORANGE
        SerieFeux.DANGER -> when {
            niveau >= 4 -> Niveau.ROUGE
            niveau == 3 -> Niveau.ORANGE
            else -> Niveau.JAUNE
        }
    }

/**
 * Le niveau que porte l'annonce d'une alerte, lu dans son identifiant ; null pour une annonce ordinaire, pour le vert
 * (fin d'une vigilance) et pour ce qui ne se lit pas. Sert à choisir la force de la notification.
 */
fun niveauDe(source: Source, annonce: Annonce): Niveau? = when (source.alerte) {
    TypeAlerte.METEO -> Meteo.lire(annonce)?.couleur?.niveau
    TypeAlerte.FEUX -> Feux.lire(annonce)?.niveauDAlerte
    TypeAlerte.CRUES -> Crues.couleur(annonce)?.niveau
    null -> null
}

/**
 * Cette annonce mérite une notification forte (elle s'affiche en haut de l'écran) : une alerte orange ou rouge,
 * le même seuil que le bord coloré de la carte « Alertes en cours ». Le jaune et la fin d'une vigilance restent discrets.
 */
fun notificationForte(source: Source, annonce: Annonce): Boolean = niveauDe(source, annonce)?.fort == true
