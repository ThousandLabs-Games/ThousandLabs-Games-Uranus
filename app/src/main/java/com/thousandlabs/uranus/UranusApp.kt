package com.thousandlabs.uranus

import android.app.Application

/**
 * Application Uranus. Le moteur Gecko est démarré par l'écran principal uniquement :
 * ses processus de contenu (pages, extensions) relancent aussi cette classe.
 */
class UranusApp : Application()
