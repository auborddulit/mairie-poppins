package io.github.auborddulit.mairiepoppins.flux

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Le User-Agent de toutes les requêtes : il dit qui demande. */
fun userAgent(version: String): String = "MairiePoppins/$version"

/** Réponse d'un téléchargement. */
sealed interface Reponse {
    class Recue(val octets: ByteArray, val etag: String?, val dernierChangement: String?) : Reponse
    /** Le site dit que rien n'a changé depuis la dernière fois (304). */
    data object Inchangee : Reponse
    data class Ratee(val raison: String) : Reponse
}

/**
 * Télécharge une adresse, avec le User-Agent de l'appli. Envoie les en-têtes de la dernière
 * fois (ETag, Last-Modified) pour que le site réponde « rien de neuf » sans renvoyer le flux.
 */
class Telechargeur(private val userAgent: String, private val delaiMs: Int = 20_000) {
    fun telecharger(
        adresse: String,
        etag: String? = null,
        dernierChangement: String? = null,
        tailleMax: Int = 4 * 1024 * 1024,
        accepte: String = "application/rss+xml, application/atom+xml, application/xml;q=0.9, text/xml;q=0.9, */*;q=0.5",
    ): Reponse {
        if (!adresse.startsWith("https://") && !adresse.startsWith("http://")) return Reponse.Ratee("adresse non prise en charge")
        val cnx = try {
            URL(adresse).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            return Reponse.Ratee(e.javaClass.simpleName)
        }
        return try {
            cnx.connectTimeout = delaiMs
            cnx.readTimeout = delaiMs
            cnx.instanceFollowRedirects = true
            cnx.useCaches = false
            cnx.setRequestProperty("User-Agent", userAgent)
            cnx.setRequestProperty("Accept", accepte)
            etag?.let { cnx.setRequestProperty("If-None-Match", it) }
            dernierChangement?.let { cnx.setRequestProperty("If-Modified-Since", it) }
            when (val code = cnx.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> Reponse.Inchangee
                in 200..299 -> {
                    val octets = cnx.inputStream.use { lireAuPlus(it, tailleMax) } ?: return Reponse.Ratee(TROP_GROS)
                    Reponse.Recue(octets, cnx.getHeaderField("ETag"), cnx.getHeaderField("Last-Modified"))
                }
                else -> Reponse.Ratee("HTTP $code")
            }
        } catch (e: IOException) {
            Reponse.Ratee(e.javaClass.simpleName)
        } finally {
            cnx.disconnect()
        }
    }

    /**
     * Télécharge [adresse] dans [fichier], au fur et à mesure (rien n'est gardé en mémoire). [progres] reçoit le nombre
     * d'octets écrits ; dès que [continuer] répond non, tout s'arrête. Renvoie null si le fichier est entier, sinon la
     * raison ; un fichier commencé est alors à effacer par l'appelant.
     */
    fun telechargerDans(
        adresse: String, fichier: File, tailleMax: Long, progres: (Long) -> Unit = {}, continuer: () -> Boolean = { true },
    ): Reponse.Ratee? {
        if (!adresse.startsWith("https://") && !adresse.startsWith("http://")) return Reponse.Ratee("adresse non prise en charge")
        var cnx: HttpURLConnection? = null
        return try {
            cnx = URL(adresse).openConnection() as HttpURLConnection
            cnx.connectTimeout = delaiMs
            cnx.readTimeout = delaiMs
            cnx.instanceFollowRedirects = true
            cnx.useCaches = false
            cnx.setRequestProperty("User-Agent", userAgent)
            cnx.setRequestProperty("Accept", "*/*")
            val code = cnx.responseCode
            if (code !in 200..299) return Reponse.Ratee("HTTP $code")
            val entree = cnx.inputStream
            fichier.outputStream().use { sortie ->
                val tampon = ByteArray(32 * 1024)
                var ecrits = 0L
                while (true) {
                    if (!continuer()) return Reponse.Ratee(ARRETE)
                    val n = entree.read(tampon)
                    if (n < 0) break
                    ecrits += n
                    if (ecrits > tailleMax) return Reponse.Ratee(TROP_GROS)
                    sortie.write(tampon, 0, n)
                    progres(ecrits)
                }
            }
            null
        } catch (e: IOException) {
            Reponse.Ratee(e.javaClass.simpleName)
        } finally {
            cnx?.disconnect()
        }
    }

    private fun lireAuPlus(entree: java.io.InputStream, tailleMax: Int): ByteArray? {
        val sortie = ByteArrayOutputStream()
        val tampon = ByteArray(16 * 1024)
        while (true) {
            val n = entree.read(tampon)
            if (n < 0) break
            sortie.write(tampon, 0, n)
            if (sortie.size() > tailleMax) return null
        }
        return sortie.toByteArray()
    }

    companion object {
        /** La raison d'un téléchargement arrêté par la personne. */
        const val ARRETE = "arrêté"

        /** La raison d'un fichier plus gros que prévu. */
        const val TROP_GROS = "trop gros"
    }
}
