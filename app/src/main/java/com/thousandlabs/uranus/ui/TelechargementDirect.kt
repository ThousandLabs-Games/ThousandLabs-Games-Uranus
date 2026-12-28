package com.thousandlabs.uranus.ui

import android.content.Context
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Telechargements
import org.mozilla.geckoview.GeckoWebExecutor
import org.mozilla.geckoview.WebRequest

/** Téléchargement d'une adresse (lien ou image) par le moteur Gecko : mêmes protections, même DNS chiffré. */
object TelechargementDirect {
    fun enregistrer(context: Context, url: String, referent: String?, prive: Boolean = false) {
        if (url.startsWith("data:") || url.startsWith("blob:")) {
            Navigateur.annonce = "Cette image ne peut pas être enregistrée directement."
            return
        }
        val requete = WebRequest.Builder(url).apply { if (referent != null && referent.startsWith("http")) referrer(referent) }.build()
        val drapeaux = if (prive) GeckoWebExecutor.FETCH_FLAGS_PRIVATE else GeckoWebExecutor.FETCH_FLAGS_NONE
        GeckoWebExecutor(Navigateur.runtime).fetch(requete, drapeaux).accept({ reponse ->
            val r = reponse ?: return@accept
            val corps = r.body ?: return@accept
            val entetes = r.headers
            val type = entetes.entries.firstOrNull { it.key.equals("content-type", true) }?.value
                ?.substringBefore(';')?.trim()?.ifBlank { null } ?: "application/octet-stream"
            val taille = entetes.entries.firstOrNull { it.key.equals("content-length", true) }?.value?.toLongOrNull() ?: -1L
            Telechargements.demarrer(context.applicationContext, Telechargements.nomFichier(r.uri, entetes, type), type, r.uri, taille, corps)
        }, { Navigateur.annonce = "Téléchargement impossible." })
    }
}
