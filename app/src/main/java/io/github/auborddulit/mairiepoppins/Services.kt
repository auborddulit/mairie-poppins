package io.github.auborddulit.mairiepoppins

import android.content.Context
import android.util.Xml
import io.github.auborddulit.mairiepoppins.flux.Annuaire
import io.github.auborddulit.mairiepoppins.flux.CatalogueLocal
import io.github.auborddulit.mairiepoppins.flux.Depot
import io.github.auborddulit.mairiepoppins.flux.Images
import io.github.auborddulit.mairiepoppins.flux.PageOrigine
import io.github.auborddulit.mairiepoppins.flux.Pdfs
import io.github.auborddulit.mairiepoppins.flux.Telechargeur
import io.github.auborddulit.mairiepoppins.flux.Verificateur
import io.github.auborddulit.mairiepoppins.flux.Vignettes
import io.github.auborddulit.mairiepoppins.flux.userAgent
import io.github.auborddulit.mairiepoppins.maj.MiseAJour
import java.io.File

/**
 * Ce que les écrans partagent : une seule mémoire des annonces (pour qu'une annonce lue sur l'écran
 * Annonce le soit aussi sur l'accueil), un seul téléchargeur avec le User-Agent de l'appli.
 */
class Services private constructor(context: Context) {
    val telechargeur = Telechargeur(userAgent(BuildConfig.VERSION_NAME))

    /** Le catalogue de flux-conflent, repris du téléphone avant tout le reste : les réglages en ont besoin. */
    val catalogue = CatalogueLocal(File(context.filesDir, "catalogue.json"), telechargeur).also { it.charger() }
    val reglages = Reglages(context)
    val depot = Depot(File(context.filesDir, "annonces.json"))
    val vignettes = Vignettes(File(context.filesDir, "vignettes"), telechargeur)
    val pdfs = Pdfs(File(context.cacheDir, "pdf"), telechargeur)
    val images = Images(File(context.cacheDir, "images"), telechargeur)
    val pageOrigine = PageOrigine(telechargeur)
    val verificateur = Verificateur(depot, telechargeur, { Xml.newPullParser() }, reglages::adresseFlux)
    val annuaire = Annuaire(File(context.filesDir, "infos.json"), telechargeur)

    val miseAJour = MiseAJour(context, telechargeur)

    companion object {
        @Volatile
        private var instance: Services? = null

        fun de(context: Context): Services =
            instance ?: synchronized(this) { instance ?: Services(context.applicationContext).also { instance = it } }
    }
}
