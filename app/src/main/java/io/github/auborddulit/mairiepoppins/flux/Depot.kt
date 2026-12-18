package io.github.auborddulit.mairiepoppins.flux

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File

/** Les annonces et l'état des sources, rangés dans un fichier du téléphone (annonces.json). */
class Depot(private val fichier: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val verrou = Mutex()
    private val _memoire = MutableStateFlow<Memoire?>(null)

    /** La mémoire à jour, pour les écrans qui la suivent ; null tant qu'elle n'a pas été lue. */
    val memoire: StateFlow<Memoire?> = _memoire

    suspend fun lire(): Memoire = verrou.withLock { _memoire.value ?: lireSansVerrou().also { _memoire.value = it } }

    /** Change la mémoire d'un seul coup, à l'abri des autres changements. */
    suspend fun changer(transformation: (Memoire) -> Memoire): Memoire = verrou.withLock {
        val nouvelle = transformation(_memoire.value ?: lireSansVerrou())
        val temporaire = File(fichier.parentFile, fichier.name + ".tmp")
        temporaire.writeText(json.encodeToString(Memoire.serializer(), nouvelle))
        if (!temporaire.renameTo(fichier)) {
            fichier.delete()
            temporaire.renameTo(fichier)
        }
        _memoire.value = nouvelle
        nouvelle
    }

    private fun lireSansVerrou(): Memoire = try {
        if (fichier.exists()) json.decodeFromString(Memoire.serializer(), fichier.readText()) else Memoire()
    } catch (_: Exception) {
        // Fichier abîmé : on repart de zéro plutôt que de planter.
        Memoire()
    }
}
