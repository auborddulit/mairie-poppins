package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.Aide
import io.github.auborddulit.kit.Carte
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.kit.TitreSection
import io.github.auborddulit.mairiepoppins.JournalDesChangements
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.VersionDuJournal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import io.github.auborddulit.kit.base.R as KitR

/** Quoi de neuf (maquette 10) : le journal des changements (CHANGELOG.md), dans la langue de l'appli. */
@Composable
fun EcranQuoiDeNeuf(onRetour: () -> Unit) {
    val c = Kit.couleurs
    val contexte = LocalContext.current
    val langue = LocalConfiguration.current.locales[0]
    val versions by produceState<List<VersionDuJournal>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                contexte.assets.open("CHANGELOG.md").bufferedReader().use { JournalDesChangements.lire(it.readText()) }
            }.getOrDefault(emptyList())
        }
    }
    val formatDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(langue)
    val enFrancais = langue.language == "fr"

    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(stringResource(KitR.string.kit_quoi_de_neuf), onRetour)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            val liste = versions ?: return@Column
            if (liste.isEmpty()) {
                Aide(stringResource(R.string.journal_illisible), Modifier.padding(16.dp))
            }
            liste.forEach { v ->
                val titre = v.date?.let { stringResource(R.string.version_et_date, v.version, formatDate.format(it)) } ?: v.version
                TitreSection(titre)
                Carte(espacement = 10.dp) {
                    (if (enFrancais) v.francais else v.anglais).forEach { ligne ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(c.accent))
                            Text(ligne, style = MaterialTheme.typography.bodyMedium, color = c.texte)
                        }
                    }
                }
            }
        }
    }
}
