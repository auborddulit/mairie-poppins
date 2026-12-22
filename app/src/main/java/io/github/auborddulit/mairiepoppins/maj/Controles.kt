package io.github.auborddulit.mairiepoppins.maj

import android.annotation.SuppressLint
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.security.MessageDigest

/** Qui est une appli : son identifiant, son numéro (`versionCode`) et les empreintes SHA-256 des certificats qui la signent. */
data class IdentiteAppli(val identifiant: String, val numero: Long, val certificats: Set<String>)

/** Pourquoi un APK téléchargé n'est pas installé. */
enum class Refus { ILLISIBLE, AUTRE_APPLI, PAS_PLUS_RECENT, AUTRE_SIGNATURE }

/**
 * Les contrôles d'un APK téléchargé, avant de le donner à Android. Android refuse lui aussi une autre signature : ces
 * contrôles évitent d'aller jusque-là, et le disent clairement.
 */
object Controles {
    private val EMPREINTE = Regex("[0-9a-fA-F]{64}")

    /**
     * L'empreinte de [nom] dans un fichier SHA-256 (« <64 chiffres>  MairiePoppins.apk », une ligne par fichier) ; null
     * si elle n'y est pas.
     */
    fun empreintePubliee(texte: String, nom: String): String? = texte.lineSequence().firstNotNullOfOrNull { ligne ->
        val morceaux = ligne.trim().split(Regex("""\s+"""), limit = 2)
        val lue = morceaux[0]
        // « * » devant le nom : le fichier a été lu en binaire (forme de l'outil sha256sum).
        if (morceaux.size == 2 && EMPREINTE.matches(lue) && morceaux[1].removePrefix("*") == nom) lue.lowercase() else null
    }

    fun empreinte(fichier: File): String {
        val calcul = MessageDigest.getInstance("SHA-256")
        fichier.inputStream().use { entree ->
            val tampon = ByteArray(64 * 1024)
            while (true) {
                val n = entree.read(tampon)
                if (n < 0) break
                calcul.update(tampon, 0, n)
            }
        }
        return enTexte(calcul.digest())
    }

    private fun enTexte(octets: ByteArray): String = octets.joinToString("") { "%02x".format(it) }

    /** Null : l'APK [recue] peut remplacer l'appli [installee]. */
    fun refus(recue: IdentiteAppli?, installee: IdentiteAppli): Refus? = when {
        recue == null -> Refus.ILLISIBLE
        recue.identifiant != installee.identifiant -> Refus.AUTRE_APPLI
        recue.numero <= installee.numero -> Refus.PAS_PLUS_RECENT
        recue.certificats.isEmpty() || recue.certificats != installee.certificats -> Refus.AUTRE_SIGNATURE
        else -> null
    }

    /** L'appli du téléphone. */
    fun installee(pm: PackageManager, identifiant: String): IdentiteAppli = identite(pm.getPackageInfo(identifiant, DEMANDE))

    /** L'appli contenue dans un APK ; null si ce n'en est pas un. */
    fun dansLApk(pm: PackageManager, apk: File): IdentiteAppli? = pm.getPackageArchiveInfo(apk.path, DEMANDE)?.let(::identite)

    // Les deux demandes ensemble : Android 9 ne lit les certificats d'un APK que par l'ancienne.
    @Suppress("DEPRECATION")
    private val DEMANDE: Int = PackageManager.GET_SIGNATURES or
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else 0

    // Les anciennes signatures ne servent qu'à défaut des nouvelles, et tous les certificats sont comparés.
    @Suppress("DEPRECATION")
    @SuppressLint("PackageManagerGetSignatures")
    private fun identite(infos: PackageInfo): IdentiteAppli {
        val nouvelles: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) infos.signingInfo?.apkContentsSigners else null
        val signatures = nouvelles?.takeIf { it.isNotEmpty() } ?: infos.signatures ?: emptyArray()
        val certificats = signatures.map { enTexte(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) }.toSet()
        return IdentiteAppli(infos.packageName, PackageInfoCompat.getLongVersionCode(infos), certificats)
    }
}
