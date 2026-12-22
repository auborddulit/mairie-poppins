package io.github.auborddulit.mairiepoppins.maj

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.IntentCompat
import io.github.auborddulit.mairiepoppins.Services
import java.io.File

/** Donne un APK contrôlé à l'installateur d'Android (`PackageInstaller`), qui répond à [RecepteurInstallation]. */
class Installateur(private val contexte: Context) {
    private val installateur = contexte.packageManager.packageInstaller

    /** L'installation en cours : la réponse d'une autre (abandonnée juste avant) ne compte pas. */
    @Volatile
    var session: Int = AUCUNE
        private set

    /** L'accord « Installer des applis inconnues » d'Android, donné appli par appli. */
    fun autorise(): Boolean = contexte.packageManager.canRequestPackageInstalls()

    /** Copie l'APK chez Android et lance l'installation. Peut échouer (place, session refusée) : à l'appelant de l'attraper. */
    fun installer(apk: File) {
        val demande = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(contexte.packageName)
            setSize(apk.length())
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            // Android 12 et plus : une appli qui se met à jour elle-même peut se passer de confirmation. Android reste
            // libre de la demander : voir STATUS_PENDING_USER_ACTION.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installateur.createSession(demande)
        session = id
        try {
            installateur.openSession(id).use { session ->
                session.openWrite("appli.apk", 0, apk.length()).use { sortie ->
                    apk.inputStream().use { it.copyTo(sortie) }
                    session.fsync(sortie)
                }
                session.commit(reponse(id).intentSender)
            }
        } catch (e: Exception) {
            abandonner(id)
            throw e
        }
    }

    // Modifiable : Android y ajoute le résultat. Sans risque, car l'intention nomme notre propre récepteur, non exporté.
    private fun reponse(id: Int): PendingIntent {
        val modifiable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val intention = Intent(contexte, RecepteurInstallation::class.java).setAction(RecepteurInstallation.ACTION)
        return PendingIntent.getBroadcast(contexte, id, intention, PendingIntent.FLAG_UPDATE_CURRENT or modifiable)
    }

    /** Oublie les installations commencées et jamais finies (l'appli a été fermée en route, on a changé d'avis). */
    fun abandonnerTout() {
        runCatching { installateur.mySessions.forEach { abandonner(it.sessionId) } }
    }

    private fun abandonner(id: Int) {
        if (session == id) session = AUCUNE
        runCatching { installateur.abandonSession(id) }
    }

    private companion object {
        const val AUCUNE = -1
    }
}

/** La réponse d'Android à une installation : confirmation à demander, réussite ou échec. */
class RecepteurInstallation : BroadcastReceiver() {
    override fun onReceive(contexte: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val statut = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val confirmation = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        Services.de(contexte).miseAJour.reponseDAndroid(intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, 0), statut, confirmation)
    }

    companion object {
        const val ACTION = "io.github.auborddulit.mairiepoppins.INSTALLATION"
    }
}
