package io.github.auborddulit.mairiepoppins.notif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.auborddulit.mairiepoppins.Services
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** « Marquer comme lu » sous une notification : l'annonce perd son « Nouveau », et la notification s'en va. */
class RecepteurNotifications : BroadcastReceiver() {
    override fun onReceive(contexte: Context, intent: Intent) {
        if (intent.action != Notifications.ACTION_LU) return
        val id = intent.getStringExtra(Notifications.EXTRA_ANNONCE) ?: return
        val appli = contexte.applicationContext
        val fin = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                Services.de(appli).depot.changer { m -> m.copy(annonces = m.annonces.map { if (it.id == id) it.copy(lue = true) else it }) }
                Notifications.retirer(appli, listOf(id))
            } finally {
                fin.finish()
            }
        }
    }
}
