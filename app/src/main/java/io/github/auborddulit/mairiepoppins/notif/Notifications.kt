package io.github.auborddulit.mairiepoppins.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.auborddulit.mairiepoppins.MainActivity
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.flux.Annonce
import io.github.auborddulit.mairiepoppins.flux.Document
import io.github.auborddulit.mairiepoppins.flux.Rubrique
import io.github.auborddulit.mairiepoppins.flux.Rubriques
import io.github.auborddulit.mairiepoppins.flux.Source
import io.github.auborddulit.mairiepoppins.flux.Sources

/**
 * Les notifications : un canal Android par source (réglable aussi dans les réglages du téléphone),
 * une notification par nouvelle annonce ou nouveau document, rangées sous le nom de leur source.
 */
object Notifications {
    /** L'identifiant de l'annonce à ouvrir, dans l'intention qui ouvre l'appli. */
    const val EXTRA_ANNONCE = "annonce"
    /** La source dont il faut ouvrir « Documents publiés » (notification d'un document). */
    const val EXTRA_DOCUMENTS = "documents"
    const val ACTION_LU = "io.github.auborddulit.mairiepoppins.LU"
    private const val NUMERO = 1

    fun canal(source: Source) = "source-" + source.id
    private fun groupe(source: Source) = "groupe-" + source.id
    private fun resume(source: Source) = "resume-" + source.id

    /**
     * Crée (ou renomme, si la langue a changé) le canal de ces sources : celles à cloche active à l'ouverture, et
     * celles qui ont quelque chose à dire. Pas de canal pour les dizaines de sources du catalogue jamais suivies.
     */
    fun creerCanaux(contexte: Context, sources: Collection<Source>) {
        val nm = contexte.getSystemService(NotificationManager::class.java) ?: return
        sources.forEach { s ->
            nm.createNotificationChannel(NotificationChannel(canal(s), s.nom.texte(contexte.resources), NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    /** Le téléphone laisse l'appli envoyer des notifications (permission accordée, pas coupées dans ses réglages). */
    fun autorisees(contexte: Context): Boolean = NotificationManagerCompat.from(contexte).areNotificationsEnabled()

    /** La fenêtre d'Android pour la permission existe (Android 13 et plus) ; avant, elles sont permises d'office. */
    val permissionADemander: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** Ce qu'une notification montre : une annonce, ou un document publié. */
    private class Message(val tag: String, val source: Source, val rubrique: Rubrique, val titre: String, val quand: Long, val toucher: PendingIntent)

    /** L'étiquette de la notification d'un document (celle d'une annonce est son identifiant). */
    fun etiquetteDocument(document: Document) = "document:" + document.adresse

    /**
     * Une notification par annonce et par document, puis un résumé par source qui les range ensemble.
     * Titre : la rubrique (« Conseil municipal ») si la source en a plusieurs, sinon le nom de la source.
     * Toucher une annonce l'ouvre ; toucher un document ouvre « Documents publiés » de sa source.
     */
    fun annoncer(contexte: Context, annonces: List<Annonce>, documents: List<DocumentANotifier> = emptyList()) {
        if ((annonces.isEmpty() && documents.isEmpty()) || !autorisees(contexte)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexte, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val messages = annonces.mapNotNull { a ->
            val s = Sources.parId(a.source) ?: return@mapNotNull null
            Message(a.id, s, Rubriques.annonce(s, a), a.titre, a.vueLe, ouvrir(contexte, a.id))
        } + documents.map { (s, d) ->
            Message(etiquetteDocument(d), s, Rubriques.document(s, d), d.titre, d.date, ouvrirDocuments(contexte, s))
        }
        creerCanaux(contexte, messages.map { it.source }.toSet())
        val nm = NotificationManagerCompat.from(contexte)
        messages.groupBy { it.source }.forEach { (source, liste) ->
            val nom = source.nom.texte(contexte.resources)
            // Compté avant d'envoyer : Android peut tarder à lister les notifications qu'on vient d'envoyer.
            val total = actives(contexte, source, sauf = liste.map { it.tag }.toSet()) + liste.size
            liste.forEach { m ->
                val titre = if (source.rubriques.size > 1) contexte.getString(titreRubrique(m.rubrique)) else nom
                val n = NotificationCompat.Builder(contexte, canal(source))
                    .setSmallIcon(R.drawable.ic_trait)
                    .setContentTitle(titre)
                    .setContentText(m.titre)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(m.titre))
                    .setSubText(nom)
                    .setWhen(m.quand).setShowWhen(true)
                    .setGroup(groupe(source))
                    .setAutoCancel(true)
                    .setContentIntent(m.toucher)
                    .addAction(0, contexte.getString(R.string.notif_marquer_lu), marquerLu(contexte, m.tag))
                    .build()
                nm.notify(m.tag, NUMERO, n)
            }
            val r = NotificationCompat.Builder(contexte, canal(source))
                .setSmallIcon(R.drawable.ic_trait)
                .setContentTitle(nom)
                .setContentText(contexte.resources.getQuantityString(R.plurals.notif_resume, total, total))
                .setSubText(nom)
                .setGroup(groupe(source)).setGroupSummary(true)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
                .setAutoCancel(true)
                .setContentIntent(ouvrir(contexte, null))
                .build()
            nm.notify(resume(source), NUMERO, r)
        }
    }

    /** Le titre d'une notification de cette rubrique. */
    @StringRes
    fun titreRubrique(r: Rubrique): Int = when (r) {
        Rubrique.ANNONCES -> R.string.notif_rubrique_annonces
        Rubrique.AGENDA -> R.string.notif_rubrique_agenda
        Rubrique.CONSEIL -> R.string.notif_rubrique_conseil
        Rubrique.ACTES -> R.string.notif_rubrique_actes
        Rubrique.BULLETIN -> R.string.notif_rubrique_bulletin
    }

    /** Retire les notifications de ces annonces (lues dans l'appli ou par « Marquer comme lu »), et les résumés devenus vides. */
    fun retirer(contexte: Context, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val nm = NotificationManagerCompat.from(contexte)
        ids.forEach { nm.cancel(it, NUMERO) }
        Sources.toutes.forEach { s ->
            if (actives(contexte, s, sauf = ids.toSet()) == 0) nm.cancel(resume(s), NUMERO)
        }
    }

    /** Combien de notifications d'annonces de cette source sont encore affichées. */
    private fun actives(contexte: Context, source: Source, sauf: Set<String> = emptySet()): Int {
        val nm = contexte.getSystemService(NotificationManager::class.java) ?: return 0
        return nm.activeNotifications.count { sb ->
            sb.notification.group == groupe(source) && sb.tag != resume(source) && sb.tag !in sauf
        }
    }

    private fun ouvrir(contexte: Context, annonce: String?): PendingIntent {
        val intent = Intent(contexte, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW + ":" + (annonce ?: "accueil"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (annonce != null) intent.putExtra(EXTRA_ANNONCE, annonce)
        return PendingIntent.getActivity(contexte, (annonce ?: "accueil").hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun ouvrirDocuments(contexte: Context, source: Source): PendingIntent {
        val intent = Intent(contexte, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW + ":documents:" + source.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_DOCUMENTS, source.id)
        return PendingIntent.getActivity(contexte, ("documents:" + source.id).hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun marquerLu(contexte: Context, annonce: String): PendingIntent {
        val intent = Intent(contexte, RecepteurNotifications::class.java).setAction(ACTION_LU).putExtra(EXTRA_ANNONCE, annonce)
            .setData(android.net.Uri.fromParts("annonce", annonce, null))
        return PendingIntent.getBroadcast(contexte, annonce.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
