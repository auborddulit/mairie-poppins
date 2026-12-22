package io.github.auborddulit.mairiepoppins.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.auborddulit.kit.EnTeteSecondaire
import io.github.auborddulit.kit.Kit
import io.github.auborddulit.mairiepoppins.R
import io.github.auborddulit.mairiepoppins.Services
import io.github.auborddulit.mairiepoppins.flux.Images
import io.github.auborddulit.mairiepoppins.flux.connexionDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Où en est l'image d'origine : en cours de téléchargement, là, ou impossible (sans réseau, ou le site ne la donne pas). */
enum class ImageEtat { EN_COURS, NETTE, HORS_LIGNE, RATEE }

/** Le zoom va de l'image entière à cinq fois plus grand ; deux touchers rapides passent de l'un à [ZOOM_DOUBLE_TOUCHER]. */
internal const val ZOOM_MAX = 5f
internal const val ZOOM_DOUBLE_TOUCHER = 2.5f

/** De combien l'image agrandie [echelle] fois peut glisser de chaque côté sans montrer de vide, pour un cadre de [cote] points. */
internal fun glissementMax(echelle: Float, cote: Int): Float = (cote * (echelle - 1f) / 2f).coerceAtLeast(0f)

/**
 * L'image d'une annonce en grand (maquettes 72 à 74, lot 6) : on écarte deux doigts pour lire l'affiche.
 * L'image gardée sur le téléphone s'affiche tout de suite ; l'image d'origine, plus nette, est téléchargée à ce
 * moment-là seulement (jamais d'avance, comme les PDF), puis gardée une semaine. Sans réseau, on le dit.
 * Pas de « cerveau » gardé pour cet écran : une grande image ne doit pas rester en mémoire une fois l'écran quitté.
 */
@Composable
fun EcranImage(adresse: String, onRetour: () -> Unit) {
    val c = Kit.couleurs
    val contexte = LocalContext.current.applicationContext
    var image by remember(adresse) { mutableStateOf<ImageBitmap?>(null) }
    var etat by remember(adresse) { mutableStateOf(ImageEtat.EN_COURS) }
    var essai by remember(adresse) { mutableIntStateOf(0) }

    LaunchedEffect(adresse, essai) {
        val services = Services.de(contexte)
        if (image == null) {
            image = withContext(Dispatchers.IO) { runCatching { Images.lireEnGrand(services.vignettes.fichier(adresse))?.asImageBitmap() }.getOrNull() }
        }
        val dejaLa = withContext(Dispatchers.IO) { services.images.dejaLa(adresse) }
        if (dejaLa == null && !connexionDisponible(contexte)) {
            etat = ImageEtat.HORS_LIGNE
            return@LaunchedEffect
        }
        etat = ImageEtat.EN_COURS
        val nette = withContext(Dispatchers.IO) {
            runCatching { services.images.telecharger(adresse)?.let { Images.lireEnGrand(it) }?.asImageBitmap() }.getOrNull()
        }
        if (nette != null) {
            image = nette
            etat = ImageEtat.NETTE
        } else {
            etat = ImageEtat.RATEE
        }
    }

    Column(Modifier.fillMaxSize().background(c.fond).safeDrawingPadding()) {
        EnTeteSecondaire(titre = stringResource(R.string.image_titre), onRetour = onRetour)
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            image?.let { ImageQuiSAgrandit(it) }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            when (etat) {
                ImageEtat.EN_COURS -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, trackColor = c.accentDoux, strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.image_chargement), style = MaterialTheme.typography.bodyMedium, color = c.texteSecondaire)
                }
                ImageEtat.NETTE -> Text(
                    stringResource(R.string.image_zoom), style = MaterialTheme.typography.bodySmall, color = c.texteSecondaire, textAlign = TextAlign.Center,
                )
                ImageEtat.HORS_LIGNE ->
                    Bandeau(Icones.HorsLigne, stringResource(R.string.pas_de_connexion), stringResource(R.string.image_gardee), onReessayer = { essai++ })
                ImageEtat.RATEE ->
                    Bandeau(Icones.Alerte, stringResource(R.string.site_ne_repond_pas), stringResource(R.string.image_gardee), onReessayer = { essai++ })
            }
        }
    }
}

/** L'image entière dans son cadre ; deux doigts l'agrandissent, un doigt la fait glisser, deux touchers rapides aussi. */
@Composable
private fun ImageQuiSAgrandit(image: ImageBitmap) {
    var echelle by remember { mutableFloatStateOf(1f) }
    var decalage by remember { mutableStateOf(Offset.Zero) }
    var cadre by remember { mutableStateOf(IntSize.Zero) }

    fun borner(d: Offset, e: Float): Offset {
        val x = glissementMax(e, cadre.width)
        val y = glissementMax(e, cadre.height)
        return Offset(d.x.coerceIn(-x, x), d.y.coerceIn(-y, y))
    }

    Box(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { cadre = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, glisse, zoom, _ ->
                    echelle = (echelle * zoom).coerceIn(1f, ZOOM_MAX)
                    decalage = borner(decalage + glisse, echelle)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    echelle = if (echelle > 1f) 1f else ZOOM_DOUBLE_TOUCHER
                    decalage = Offset.Zero
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            image, contentDescription = stringResource(R.string.image_titre), contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = echelle
                scaleY = echelle
                translationX = decalage.x
                translationY = decalage.y
            },
        )
    }
}
