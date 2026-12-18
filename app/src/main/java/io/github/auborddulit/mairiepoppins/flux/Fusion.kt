package io.github.auborddulit.mairiepoppins.flux

/** Range les entrées lues d'une source parmi les annonces déjà sur le téléphone. */
object Fusion {
    /** Une annonce sortie du flux reste sur le téléphone tant qu'elle a moins de 90 jours. */
    const val DUREE_GARDE: Long = 90L * 24 * 3600 * 1000

    /** Au plus tant d'annonces par source. */
    const val MAXIMUM_PAR_SOURCE = 100

    /**
     * [premiereLecture] : première lecture réussie de cette source (ou de sa nouvelle adresse).
     * Les annonces déjà publiées ne sont alors pas « Nouveau » (cahier des charges, § 4).
     */
    fun fusionner(
        existantes: List<Annonce>,
        source: String,
        lues: List<EntreeLue>,
        maintenant: Long,
        premiereLecture: Boolean,
    ): List<Annonce> {
        val autres = existantes.filter { it.source != source }
        val avant = existantes.filter { it.source == source }.associateBy { it.id }
        val vus = mutableSetOf<String>()
        val presentes = lues.mapNotNull { e ->
            val id = "$source:${e.guid}"
            if (!vus.add(id)) return@mapNotNull null
            val a = avant[id]
            Annonce(
                id = id, source = source, titre = e.titre, lien = e.lien,
                date = e.date ?: a?.date ?: maintenant,
                vueLe = a?.vueLe ?: maintenant,
                extrait = e.extrait, image = e.image, pdfs = e.pdfs,
                lue = a?.lue ?: premiereLecture,
                deDepart = a?.deDepart ?: premiereLecture,
                texte = e.texte, texteComplet = e.complet, categories = e.categories, reperes = e.reperes,
                // Le texte lu sur la page d'origine reste, tant que l'annonce pointe vers la même page.
                textePage = a?.textePage?.takeIf { a.lien == e.lien },
            )
        }
        val sorties = avant.values.filter { it.id !in vus && maintenant - it.date < DUREE_GARDE }.map { it.copy(horsFlux = true) }
        val gardees = trier(presentes + sorties).take(MAXIMUM_PAR_SOURCE)
        return trier(autres + gardees)
    }

    /** De la plus récente à la plus ancienne. */
    fun trier(annonces: List<Annonce>): List<Annonce> = annonces.sortedWith(compareByDescending<Annonce> { it.date }.thenBy { it.id })

    /** Faut-il vérifier en ouvrant l'appli ? Oui si la dernière vérification date de plus de 3 heures. */
    fun doitVerifierALOuverture(derniere: Long?, maintenant: Long): Boolean =
        derniere == null || maintenant - derniere >= DELAI_OUVERTURE || maintenant < derniere

    const val DELAI_OUVERTURE: Long = 3L * 3600 * 1000
}
