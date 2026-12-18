package io.github.auborddulit.mairiepoppins.flux

import java.io.ByteArrayOutputStream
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
                    val octets = cnx.inputStream.use { lireAuPlus(it, tailleMax) } ?: return Reponse.Ratee("trop gros")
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
}
