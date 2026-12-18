package io.github.auborddulit.mairiepoppins.flux

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

/** Un petit serveur web local pour les essais : chaque chemin répond ce qu'on lui dit. */
class ServeurDEssai : AutoCloseable {
    class Requete(val chemin: String, val userAgent: String?, val siAucunChangement: String?, val siModifieDepuis: String?, val parametres: String? = null)

    class Reponse(val code: Int, val corps: ByteArray = ByteArray(0), val entetes: Map<String, String> = emptyMap())

    private val serveur = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val requetes = mutableListOf<Requete>()
    val reponses = mutableMapOf<String, (Requete) -> Reponse>()

    init {
        serveur.createContext("/") { ex: HttpExchange ->
            val r = Requete(
                ex.requestURI.path,
                ex.requestHeaders.getFirst("User-Agent"),
                ex.requestHeaders.getFirst("If-None-Match"),
                ex.requestHeaders.getFirst("If-Modified-Since"),
                ex.requestURI.query,
            )
            synchronized(requetes) { requetes += r }
            val rep = reponses[r.chemin]?.invoke(r) ?: Reponse(404)
            rep.entetes.forEach { (k, v) -> ex.responseHeaders.add(k, v) }
            if (rep.code == 304 || rep.corps.isEmpty()) {
                ex.sendResponseHeaders(rep.code, -1)
            } else {
                ex.sendResponseHeaders(rep.code, rep.corps.size.toLong())
                ex.responseBody.use { it.write(rep.corps) }
            }
            ex.close()
        }
        serveur.start()
    }

    fun adresse(chemin: String) = "http://127.0.0.1:${serveur.address.port}$chemin"

    override fun close() = serveur.stop(0)
}

fun ressource(nom: String): ByteArray = ServeurDEssai::class.java.getResourceAsStream("/flux/$nom")!!.readBytes()
