package com.thousandlabs.uranus.moteur

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.thousandlabs.uranus.MainActivity
import com.thousandlabs.uranus.R

/**
 * Lecture en arrière-plan : garde Uranus éveillé quand une vidéo ou une musique joue,
 * même écran éteint, avec une notification Lecture / Pause.
 */
class LectureService : Service() {

    companion object {
        private const val CANAL = "lecture"
        private const val ID = 7
        private const val ACTION_PAUSE = "com.thousandlabs.uranus.PAUSE"
        private const val ACTION_LECTURE = "com.thousandlabs.uranus.LECTURE"
        private const val ACTION_ARRET = "com.thousandlabs.uranus.ARRET"
        private var actif = false

        private fun ongletMedia(): Onglet? =
            Navigateur.onglets.firstOrNull { it.lectureEnCours } ?: Navigateur.onglets.firstOrNull { it.media != null && it.titreMedia != null }

        fun mettreAJour(context: Context) {
            if (!Navigateur.reglages.lectureArrierePlan) return
            val enLecture = Navigateur.onglets.any { it.lectureEnCours }
            if (enLecture || actif) {
                val i = Intent(context, LectureService::class.java)
                runCatching {
                    if (enLecture) ContextCompat.startForegroundService(context, i) else context.startService(i)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> ongletMedia()?.media?.pause()
            ACTION_LECTURE -> ongletMedia()?.media?.play()
            ACTION_ARRET -> { ongletMedia()?.media?.pause(); arreter(); return START_NOT_STICKY }
        }
        val o = ongletMedia()
        if (o == null) { arreter(); return START_NOT_STICKY }
        val n = notification(o)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(ID, n)
        }
        actif = true
        if (!o.lectureEnCours) {
            // En pause : la notification reste, mais le service n'empêche plus la mise en veille.
            stopForeground(STOP_FOREGROUND_DETACH)
            getSystemService(NotificationManager::class.java).notify(ID, n)
        }
        return START_NOT_STICKY
    }

    private fun arreter() {
        actif = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(o: Onglet): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CANAL) == null) {
            nm.createNotificationChannel(NotificationChannel(CANAL, "Lecture en arrière-plan", NotificationManager.IMPORTANCE_LOW))
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val ouvrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
        fun action(a: String, code: Int) = PendingIntent.getService(this, code, Intent(this, LectureService::class.java).setAction(a), flags)
        val titre = o.titreMedia?.takeIf { it.isNotBlank() } ?: o.titre.ifBlank { "Lecture en cours" }
        val site = android.net.Uri.parse(o.url).host ?: ""
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(titre)
            .setContentText(site)
            .setContentIntent(ouvrir)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(o.lectureEnCours)
            .setVisibility(if (o.prive) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PUBLIC)
            .apply {
                if (o.lectureEnCours) addAction(0, "Pause", action(ACTION_PAUSE, 1))
                else addAction(0, "Lecture", action(ACTION_LECTURE, 2))
                addAction(0, "Fermer", action(ACTION_ARRET, 3))
            }
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle().setShowActionsInCompactView(0, 1))
            .build()
    }
}
