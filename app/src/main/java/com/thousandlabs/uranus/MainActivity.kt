package com.thousandlabs.uranus

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.thousandlabs.uranus.moteur.Invite
import com.thousandlabs.uranus.moteur.LectureService
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.ui.Racine
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession

class MainActivity : FragmentActivity() {

    private var verrouille by mutableStateOf(false)
    private var fichierEnAttente: Invite.Fichier? = null
    private var quitter = false

    private val choixFichiers = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val i = fichierEnAttente ?: return@registerForActivityResult
        fichierEnAttente = null
        Navigateur.invites.remove(i)
        val data = res.data
        val uris = buildList {
            data?.clipData?.let { c -> for (k in 0 until c.itemCount) add(c.getItemAt(k).uri) }
            if (isEmpty()) data?.data?.let { add(it) }
        }
        when {
            uris.isEmpty() -> i.r.complete(i.prompt.dismiss())
            i.prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE -> i.r.complete(i.prompt.confirm(this, uris.toTypedArray()))
            else -> i.r.complete(i.prompt.confirm(this, uris.first()))
        }
    }

    private val permissionsAndroid = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val demande = Navigateur.demandeAndroid ?: return@registerForActivityResult
        Navigateur.demandeAndroid = null
        if (res.values.all { it }) demande.second.grant() else demande.second.reject()
    }

    private val permissionNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Navigateur.initialiser(this)
        verrouille = Navigateur.reglages.verrouillage && Navigateur.reglages.codeVerrou.isNotEmpty()
        traiterIntent(intent)

        setContent {
            Racine(
                verrouille = verrouille,
                onDeverrouille = { verrouille = false },
                onQuitter = { moveTaskToBack(true) },
                onFichier = ::choisirFichier
            )
        }

        // Captures d'écran bloquées en onglet privé, plein écran des vidéos, demandes d'autorisations Android
        lifecycleScope.launch {
            snapshotFlow {
                (Navigateur.courant?.prive == true || Navigateur.ecranOngletsPrives) && Navigateur.reglages.bloquerCapturesPrive || verrouille
            }.collect { secret ->
                if (secret) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        // Verrou actif : l'aperçu dans les applications récentes reste masqué.
        lifecycleScope.launch {
            snapshotFlow { Navigateur.reglages.verrouillage && Navigateur.reglages.codeVerrou.isNotEmpty() }.collect { v ->
                if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!v)
            }
        }
        lifecycleScope.launch {
            snapshotFlow { Navigateur.pleinEcran }.collect { plein ->
                val c = WindowCompat.getInsetsController(window, window.decorView)
                if (plein) {
                    c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    c.hide(WindowInsetsCompat.Type.systemBars())
                } else c.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        lifecycleScope.launch {
            snapshotFlow { Navigateur.demandeAndroid }.collect { d ->
                if (d != null) {
                    val manquantes = d.first.filter { ContextCompat.checkSelfPermission(this@MainActivity, it) != PackageManager.PERMISSION_GRANTED }
                    if (manquantes.isEmpty()) { Navigateur.demandeAndroid = null; d.second.grant() }
                    else permissionsAndroid.launch(manquantes.toTypedArray())
                }
            }
        }
        lifecycleScope.launch {
            snapshotFlow { Navigateur.onglets.any { it.lectureEnCours } }.collect { lecture ->
                if (lecture && android.os.Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this@MainActivity, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) permissionNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun choisirFichier(i: Invite.Fichier) {
        if (fichierEnAttente != null) return
        fichierEnAttente = i
        val types = i.prompt.mimeTypes?.filter { it.isNotBlank() }.orEmpty()
        val intent = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
        intent.type = if (types.size == 1) types[0] else "*/*"
        if (types.size > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray())
        if (i.prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE) intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        try {
            choixFichiers.launch(Intent.createChooser(intent, "Choisir un fichier"))
        } catch (_: Exception) {
            fichierEnAttente = null
            Navigateur.invites.remove(i)
            i.r.complete(i.prompt.dismiss())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        traiterIntent(intent)
    }

    private fun traiterIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString?.let { url ->
                if (url.startsWith("http://") || url.startsWith("https://")) Navigateur.nouvelOnglet(url, prive = false)
            }
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { texte ->
                val lien = Regex("https?://\\S+").find(texte)?.value
                Navigateur.nouvelOnglet(lien ?: Navigateur.resoudreExterne(texte), prive = false)
            }
            Intent.ACTION_WEB_SEARCH, Intent.ACTION_SEARCH -> intent.getStringExtra("query")?.let { q ->
                Navigateur.nouvelOnglet(Navigateur.resoudreExterne(q), prive = false)
            }
            ACTION_ONGLET_PRIVE -> Navigateur.nouvelOnglet(null, prive = true)
            ACTION_NOUVEL_ONGLET -> Navigateur.nouvelOnglet(null, prive = false)
        }
        if (intent.action in listOf(Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_WEB_SEARCH, Intent.ACTION_SEARCH, ACTION_ONGLET_PRIVE, ACTION_NOUVEL_ONGLET)) {
            Navigateur.demandeAffichage += 1
        }
        intent.action = null
    }

    override fun onResume() {
        super.onResume()
        vivante = true
        auPremierPlan = true
        arrierePlanDepuis = 0L
        Navigateur.courant?.session?.setActive(true)
    }

    override fun onStop() {
        super.onStop()
        auPremierPlan = false
        if (!isChangingConfigurations) {
            arrierePlanDepuis = System.currentTimeMillis()
            if (IconeDuMoment.aChanger(this)) runCatching { IconeDuMoment.programmerBientot(applicationContext) }
        }
        val r = Navigateur.reglages
        Navigateur.sauvegarder()
        val lecture = Navigateur.courant?.lectureEnCours == true && r.lectureArrierePlan
        if (!lecture) Navigateur.courant?.session?.setActive(false)
        if (r.verrouillage && r.codeVerrou.isNotEmpty() && !isChangingConfigurations) verrouille = true
        if (r.verrouOngletsPrives && !r.verrouillage && r.codeVerrou.isNotEmpty() && !isChangingConfigurations &&
            Navigateur.onglets.any { it.prive }) Navigateur.privesVerrouilles = true
        if (lecture) LectureService.mettreAJour(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) vivante = false
        if (isFinishing && !isChangingConfigurations) runCatching { IconeDuMoment.appliquer(applicationContext) }
        if (isFinishing && !isChangingConfigurations) {
            // Les onglets privés disparaissent avec l'application.
            Navigateur.onglets.filter { it.prive }.forEach { Navigateur.fermer(it) }
            if (Navigateur.reglages.effacerALaSortie) Navigateur.effacerDonnees(historique = true, cookies = true, cache = true)
        }
    }

    companion object {
        /** État de l'écran, pour changer l'icône sans jamais gêner (voir IconeDuMoment). */
        @Volatile var vivante = false
        @Volatile var auPremierPlan = false
        @Volatile var arrierePlanDepuis = 0L
        const val ACTION_ONGLET_PRIVE = "com.thousandlabs.uranus.ONGLET_PRIVE"
        const val ACTION_NOUVEL_ONGLET = "com.thousandlabs.uranus.NOUVEL_ONGLET"
    }
}

@Suppress("unused")
private fun Uri.estWeb() = scheme == "http" || scheme == "https"
