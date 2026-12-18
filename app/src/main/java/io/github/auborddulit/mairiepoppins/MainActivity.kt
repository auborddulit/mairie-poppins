package io.github.auborddulit.mairiepoppins

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.auborddulit.mairiepoppins.ui.Appli

/**
 * La seule activité de l'appli. AppCompatActivity (et non ComponentActivity) pour que la langue
 * choisie dans les réglages s'applique aussi sur Android 12 et moins.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val reglages = Reglages(applicationContext)
        setContent { Appli(reglages) }
    }
}
