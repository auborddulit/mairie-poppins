package io.github.auborddulit.mairiepoppins.maj

import io.github.auborddulit.mairiepoppins.Adresses
import io.github.auborddulit.mairiepoppins.flux.Reponse
import io.github.auborddulit.mairiepoppins.flux.Telechargeur
import java.io.File

/** Ce qui peut empêcher une mise à jour de l'appli ; chacun a son message. */
enum class Ennui { HORS_LIGNE, SITE_MUET, LIMITE, PLACE, FICHIER_REFUSE, INSTALLATION }

/** Le résultat d'une recherche. */
sealed interface Recherche {
    data class Trouvee(val version: NouvelleVersion) : Recherche
    data object AJour : Recherche
    data class Ratee(val ennui: Ennui) : Recherche
}

/** Le résultat d'un téléchargement contrôlé. */
sealed interface Recuperation {
    data class Prete(val apk: File) : Recuperation
    data class Ratee(val ennui: Ennui) : Recuperation
    data object Arretee : Recuperation
}

/**
 * Les échanges avec GitHub, sans compte ni jeton : chercher une version, puis (seulement si on le demande) la
 * télécharger dans [dossier], le cache privé de l'appli, et contrôler son empreinte.
 */
class Recuperateur(
    private val telechargeur: Telechargeur,
    private val dossier: File,
    private val adresseVersions: String = Adresses.VERSIONS,
    private val debutFichiers: String = Adresses.FICHIERS_DES_VERSIONS,
    private val placeLibre: (File) -> Long = File::getUsableSpace,
) {
    fun chercher(installee: NumeroDeVersion, abis: List<String>): Recherche {
        val r = when (val r = telechargeur.telecharger(adresseVersions, accepte = "application/vnd.github+json")) {
            is Reponse.Recue -> r
            is Reponse.Ratee -> return Recherche.Ratee(ennui(r))
            Reponse.Inchangee -> return Recherche.Ratee(Ennui.SITE_MUET)
        }
        val publiees = Versions.lire(String(r.octets, Charsets.UTF_8)) ?: return Recherche.Ratee(Ennui.SITE_MUET)
        return Versions.plusRecente(publiees, installee, abis, debutFichiers)?.let { Recherche.Trouvee(it) } ?: Recherche.AJour
    }

    /**
     * Télécharge l'APK de [version] et le compare à l'empreinte publiée avec lui. Tout ce qui n'est pas exactement le
     * fichier attendu est effacé. [progres] : le nombre d'octets reçus.
     */
    fun telecharger(version: NouvelleVersion, progres: (Long) -> Unit = {}, continuer: () -> Boolean = { true }): Recuperation {
        nettoyer()
        if (!dossier.mkdirs() && !dossier.isDirectory) return Recuperation.Ratee(Ennui.PLACE)
        // L'APK dans le cache, sa copie chez l'installateur d'Android, puis l'appli installée.
        if (placeLibre(dossier) < version.taille * 3 + MARGE) return Recuperation.Ratee(Ennui.PLACE)

        val texte = when (val r = telechargeur.telecharger(version.adresseEmpreinte, tailleMax = 64 * 1024, accepte = "*/*")) {
            is Reponse.Recue -> String(r.octets, Charsets.UTF_8)
            is Reponse.Ratee -> return Recuperation.Ratee(ennui(r))
            Reponse.Inchangee -> return Recuperation.Ratee(Ennui.SITE_MUET)
        }
        val attendue = Controles.empreintePubliee(texte, version.nomApk) ?: return Recuperation.Ratee(Ennui.FICHIER_REFUSE)

        val apk = File(dossier, NOM)
        val rate = telechargeur.telechargerDans(version.adresseApk, apk, tailleMax = version.taille, progres = progres, continuer = continuer)
        if (rate != null) {
            nettoyer()
            return when {
                rate.raison == Telechargeur.ARRETE -> Recuperation.Arretee
                rate.raison == Telechargeur.TROP_GROS -> Recuperation.Ratee(Ennui.FICHIER_REFUSE)
                placeLibre(dossier.parentFile ?: dossier) < MARGE -> Recuperation.Ratee(Ennui.PLACE)
                else -> Recuperation.Ratee(ennui(rate))
            }
        }
        if (Controles.empreinte(apk) != attendue) {
            nettoyer()
            return Recuperation.Ratee(Ennui.FICHIER_REFUSE)
        }
        return Recuperation.Prete(apk)
    }

    /** Efface ce qui a été téléchargé. */
    fun nettoyer() {
        dossier.deleteRecursively()
    }

    /** GitHub limite les demandes sans compte (60 par heure pour une même adresse IP) : il répond alors 403 ou 429. */
    private fun ennui(r: Reponse.Ratee): Ennui = if (r.raison == "HTTP 403" || r.raison == "HTTP 429") Ennui.LIMITE else Ennui.SITE_MUET

    private companion object {
        const val NOM = "MairiePoppins.apk"
        const val MARGE = 10L * 1024 * 1024
    }
}
