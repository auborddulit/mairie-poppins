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
    fun fichier(adresse: String): File = File(dossier, empreinte(adresse) + ".jpg")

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
        while (minOf(bornes.outWidth, bornes.outHeight) / (echantillon * 2) >= COTE) echantillon *= 2
        val image = BitmapFactory.decodeByteArray(octets, 0, octets.size, BitmapFactory.Options().apply { inSampleSize = echantillon }) ?: return
        val temporaire = File(destination.parentFile, destination.name + ".tmp")
        temporaire.outputStream().use { image.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        image.recycle()
        temporaire.renameTo(destination)
    }

    private fun empreinte(texte: String): String =
        MessageDigest.getInstance("SHA-1").digest(texte.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        /** Côté le plus petit visé, en pixels : assez pour une vignette de 68 × 56 dp sur un écran très dense. */
        const val COTE = 240
    }
}
