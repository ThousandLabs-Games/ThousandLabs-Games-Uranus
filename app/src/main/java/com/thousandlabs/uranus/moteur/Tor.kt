package com.thousandlabs.uranus.moteur

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import org.torproject.jni.TorService
import java.io.File

/**
 * Réseau Tor intégré : masque l'adresse IP et la position, contourne les blocages.
 * Tor tourne dans Uranus même ; Gecko lui confie tout son trafic (aucune fuite directe).
 */
object Tor {
    const val PORT = 19150

    enum class Etat { ARRETE, CONNEXION, CONNECTE }

    val etat = mutableStateOf(Etat.ARRETE)
    private var lance = false

    @Volatile private var service: TorService? = null

    private val connexion = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = (binder as? TorService.LocalBinder)?.service
        }
        override fun onServiceDisconnected(name: ComponentName?) { service = null; etat.value = Etat.ARRETE }
    }

    /** Demande à Tor de nouveaux circuits : les sites voient une autre adresse IP. */
    fun nouvelleIdentite() {
        val s = service ?: return
        Thread { runCatching { s.torControlConnection?.signal("NEWNYM") } }.start()
    }

    private val recepteur = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getStringExtra(TorService.EXTRA_SERVICE_PACKAGE_NAME) != context.packageName) return
            val ancien = etat.value
            etat.value = when (intent.getStringExtra(TorService.EXTRA_STATUS)) {
                TorService.STATUS_ON, TorService.STATUS_CLIENT_CIRCUIT_ESTABLISHED -> Etat.CONNECTE
                TorService.STATUS_STARTING -> Etat.CONNEXION
                else -> Etat.ARRETE
            }
            if (ancien != Etat.CONNECTE && etat.value == Etat.CONNECTE) {
                // Les pages demandées pendant la connexion sont rechargées.
                Navigateur.onglets.filter { !it.accueil }.forEach { it.session.reload() }
            }
        }
    }

    fun demarrer(context: Context) {
        if (lance) return
        lance = true
        val app = context.applicationContext
        // Port fixe, connu du moteur Gecko avant son démarrage.
        runCatching {
            val torrc = TorService.getTorrc(app)
            torrc.parentFile?.mkdirs()
            torrc.writeText("SOCKSPort 127.0.0.1:$PORT IsolateDestAddr\nHTTPTunnelPort 0\nAvoidDiskWrites 1\n")
        }
        ContextCompat.registerReceiver(app, recepteur, IntentFilter(TorService.ACTION_STATUS), ContextCompat.RECEIVER_NOT_EXPORTED)
        etat.value = Etat.CONNEXION
        app.bindService(Intent(app, TorService::class.java), connexion, Context.BIND_AUTO_CREATE)
    }

    @Suppress("unused")
    private fun dossier(context: Context): File = File(context.filesDir, "tor")
}
