package io.github.auborddulit.mairiepoppins.flux

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.URI

/** Ce que donne la lecture d'une source. */
private sealed interface Lecture {
    class Lue(val entrees: List<EntreeLue>, val etag: String?, val dernierChangement: String?) : Lecture
    data object Inchangee : Lecture
    data class Ratee(val echec: Echec) : Lecture
}

/** Ce que donne l'essai d'une nouvelle adresse de flux (écran « Adresse du flux »). */
sealed interface Essai {
    /** L'adresse est un flux : enregistrée, et ses [annonces] rangées. */
    data class Reussi(val adresse: String, val annonces: Int) : Essai
    data object AdresseIncorrecte : Essai
    data object SiteMuet : Essai
    data object PasUnFlux : Essai
}

/**
 * Va voir les sources, range ce qu'elles publient et note l'état de chacune.
 * [adresse] donne l'adresse du premier flux d'annonces (celle d'origine ou celle choisie dans l'appli) ; null pour
 * une source qui ne publie que des documents. Ses autres flux d'annonces ([Source.autresFlux]) sont lus avec.
 * [adressesDocuments] donne ses flux de documents.
 * [nouveauLecteurXml] : `Xml.newPullParser()` sur le téléphone.
 */
class Verificateur(
    private val depot: Depot,
    private val telechargeur: Telechargeur,
    private val nouveauLecteurXml: () -> XmlPullParser,
    private val adresse: (Source) -> String?,
    private val adressesDocuments: (Source) -> List<String> = { it.adressesDocuments },
    private val horloge: () -> Long = System::currentTimeMillis,
) {
    suspend fun verifier(sources: List<Source>): Memoire = coroutineScope {
        val avant = depot.lire()
        val lectures = sources.map { s ->
            async(Dispatchers.IO) {
                val documents = lireDocuments(s)
                Triple(s, lireAnnonces(s, avant.sources[s.id], documents), documents)
            }
        }.awaitAll()
        val maintenant = horloge()
        depot.changer { m ->
            var memoire = m
            var unSucces = false
            for ((s, lecture, documents) in lectures) {
                if (lecture !is Lecture.Ratee) unSucces = true
                memoire = appliquer(memoire, s, adresse(s), lecture, maintenant)
                if (documents != null) memoire = rangerDocuments(memoire, s, documents, maintenant)
            }
            if (unSucces) memoire.copy(derniereVerification = maintenant) else memoire
        }
    }

    /**
     * Essaie une nouvelle adresse pour [source] : la lit, et seulement si c'est un flux, appelle [enregistrer]
     * puis range ses annonces (la source repart de zéro, sans « Nouveau »). Sinon, rien n'est enregistré.
     */
    suspend fun essayer(source: Source, saisie: String, enregistrer: (String) -> Unit): Essai {
        val adr = normaliser(saisie) ?: return Essai.AdresseIncorrecte
        val lecture = withContext(Dispatchers.IO) { lire(adr, null) }
        if (lecture !is Lecture.Lue) return if (lecture == Lecture.Ratee(Echec.FLUX_ILLISIBLE)) Essai.PasUnFlux else Essai.SiteMuet
        enregistrer(adr)
        val maintenant = horloge()
        depot.changer { m -> appliquer(m, source, adr, lecture, maintenant) }
        return Essai.Reussi(adr, lecture.entrees.size)
    }

    /**
     * Les flux d'annonces de la source. Un seul : lu comme avant (sans retélécharger ce qui n'a pas changé). Plusieurs :
     * tous relus, et ce qui a été lu est rangé (il suffit qu'un réponde). Aucun (que des documents) : la source répond
     * si son flux de documents répond.
     */
    private fun lireAnnonces(s: Source, etat: EtatSource?, documents: List<EntreeLue>?): Lecture {
        val flux = listOfNotNull(adresse(s)) + s.autresFlux
        return when (flux.size) {
            0 -> if (documents == null) Lecture.Ratee(Echec.SITE_MUET) else Lecture.Lue(emptyList(), null, null)
            1 -> lire(flux[0], etat)
            else -> {
                val lues = flux.map { lire(it, null) }
                val reussies = lues.filterIsInstance<Lecture.Lue>()
                if (reussies.isEmpty()) lues.first() else Lecture.Lue(reussies.flatMap { it.entrees }, null, null)
            }
        }
    }

    private fun appliquer(m: Memoire, s: Source, adr: String?, lecture: Lecture, maintenant: Long): Memoire {
        val ancien = m.sources[s.id] ?: EtatSource()
        var annonces = m.annonces
        val etat = when (lecture) {
            is Lecture.Lue -> {
                val premiere = ancien.derniereReussite == null || ancien.adresseLue != adr
                if (ancien.adresseLue != null && ancien.adresseLue != adr) annonces = annonces.filter { it.source != s.id }
                annonces = Fusion.fusionner(annonces, s.id, lecture.entrees, maintenant, premiere)
                EtatSource(maintenant, maintenant, null, adr, lecture.etag, lecture.dernierChangement)
            }
            Lecture.Inchangee -> ancien.copy(derniereReussite = maintenant, derniereTentative = maintenant, echec = null)
            is Lecture.Ratee -> ancien.copy(derniereTentative = maintenant, echec = lecture.echec)
        }
        return m.copy(annonces = annonces, sources = m.sources + (s.id to etat))
    }

    /**
     * Les documents lus remplacent ceux d'avant ; un document déjà vu garde sa date s'il n'en a pas.
     * Un document qui n'était pas là, flux déjà lu, est « nouveau » depuis maintenant.
     */
    private fun rangerDocuments(m: Memoire, s: Source, lus: List<EntreeLue>, maintenant: Long): Memoire {
        val dejaLu = m.documents[s.id]
        val avant = dejaLu.orEmpty().associateBy { it.adresse }
        val documents = lus.mapNotNull { e ->
            val adr = e.pdfs.firstOrNull() ?: return@mapNotNull null
            val ancien = avant[adr]
            val nouveauLe = if (ancien != null) ancien.nouveauLe else if (dejaLu != null) maintenant else null
            Document(e.titre.ifEmpty { Pdfs.nom(adr) }, adr, e.date ?: ancien?.date ?: maintenant, e.categories, nouveauLe, e.reperes)
        }.distinctBy { it.adresse }
        return m.copy(documents = m.documents + (s.id to documents))
    }

    private fun lire(adr: String, etat: EtatSource?): Lecture {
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

    /** Les flux de documents de la source ; null s'il n'y en a pas, ou si aucun ne se lit (on garde les anciens). */
    private fun lireDocuments(s: Source): List<EntreeLue>? {
        val lus = adressesDocuments(s).map { adr ->
            val r = telechargeur.telecharger(adr) as? Reponse.Recue ?: return@map null
            try {
                LecteurFlux.lire(nouveauLecteurXml(), r.octets.inputStream(), adr)
            } catch (_: FluxIllisible) {
                null
            }
        }
        return if (lus.all { it == null }) null else lus.filterNotNull().flatten()
    }

    companion object {
        /** « exemple.fr/flux.xml » → « https://exemple.fr/flux.xml » ; null si ce n'est pas une adresse web. */
        fun normaliser(saisie: String): String? {
            val t = saisie.trim()
            if (t.isEmpty() || t.any { it.isWhitespace() }) return null
            val avecSchema = if (Regex("""^[a-zA-Z][a-zA-Z0-9+.-]*://""").containsMatchIn(t)) t else "https://$t"
            val uri = runCatching { URI(avecSchema) }.getOrNull() ?: return null
            if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
            val hote = uri.host ?: return null
            return if (hote.contains('.')) avecSchema else null
        }
    }
}
