package com.thousandlabs.uranus

import android.app.Application

/**
 * Application Uranus. Le moteur Gecko est démarré par l'écran principal uniquement :
 * ses processus de contenu (pages, extensions) relancent aussi cette classe.
 */
class UranusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        IconeDuMoment.contexte = applicationContext
        // Seul le processus principal gère l'icône (pas les processus des pages).
        if (getProcessName() == packageName) runCatching { IconeDuMoment.programmer(this) }
    }
}
