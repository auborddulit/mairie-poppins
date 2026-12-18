package io.github.auborddulit.mairiepoppins.flux

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.URLDecoder

class AnnuaireTest {
    @get:Rule
    val dossier = TemporaryFolder()

    private val jour = 24 * 3600_000L
    private var maintenant = 1_800_000_000_000L

    @Test
    fun ficheLue() {
        val r = Annuaire.analyser(String(ressource("annuaire-mairie.json")), maintenant)
        val infos = (r as LectureAnnuaire.Lue).infos
        assertEquals(4, infos.plages.size)
        assertEquals(Plage(1, 1, listOf(Intervalle(540, 690), Intervalle(900, 1080))), infos.plages[0])
        assertEquals(Plage(2, 2, listOf(Intervalle(540, 690))), infos.plages[1])
        assertEquals("Et sur rendez-vous.", infos.commentaire)
        assertEquals("le premier numéro", "04 68 00 00 00", infos.telephone)
        assertEquals("la première adresse", "secretariat@exemple.fr", infos.courriel)
        // L'adresse du lieu, pas la boîte postale.
        assertEquals("1 place de la Mairie, Mairie", infos.voie)
        assertEquals("66820 Exemple-de-Conflent", infos.commune)
        assertEquals(42.56, infos.latitude!!, 0.0)
        assertEquals(2.40, infos.longitude!!, 0.0)
        assertEquals(maintenant, infos.verifieLe)
    }

    @Test
    fun ficheAbsenteOuReponseIllisible() {
        assertEquals(LectureAnnuaire.Introuvable, Annuaire.analyser(String(ressource("annuaire-vide.json")), maintenant))
        assertEquals(LectureAnnuaire.Illisible, Annuaire.analyser("<html>panne</html>", maintenant))
        assertEquals(LectureAnnuaire.Illisible, Annuaire.analyser("""{"erreur": 1}""", maintenant))
        // Une fiche sans rien d'utile compte comme absente.
        assertEquals(LectureAnnuaire.Introuvable, Annuaire.analyser("""{"results": [{"nom": "Mairie", "plage_ouverture": "pas du json"}]}""", maintenant))
    }

    @Test
    fun luDansLApiAuPlusUneFoisParSemaine() = runTest {
        ServeurDEssai().use { s ->
            s.reponses["/records"] = { ServeurDEssai.Reponse(200, ressource("annuaire-mairie.json")) }
            val fichier = File(dossier.root, "infos.json")
            val annuaire = Annuaire(fichier, Telechargeur(userAgent("0.1.1"), 5_000), s.adresse("/records")) { maintenant }

            assertTrue("jamais lu : à lire", annuaire.aRelire(annuaire.lire()["fillols"]))
            val r = annuaire.mettreAJour(Sources.FILLOLS)
            assertTrue(r is LectureAnnuaire.Lue)
            val q = URLDecoder.decode(s.requetes.single().parametres, "UTF-8")
            assertTrue(q, q.contains("""where=id="${Sources.FILLOLS.annuaire}""""))
            assertEquals("MairiePoppins/0.1.1", s.requetes.single().userAgent)

            // Rangé sur le téléphone, relu tel quel.
            val relu = Annuaire(fichier, Telechargeur("x"), s.adresse("/records")) { maintenant }.lire()["fillols"]
            assertEquals("04 68 00 00 00", relu?.infos?.telephone)

            maintenant += 6 * jour
            assertFalse("lu il y a 6 jours : rien à faire", annuaire.aRelire(annuaire.lire()["fillols"]))
            maintenant += 1 * jour
            assertTrue("lu il y a 7 jours : à relire", annuaire.aRelire(annuaire.lire()["fillols"]))

            // L'annuaire ne répond plus : on garde ce qu'on avait.
            s.reponses["/records"] = { ServeurDEssai.Reponse(500) }
            assertEquals(LectureAnnuaire.SiteMuet, annuaire.mettreAJour(Sources.FILLOLS))
            assertNotNull(annuaire.lire()["fillols"]?.infos)

            // Plus de fiche : l'appli le dit, et ne redemande pas avant une semaine.
            s.reponses["/records"] = { ServeurDEssai.Reponse(200, ressource("annuaire-vide.json")) }
            assertEquals(LectureAnnuaire.Introuvable, annuaire.mettreAJour(Sources.FILLOLS))
            val etat = annuaire.lire()["fillols"]
            assertNull(etat?.infos)
            assertTrue(etat!!.introuvable)
            assertFalse(annuaire.aRelire(etat))
        }
    }
}
