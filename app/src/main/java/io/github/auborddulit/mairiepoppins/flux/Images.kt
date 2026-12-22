package io.github.auborddulit.mairiepoppins.flux

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.security.MessageDigest

/**
 * L'image d'origine d'une annonce, pour la voir en grand (lot 6) : jamais téléchargée d'avance, comme les PDF.
 * Un toucher sur l'image la télécharge dans le cache de l'appli (dossier « images »), où elle reste une semaine.
 * La vignette gardée par [Vignettes] (720 points de large) ne suffit pas pour lire une affiche.
 */
class Images(private val dossier: File, private val telechargeur: Telechargeur) {
    fun fichier(adresse: String): File = File(dossier, empreinte(adresse))

    /** L'image d'origine si elle est déjà dans le cache. */
    fun dejaLa(adresse: String): File? = fichier(adresse).takeIf { it.exists() && it.length() > 0 }

    /** Télécharge l'image d'origine (si elle n'est pas déjà là) ; null si c'est impossible ou si ce n'est pas une image. */
    fun telecharger(adresse: String, maintenant: Long = System.currentTimeMillis()): File? {
        dossier.mkdirs()
        nettoyer(maintenant)
        dejaLa(adresse)?.let { return it }
        val r = telechargeur.telecharger(adresse, tailleMax = TAILLE_MAX, accepte = "image/*") as? Reponse.Recue ?: return null
        if (!estUneImage(r.octets)) return null
        val f = fichier(adresse)
        val temporaire = File(dossier, f.name + ".tmp")
        temporaire.writeBytes(r.octets)
        return if (temporaire.renameTo(f)) f else null
    }

    /** Efface les images ouvertes il y a plus d'une semaine. */
    private fun nettoyer(maintenant: Long) {
        dossier.listFiles()?.filter { maintenant - it.lastModified() > GARDE }?.forEach { it.delete() }
    }

    private fun empreinte(texte: String): String =
        MessageDigest.getInstance("SHA-1").digest(texte.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        const val TAILLE_MAX = 12 * 1024 * 1024
        private const val GARDE = 7L * 24 * 3600 * 1000

        /** Le plus grand côté d'une image montrée en grand : assez pour lire une affiche, sans remplir la mémoire. */
        const val COTE_MAX = 2048

        private fun estUneImage(octets: ByteArray): Boolean {
            val bornes = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(octets, 0, octets.size, bornes)
            return bornes.outWidth > 0 && bornes.outHeight > 0
        }

        /** De combien réduire (1, 2, 4…) une image de [largeur] × [hauteur] pour que son plus grand côté tienne dans [coteMax]. */
        fun echantillon(largeur: Int, hauteur: Int, coteMax: Int = COTE_MAX): Int {
            var e = 1
            while (maxOf(largeur, hauteur) / e > coteMax) e *= 2
            return e
        }

        /** Lit une image pour la montrer en grand, réduite si elle dépasse [COTE_MAX]. */
        fun lireEnGrand(fichier: File): Bitmap? {
            if (!fichier.exists()) return null
            val bornes = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(fichier.path, bornes)
            if (bornes.outWidth <= 0 || bornes.outHeight <= 0) return null
            return BitmapFactory.decodeFile(fichier.path, BitmapFactory.Options().apply { inSampleSize = echantillon(bornes.outWidth, bornes.outHeight) })
        }
    }
}
