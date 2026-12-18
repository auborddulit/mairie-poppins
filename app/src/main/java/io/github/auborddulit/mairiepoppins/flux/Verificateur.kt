package io.github.auborddulit.mairiepoppins.flux

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.xmlpull.v1.XmlPullParser

/** Ce que donne la lecture d'une source. */
private sealed interface Lecture {
    class Lue(val entrees: List<EntreeLue>, val etag: String?, val dernierChangement: String?) : Lecture
    data object Inchangee : Lecture
    data class Ratee(val echec: Echec) : Lecture
}

/**
 * Va voir les sources, range ce qu'elles publient et note l'état de chacune.
 * [adresse] donne l'adresse à lire (celle d'origine ou celle choisie dans l'appli).
 * [nouveauLecteurXml] : `Xml.newPullParser()` sur le téléphone.
 */
class Verificateur(
    private val depot: Depot,
    private val telechargeur: Telechargeur,
    private val nouveauLecteurXml: () -> XmlPullParser,
    private val adresse: (Source) -> String,
    private val horloge: () -> Long = System::currentTimeMillis,
) {
    suspend fun verifier(sources: List<Source>): Memoire = coroutineScope {
        val avant = depot.lire()
        val lectures = sources.map { s ->
            async(Dispatchers.IO) { s to lire(s, adresse(s), avant.sources[s.id]) }
        }.awaitAll()
        val maintenant = horloge()
        depot.changer { m ->
            var annonces = m.annonces
            val etats = m.sources.toMutableMap()
            var unSucces = false
            for ((s, lecture) in lectures) {
                val ancien = etats[s.id] ?: EtatSource()
                val adr = adresse(s)
                etats[s.id] = when (lecture) {
                    is Lecture.Lue -> {
                        unSucces = true
                        val premiere = ancien.derniereReussite == null || ancien.adresseLue != adr
                        if (ancien.adresseLue != null && ancien.adresseLue != adr) annonces = annonces.filter { it.source != s.id }
                        annonces = Fusion.fusionner(annonces, s.id, lecture.entrees, maintenant, premiere)
                        EtatSource(maintenant, maintenant, null, adr, lecture.etag, lecture.dernierChangement)
                    }
                    Lecture.Inchangee -> {
                        unSucces = true
                        ancien.copy(derniereReussite = maintenant, derniereTentative = maintenant, echec = null)
                    }
                    is Lecture.Ratee -> ancien.copy(derniereTentative = maintenant, echec = lecture.echec)
                }
            }
            m.copy(
                annonces = annonces,
                sources = etats,
                derniereVerification = if (unSucces) maintenant else m.derniereVerification,
            )
        }
    }

    private fun lire(source: Source, adr: String, etat: EtatSource?): Lecture {
        // Les en-têtes de la dernière fois ne valent que pour la même adresse.
        val memeAdresse = etat?.adresseLue == adr && etat.derniereReussite != null
        return when (val r = telechargeur.telecharger(adr, etat?.etag.takeIf { memeAdresse }, etat?.dernierChangement.takeIf { memeAdresse })) {
            Reponse.Inchangee -> Lecture.Inchangee
            is Reponse.Ratee -> Lecture.Ratee(Echec.SITE_MUET)
            is Reponse.Recue -> try {
                Lecture.Lue(LecteurFlux.lire(nouveauLecteurXml(), r.octets.inputStream(), adr), r.etag, r.dernierChangement)
            } catch (_: FluxIllisible) {
                Lecture.Ratee(Echec.FLUX_ILLISIBLE)
            }
        }
    }
}
