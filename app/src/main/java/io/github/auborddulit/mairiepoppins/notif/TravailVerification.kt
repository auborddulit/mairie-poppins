package io.github.auborddulit.mairiepoppins.notif

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.github.auborddulit.mairiepoppins.Services
import java.util.concurrent.TimeUnit

/**
 * La vérification en arrière-plan (WorkManager, sans services Google). Elle se réveille environ toutes les heures,
 * seulement avec du réseau, et ne va voir les sources que si aucune vérification n'a eu lieu depuis le dernier
 * créneau (8 h, 12 h, 18 h, 21 h). Puis une notification par nouvelle annonce des sources à cloche.
 */
class TravailVerification(contexte: Context, parametres: WorkerParameters) : CoroutineWorker(contexte, parametres) {
    override suspend fun doWork(): Result {
        val services = Services.de(applicationContext)
        // Rien avant la fin de l'accompagnement : on ne sait pas encore quoi lire, et des annonces rangées feraient croire
        // que l'appli est déjà réglée (Reglages.premierChoixFait).
        if (!services.reglages.premierChoixFait) return Result.success()
        val maintenant = System.currentTimeMillis()
        val avant = services.depot.lire()
        val force = inputData.getBoolean(FORCE, false)
        if (!force && !Creneaux.aVerifier(avant.derniereVerification, maintenant)) return Result.success()
        val reglages = services.reglages
        runCatching { services.catalogue.mettreAJour() }
        val sources = reglages.sourcesAVerifier()
        if (sources.isEmpty()) return Result.success()
        val apres = try {
            services.verificateur.verifier(sources)
        } catch (_: Exception) {
            return Result.success()
        }
        runCatching { services.vignettes.preparer(apres.annonces) }
        Notifications.annoncer(
            applicationContext,
            annoncesANotifier(avant, apres, reglages::prevenir),
            documentsANotifier(avant, apres, reglages::prevenir),
        )
        return Result.success()
    }

    companion object {
        const val PERIODIQUE = "verifications"
        const val MAINTENANT = "verifier-maintenant"
        private const val FORCE = "force"

        private val avecReseau = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** À chaque ouverture de l'appli : la vérification d'environ toutes les heures (gardée si elle existe). */
        fun planifier(contexte: Context) {
            val r = PeriodicWorkRequestBuilder<TravailVerification>(1, TimeUnit.HOURS).setConstraints(avecReseau).build()
            WorkManager.getInstance(contexte).enqueueUniquePeriodicWork(PERIODIQUE, ExistingPeriodicWorkPolicy.KEEP, r)
        }

        /** « Vérifier » dans Réglages : tout de suite (dès qu'il y a du réseau), avec les notifications. */
        fun maintenant(contexte: Context) {
            val r = OneTimeWorkRequestBuilder<TravailVerification>().setConstraints(avecReseau).setInputData(workDataOf(FORCE to true)).build()
            WorkManager.getInstance(contexte).enqueueUniqueWork(MAINTENANT, ExistingWorkPolicy.KEEP, r)
        }
    }
}
