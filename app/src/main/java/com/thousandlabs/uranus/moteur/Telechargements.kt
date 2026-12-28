package com.thousandlabs.uranus.moteur

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.URLDecoder

enum class EtatTelechargement { EN_COURS, TERMINE, ECHEC, ANNULE }

class Telechargement(val id: Long, val nom: String, val type: String, val source: String) {
    var etat by mutableStateOf(EtatTelechargement.EN_COURS)
    var recus by mutableStateOf(0L)
    var total by mutableStateOf(-1L)
    var uri by mutableStateOf<Uri?>(null)
    var erreur by mutableStateOf<String?>(null)
    internal var tache: Job? = null
}

/** Téléchargements enregistrés dans le dossier « Téléchargements/Uranus » du téléphone. */
object Telechargements {
    val liste = mutableStateListOf<Telechargement>()
    val annonce = mutableStateOf<String?>(null)
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun nomFichier(url: String, entetes: Map<String, String>, type: String?): String {
        val disposition = entetes.entries.firstOrNull { it.key.equals("content-disposition", true) }?.value
        var nom: String? = null
        if (disposition != null) {
            Regex("filename\\*=(?:UTF-8'')?([^;]+)", RegexOption.IGNORE_CASE).find(disposition)?.let {
                nom = runCatching { URLDecoder.decode(it.groupValues[1].trim('"', ' '), "UTF-8") }.getOrNull()
            }
            if (nom.isNullOrBlank()) {
                Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(disposition)?.let { nom = it.groupValues[1].trim() }
            }
        }
        if (nom.isNullOrBlank()) {
            nom = Uri.parse(url).lastPathSegment?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
        }
        var resultat = (nom ?: "telechargement").replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_").take(120).ifBlank { "telechargement" }
        if (!resultat.contains('.') && type != null) {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(type)?.let { resultat += ".$it" }
        }
        return resultat
    }

    fun demarrer(context: Context, nom: String, type: String, source: String, total: Long, flux: InputStream) {
        val t = Telechargement(System.nanoTime(), nom, type, source)
        t.total = total
        liste.add(0, t)
        annonce.value = "Téléchargement de « $nom »"
        t.tache = portee.launch {
            val resolver = context.contentResolver
            var cible: Uri? = null
            try {
                val valeurs = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nom)
                    put(MediaStore.Downloads.MIME_TYPE, type)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Uranus")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val c = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valeurs)
                    ?: throw IllegalStateException("Impossible de créer le fichier.")
                cible = c
                flux.use { entree ->
                    resolver.openOutputStream(c)!!.use { sortie ->
                        val tampon = ByteArray(128 * 1024)
                        var recus = 0L
                        var dernier = 0L
                        while (isActive) {
                            val n = entree.read(tampon)
                            if (n < 0) break
                            sortie.write(tampon, 0, n)
                            recus += n
                            if (recus - dernier > 256 * 1024) {
                                dernier = recus
                                val r = recus
                                withContext(Dispatchers.Main) { t.recus = r }
                            }
                        }
                        val r = recus
                        withContext(Dispatchers.Main) { t.recus = r }
                    }
                }
                if (!isActive) throw InterruptedException()
                resolver.update(c, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
                withContext(Dispatchers.Main) {
                    t.uri = c
                    t.etat = EtatTelechargement.TERMINE
                    annonce.value = "« $nom » est téléchargé."
                }
            } catch (e: Throwable) {
                cible?.let { runCatching { resolver.delete(it, null, null) } }
                withContext(Dispatchers.Main) {
                    if (t.etat != EtatTelechargement.ANNULE) {
                        t.etat = EtatTelechargement.ECHEC
                        t.erreur = e.message ?: "Erreur réseau"
                    }
                }
            }
        }
    }

    fun annuler(t: Telechargement) {
        t.etat = EtatTelechargement.ANNULE
        t.tache?.cancel()
    }

    fun retirer(t: Telechargement) {
        if (t.etat == EtatTelechargement.EN_COURS) annuler(t)
        liste.remove(t)
    }
}
