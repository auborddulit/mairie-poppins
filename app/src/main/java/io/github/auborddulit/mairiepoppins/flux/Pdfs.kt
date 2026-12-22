package io.github.auborddulit.mairiepoppins.flux

import java.io.File
import java.net.URLDecoder
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Les PDF joints aux annonces : jamais téléchargés d'avance. Un toucher les télécharge dans le
 * cache de l'appli (dossier « pdf »), d'où le lecteur de PDF du téléphone les ouvre.
 */
class Pdfs(private val dossier: File, private val telechargeur: Telechargeur) {
    fun fichier(adresse: String): File = File(dossier, empreinte(adresse) + ".pdf")

    private val _gardes = MutableStateFlow<Set<String>>(emptySet())

    /**
     * Les noms des fichiers déjà sur le téléphone : ces PDF s'ouvrent sans réseau, une coche le dit dans les listes
     * (lot 8). Vide tant que [relire] n'a pas regardé le dossier.
     */
    val gardes: StateFlow<Set<String>> = _gardes

    /** Regarde le dossier : ne compte que les PDF entiers, téléchargés depuis moins d'une semaine. */
    fun relire(maintenant: Long = System.currentTimeMillis()) {
        _gardes.value = dossier.listFiles()
            ?.filter { it.name.endsWith(".pdf") && it.length() > 0 && maintenant - it.lastModified() <= GARDE }
            ?.map { it.name }?.toSet().orEmpty()
    }

    /** Ce PDF est-il parmi [gardes] ? */
    fun estGarde(adresse: String, gardes: Set<String>): Boolean = gardes.isNotEmpty() && fichier(adresse).name in gardes

    /** Télécharge le PDF (s'il n'est pas déjà là) ; null si c'est impossible ou si ce n'est pas un PDF. */
    fun telecharger(adresse: String, maintenant: Long = System.currentTimeMillis()): File? {
        dossier.mkdirs()
        nettoyer(maintenant)
        val f = fichier(adresse)
        if (f.exists() && f.length() > 0) return f.also { relire(maintenant) }
        val r = telechargeur.telecharger(adresse, tailleMax = TAILLE_MAX, accepte = "application/pdf, */*;q=0.5") as? Reponse.Recue
        if (r == null || !estUnPdf(r.octets)) {
            relire(maintenant)
            return null
        }
        val temporaire = File(dossier, f.name + ".tmp")
        temporaire.writeBytes(r.octets)
        val recu = temporaire.renameTo(f)
        relire(maintenant)
        return if (recu) f else null
    }

    /** Efface les PDF ouverts il y a plus d'une semaine. */
    private fun nettoyer(maintenant: Long) {
        dossier.listFiles()?.filter { maintenant - it.lastModified() > GARDE }?.forEach { it.delete() }
    }

    private fun empreinte(texte: String): String =
        MessageDigest.getInstance("SHA-1").digest(texte.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        const val TAILLE_MAX = 50 * 1024 * 1024
        private const val GARDE = 7L * 24 * 3600 * 1000

        fun estUnPdf(octets: ByteArray): Boolean =
            octets.size >= 5 && String(octets, 0, minOf(octets.size, 1024), Charsets.ISO_8859_1).contains("%PDF-")

        /** Un nom lisible tiré de l'adresse : « …/affiche-loto.pdf » → « Affiche loto ». */
        fun nom(adresse: String): String {
            val brut = adresse.substringBefore('?').substringBefore('#').trimEnd('/').substringAfterLast('/')
            val decode = try { URLDecoder.decode(brut.replace("+", "%2B"), "UTF-8") } catch (_: Exception) { brut }
            val t = decode.replace(Regex("""\.pdf$""", RegexOption.IGNORE_CASE), "").replace(Regex("""[_\-]+"""), " ")
                .replace(Regex("""\s+"""), " ").trim()
            return t.replaceFirstChar { it.uppercaseChar() }
        }
    }
}
