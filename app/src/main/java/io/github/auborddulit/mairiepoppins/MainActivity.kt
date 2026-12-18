package io.github.auborddulit.mairiepoppins

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.auborddulit.mairiepoppins.notif.Notifications
import io.github.auborddulit.mairiepoppins.notif.TravailVerification
import io.github.auborddulit.mairiepoppins.ui.Appli
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * La seule activité de l'appli. AppCompatActivity (et non ComponentActivity) pour que la langue
 * choisie dans les réglages s'applique aussi sur Android 12 et moins.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Les mêmes réglages que la vérification en arrière-plan (une seule copie en mémoire).
        val reglages = Services.de(this).reglages
        Notifications.creerCanaux(this)
        TravailVerification.planifier(this)
        if (savedInstanceState == null) lireIntention(intent)
        setContent { Appli(reglages, annonceAOuvrir) }
    }

    /** L'appli était déjà ouverte : une notification touchée arrive ici. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        lireIntention(intent)
    }

    /** L'annonce d'une notification touchée, que l'appli ouvre puis oublie. */
    private val annonceAOuvrir = MutableStateFlow<String?>(null)

    private fun lireIntention(intent: Intent?) {
        // Rouverte depuis les applis récentes : l'intention est ancienne, la notification déjà touchée.
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        intent.getStringExtra(Notifications.EXTRA_ANNONCE)?.let { annonceAOuvrir.value = it }
    }
}
