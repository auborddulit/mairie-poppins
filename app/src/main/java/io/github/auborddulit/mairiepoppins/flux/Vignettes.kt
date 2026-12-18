package io.github.auborddulit.mairiepoppins.flux

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.security.MessageDigest

/**
 * Les vignettes des annonces : téléchargées pendant la vérification, réduites et gardées
 * sur le téléphone (dossier « vignettes »). Elles s'affichent ensuite sans réseau.
 */
class Vignettes(private val dossier: File, private val telechargeur: Telechargeur) {
    fun fichier(adresse: String): File = File(dossier, empreinte(adresse) + "-$LARGEUR.jpg")

    /** Télécharge les vignettes qui manquent, et efface celles des annonces disparues. */
    fun preparer(annonces: List<Annonce>) {
        dossier.mkdirs()
        val voulues = annonces.mapNotNull { it.image }.distinct()
        for (adresse in voulues) {
            val f = fichier(adresse)
            if (f.exists()) continue
            val r = telechargeur.telecharger(adresse, tailleMax = 6 * 1024 * 1024, accepte = "image/*") as? Reponse.Recue ?: continue
            reduire(r.octets, f)
        }
        val gardees = voulues.map { fichier(it).name }.toSet()
        dossier.listFiles()?.filter { it.name !in gardees }?.forEach { it.delete() }
    }

    private fun reduire(octets: ByteArray, destination: File) {
        val bornes = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(octets, 0, octets.size, bornes)
        if (bornes.outWidth <= 0 || bornes.outHeight <= 0) return
        var echantillon = 1
        while (bornes.outWidth / (echantillon * 2) >= LARGEUR) echantillon *= 2
        val image = BitmapFactory.decodeByteArray(octets, 0, octets.size, BitmapFactory.Options().apply { inSampleSize = echantillon }) ?: return
        val temporaire = File(destination.parentFile, destination.name + ".tmp")
        temporaire.outputStream().use { image.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        image.recycle()
        temporaire.renameTo(destination)
    }

    private fun empreinte(texte: String): String =
        MessageDigest.getInstance("SHA-1").digest(texte.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        /**
         * Largeur gardée, en pixels (entre 720 et 1440) : assez pour l'image de l'écran Annonce,
         * et une seule image téléchargée par annonce. La carte de l'accueil en lit une version réduite.
         */
        const val LARGEUR = 720

        /** Lit une image gardée, réduite pour que son plus petit côté fasse au moins [cote] pixels. */
        fun lireReduite(fichier: File, cote: Int): android.graphics.Bitmap? {
            if (!fichier.exists()) return null
            val bornes = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(fichier.path, bornes)
            var echantillon = 1
            while (minOf(bornes.outWidth, bornes.outHeight) / (echantillon * 2) >= cote) echantillon *= 2
            return BitmapFactory.decodeFile(fichier.path, BitmapFactory.Options().apply { inSampleSize = echantillon })
        }
    }
}
