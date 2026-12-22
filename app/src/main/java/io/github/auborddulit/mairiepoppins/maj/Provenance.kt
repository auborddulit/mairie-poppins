package io.github.auborddulit.mairiepoppins.maj

import android.content.Context
import android.content.pm.PackageInstaller
import android.os.Build

/**
 * D'où vient l'appli installée. [nom] : le magasin (« Obtainium »), null s'il n'est pas connu par son nom.
 * Un magasin s'occupe déjà des mises à jour : l'appli ne les cherche alors pas d'elle-même, sauf si on le lui demande.
 */
sealed interface Provenance {
    data object ALaMain : Provenance
    data class Magasin(val nom: String?) : Provenance

    companion object {
        private val MAGASINS = mapOf(
            "dev.imranr.obtainium" to "Obtainium",
            "dev.imranr.obtainium.fdroid" to "Obtainium",
            "org.fdroid.fdroid" to "F-Droid",
            "org.fdroid.fdroid.privileged" to "F-Droid",
            "org.fdroid.basic" to "F-Droid Basic",
            "com.looker.droidify" to "Droid-ify",
            "com.machiav3lli.fdroid" to "Neo Store",
            "app.accrescent.client" to "Accrescent",
            "com.aurora.store" to "Aurora Store",
            "com.android.vending" to "Google Play",
        )

        /**
         * [installateur] : l'appli qui a installé celle-ci, d'après Android ; [ditMagasin] : Android 13 et plus, quand
         * elle s'est présentée comme un magasin. L'installateur d'Android (un APK touché dans le navigateur ou les
         * fichiers) et l'appli elle-même ne sont pas des magasins.
         */
        fun de(installateur: String?, ditMagasin: Boolean, moi: String): Provenance = when {
            installateur == null || installateur == moi -> ALaMain
            installateur in MAGASINS -> Magasin(MAGASINS[installateur])
            ditMagasin -> Magasin(null)
            else -> ALaMain
        }

        fun lire(contexte: Context): Provenance {
            val pm = contexte.packageManager
            val moi = contexte.packageName
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val source = pm.getInstallSourceInfo(moi)
                    val ditMagasin = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        source.packageSource == PackageInstaller.PACKAGE_SOURCE_STORE
                    de(source.installingPackageName, ditMagasin, moi)
                } else {
                    @Suppress("DEPRECATION")
                    de(pm.getInstallerPackageName(moi), false, moi)
                }
            } catch (_: Exception) {
                ALaMain
            }
        }
    }
}
