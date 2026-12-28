package com.thousandlabs.uranus.moteur

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thousandlabs.uranus.donnees.Base
import com.thousandlabs.uranus.donnees.Reglages
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PromptDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate.PromptResponse
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.TranslationsController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.io.File

/** Un onglet : une session Gecko et ce que l'interface en affiche. */
class Onglet(val id: Long, val prive: Boolean, val session: GeckoSession, val popup: Boolean = false) {
    var url by mutableStateOf("")
    var titre by mutableStateOf("")
    var progression by mutableIntStateOf(100)
    var chargement by mutableStateOf(false)
    var peutRetour by mutableStateOf(false)
    var peutAvancer by mutableStateOf(false)
    var securise by mutableStateOf(false)
    var bloques by mutableIntStateOf(0)
    var bureau by mutableStateOf(false)
    var miniature by mutableStateOf<Bitmap?>(null)
    var langue by mutableStateOf<String?>(null)
    var traduit by mutableStateOf(false)
    var media: MediaSession? = null
    var lectureEnCours by mutableStateOf(false)
    var titreMedia by mutableStateOf<String?>(null)
    var etat: String? = null
    var dernierDefilement = 0
    /** Adresse demandée dont le chargement n'a pas encore commencé (évite l'accueil fantôme). */
    var urlDemandee: String? = null
    /** Groupe d'onglets choisi par l'utilisateur (vide : aucun). */
    var groupe by mutableStateOf("")
    /** Autorisation « pistage » du site affiché : sert à couper la protection sur ce site. */
    var permissionPistage by mutableStateOf<GeckoSession.PermissionDelegate.ContentPermission?>(null)
    val protectionCoupee: Boolean
        get() = permissionPistage?.value == GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
    val accueil: Boolean get() = url.isEmpty() || url == "about:blank"
}

object Navigateur {

    lateinit var app: Context
        private set
    lateinit var reglages: Reglages
        private set
    lateinit var base: Base
        private set
    lateinit var runtime: GeckoRuntime
        private set

    val onglets = mutableStateListOf<Onglet>()
    var courant by mutableStateOf<Onglet?>(null)
    val invites = mutableStateListOf<Invite>()
    var pleinEcran by mutableStateOf(false)
    var barreVisible by mutableStateOf(true)
    var popupExtension by mutableStateOf<Onglet?>(null)
    var demandeAndroid by mutableStateOf<Pair<Array<String>, GeckoSession.PermissionDelegate.Callback>?>(null)
    var recherchePage by mutableStateOf(false)
    var annonce by mutableStateOf<String?>(null)

    /** Augmente quand une autre application ouvre une page : l'interface revient alors sur le navigateur. */
    var demandeAffichage by mutableIntStateOf(0)
    /** Onglets privés à déverrouiller de nouveau après un passage en arrière-plan. */
    var privesVerrouilles by mutableStateOf(false)
    /** La liste des onglets privés est affichée (captures d'écran bloquées). */
    var ecranOngletsPrives by mutableStateOf(false)
    private var compteur = 1L
    private var pret = false

    fun initialiser(context: Context) {
        if (pret) return
        app = context.applicationContext
        reglages = Reglages(app)
        base = Base(app)
        if (reglages.modeTor) Tor.demarrer(app)
        runtime = Moteur.runtime(app, reglages)
        Extensions.initialiser(runtime, reglages, Navigateur::ouvrirPopup)
        pret = true
        if (reglages.restaurerOnglets) restaurer()
        if (onglets.isEmpty()) nouvelOnglet(null, prive = false)
    }

    // ---------- Onglets ----------

    private fun creerSession(prive: Boolean): GeckoSession {
        val s = GeckoSessionSettings.Builder()
            .usePrivateMode(prive)
            .useTrackingProtection(true)
            .suspendMediaWhenInactive(!reglages.lectureArrierePlan)
            .allowJavascript(reglages.javascript)
            .build()
        return GeckoSession(s)
    }

    fun nouvelOnglet(url: String?, prive: Boolean, activer: Boolean = true, apres: Onglet? = null): Onglet {
        val o = Onglet(compteur++, prive, creerSession(prive))
        if (apres != null && apres.prive == prive) o.groupe = apres.groupe
        brancher(o)
        o.session.open(runtime)
        val position = apres?.let { onglets.indexOf(it) + 1 }?.takeIf { it > 0 } ?: onglets.size
        onglets.add(position, o)
        if (url != null) charger(o, url)
        if (activer) selectionner(o)
        return o
    }

    fun selectionner(o: Onglet) {
        val ancien = courant
        if (ancien != null && ancien !== o) {
            if (!(reglages.lectureArrierePlan && ancien.lectureEnCours)) ancien.session.setActive(false)
            runtime.webExtensionController.setTabActive(ancien.session, false)
        }
        courant = o
        o.session.setActive(true)
        runtime.webExtensionController.setTabActive(o.session, true)
        barreVisible = true
        recherchePage = false
    }

    fun fermer(o: Onglet) {
        val i = onglets.indexOf(o)
        if (i < 0) return
        onglets.removeAt(i)
        portsLecture.remove(o.session)
        runCatching { o.session.close() }
        if (courant === o) {
            val suivant = onglets.getOrNull(i.coerceAtMost(onglets.size - 1))
                ?: onglets.lastOrNull()
            if (suivant != null) selectionner(suivant) else { courant = null; nouvelOnglet(null, prive = false) }
        }
        sauvegarder()
    }

    fun fermerTout(prives: Boolean) {
        onglets.filter { it.prive == prives }.forEach { fermer(it) }
    }

    /** Passe à l'onglet voisin (geste sur la barre d'adresse). */
    fun ongletVoisin(sens: Int) {
        val o = courant ?: return
        val liste = onglets.filter { it.prive == o.prive && !it.popup }
        val i = liste.indexOf(o)
        if (i < 0 || liste.size < 2) return
        selectionner(liste[(i + sens + liste.size) % liste.size])
    }

    fun fermerAutres(garder: Onglet) {
        onglets.filter { it !== garder && it.prive == garder.prive }.forEach { fermer(it) }
    }

    /** Barre d'adresse : adresse, nom de domaine ou recherche. */
    fun resoudre(texte: String): String {
        val t = texte.trim()
        if (t.isEmpty()) return ""
        val schema = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
        if (schema.containsMatchIn(t) && !t.contains(' ')) {
            val s = t.substringBefore(':').lowercase()
            if (s in setOf("http", "https", "about", "data", "moz-extension", "file", "view-source")) return t
        }
        val domaine = Regex("^(localhost|[\\w-]+(\\.[\\w-]+)+|\\d{1,3}(\\.\\d{1,3}){3})(:\\d+)?(/.*)?$")
        if (!t.contains(' ') && domaine.matches(t)) return "https://$t"
        return reglages.urlRecherche(t)
    }

    /** Texte venu d'une autre application : seule une adresse web est ouverte, le reste est recherché. */
    fun resoudreExterne(texte: String): String {
        val r = resoudre(texte)
        return if (r.startsWith("https://") || r.startsWith("http://")) r else reglages.urlRecherche(texte.trim())
    }

    fun ouvrir(texte: String, o: Onglet? = courant) {
        val url = resoudre(texte)
        if (url.isEmpty()) return
        val cible = o ?: nouvelOnglet(null, prive = false)
        charger(cible, url)
    }

    fun charger(o: Onglet, url: String) {
        o.url = url
        o.urlDemandee = url
        o.session.loadUri(url)
    }

    /** Revient à la page d'accueil d'Uranus dans cet onglet. */
    fun accueil(o: Onglet) {
        o.urlDemandee = null
        o.url = ""
        o.titre = ""
        o.session.loadUri("about:blank")
    }

    fun basculerBureau(o: Onglet) {
        o.bureau = !o.bureau
        val s = o.session.settings
        s.setUserAgentMode(if (o.bureau) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
        s.setViewportMode(if (o.bureau) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
        o.session.reload()
    }

    /** Coupe ou rétablit la protection contre le pistage sur le site affiché. */
    fun basculerProtectionSite(o: Onglet) {
        val p = o.permissionPistage ?: run { annonce = "Réglage indisponible sur cette page."; return }
        val coupee = o.protectionCoupee
        val valeur = if (coupee) GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY else GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
        if (o.prive) runtime.storageController.setPrivateBrowsingPermanentPermission(p, valeur)
        else runtime.storageController.setPermission(p, valeur)
        annonce = if (coupee) "Protection rétablie sur ${android.net.Uri.parse(o.url).host}" else "Protection coupée sur ${android.net.Uri.parse(o.url).host}"
        o.session.reload()
    }

    /** Liaison avec l'extension interne du mode lecture, page par page. */
    val portsLecture = HashMap<GeckoSession, WebExtension.Port>()

    /** Mode lecture : l'article seul, sans publicité (extension interne, tout reste sur le téléphone). */
    fun lecture(o: Onglet) {
        if (!o.url.startsWith("http")) return
        val port = portsLecture[o.session]
        if (port == null) { annonce = "Mode lecture indisponible tant que la page n'est pas chargée."; return }
        port.postMessage(JSONObject().put("cmd", "lecture"))
    }

    /** Mode Tor : nouvelle adresse IP, cookies et cache effacés, pages rechargées. */
    fun nouvelleIdentite() {
        Tor.nouvelleIdentite()
        effacerDonnees(historique = false, cookies = true, cache = true) {
            onglets.filter { !it.accueil }.forEach { it.session.reload() }
            annonce = "Nouvelle identité : nouvelle adresse IP, cookies effacés."
        }
    }

    fun traduire(o: Onglet, versLangue: String = "fr") {
        val source = o.langue ?: "en"
        if (o.traduit) {
            o.session.sessionTranslation?.restoreOriginalPage()
            o.traduit = false
            return
        }
        val options = TranslationsController.SessionTranslation.TranslationOptions.Builder().downloadModel(true).build()
        annonce = "Traduction en cours (sur le téléphone, sans envoyer la page)…"
        o.session.sessionTranslation?.translate(source, versLangue, options)?.accept(
            { o.traduit = true },
            { annonce = "Traduction impossible pour cette page." }
        )
    }

    // ---------- Sessions : branchement des délégués ----------

    private fun ongletDe(session: GeckoSession): Onglet? =
        onglets.firstOrNull { it.session === session } ?: popupExtension?.takeIf { it.session === session }

    private fun brancher(o: Onglet) {
        val s = o.session

        s.setNavigationDelegate(object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession, url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>, hasUserGesture: Boolean
            ) {
                val adresse = url ?: ""
                // La page vierge interne qui précède un chargement ne doit pas afficher l'accueil.
                if (adresse == "about:blank" && o.urlDemandee != null) return
                if (adresse != "about:blank") o.urlDemandee = null
                o.permissionPistage = perms.firstOrNull { it.permission == GeckoSession.PermissionDelegate.PERMISSION_TRACKING }
                o.url = adresse
                o.traduit = false
                o.bloques = 0
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) { o.peutRetour = canGoBack }
            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) { o.peutAvancer = canGoForward }

            override fun onLoadRequest(session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? {
                val uri = request.uri
                if (Extensions.estFichierExtension(uri)) {
                    Extensions.installerDepuisUrl(runtime, uri, Navigateur::ouvrirPopup)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                val schema = uri.substringBefore(':').lowercase()
                if (schema !in setOf("http", "https", "about", "data", "blob", "moz-extension", "resource", "javascript", "file", "view-source")) {
                    // Une application externe ne s'ouvre que si vous avez touché le lien,
                    // jamais à l'initiative de la page (YouTube, réseaux sociaux…).
                    if (request.hasUserGesture) ouvrirAppExterne(uri)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return GeckoResult.fromValue(AllowOrDeny.ALLOW)
            }

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                val nouveau = Onglet(compteur++, o.prive, creerSession(o.prive))
                nouveau.groupe = o.groupe
                brancher(nouveau)
                nouveau.url = uri
                nouveau.urlDemandee = uri
                val i = onglets.indexOf(o)
                onglets.add(if (i >= 0) i + 1 else onglets.size, nouveau)
                selectionner(nouveau)
                return GeckoResult.fromValue(nouveau.session)
            }

            override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? {
                if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.w("UranusEssai", "Erreur ${error.code} (catégorie ${error.category}) : $uri")
                return GeckoResult.fromValue(pageErreur(uri ?: "", error))
            }
        })

        s.setProgressDelegate(object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                o.chargement = true
                o.progression = 5
                o.langue = null
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.i("UranusEssai", "Page ${if (success) "chargée" else "en échec"} : ${o.url} | ${o.titre}")
                o.chargement = false
                o.progression = 100
                sauvegarder()
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) { o.progression = progress }

            override fun onSecurityChange(session: GeckoSession, securityInfo: GeckoSession.ProgressDelegate.SecurityInformation) {
                o.securise = securityInfo.isSecure
            }

            override fun onSessionStateChange(session: GeckoSession, sessionState: GeckoSession.SessionState) {
                o.etat = sessionState.toString()
            }
        })

        s.setContentDelegate(object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                o.titre = title ?: ""
                if (!o.prive && reglages.garderHistorique && o.url.startsWith("http")) base.mettreTitre(o.url, o.titre)
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                if (o === courant) pleinEcran = fullScreen
            }

            override fun onContextMenu(session: GeckoSession, screenX: Int, screenY: Int, element: GeckoSession.ContentDelegate.ContextElement) {
                if (element.linkUri != null || element.srcUri != null) invites.add(Invite.MenuLien(o, element))
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                val entetes = response.headers
                val type = entetes.entries.firstOrNull { it.key.equals("content-type", true) }?.value
                    ?.substringBefore(';')?.trim()?.ifBlank { null } ?: "application/octet-stream"
                val taille = entetes.entries.firstOrNull { it.key.equals("content-length", true) }?.value?.toLongOrNull() ?: -1L
                val corps = response.body ?: return
                response.setReadTimeoutMillis(120_000)
                val nom = Telechargements.nomFichier(response.uri, entetes, type)
                // Jamais de téléchargement sans votre accord : une page ne peut pas déposer de fichier seule.
                invites.add(Invite.Telechargement(o, nom, type, taille, response.uri, corps))
            }

            override fun onCloseRequest(session: GeckoSession) { fermer(o) }

            override fun onCrash(session: GeckoSession) { relancer(o) }

            override fun onKill(session: GeckoSession) { relancer(o) }
        })

        s.setHistoryDelegate(object : GeckoSession.HistoryDelegate {
            override fun onVisited(session: GeckoSession, url: String, lastVisitedURL: String?, flags: Int): GeckoResult<Boolean>? {
                val niveauHaut = flags and GeckoSession.HistoryDelegate.VISIT_TOP_LEVEL != 0
                val erreur = flags and GeckoSession.HistoryDelegate.VISIT_UNRECOVERABLE_ERROR != 0
                if (o.prive || !reglages.garderHistorique || !niveauHaut || erreur) return GeckoResult.fromValue(false)
                base.noterVisite(url, o.titre.takeIf { o.url == url })
                return GeckoResult.fromValue(true)
            }
        })

        s.setContentBlockingDelegate(object : ContentBlocking.Delegate {
            override fun onContentBlocked(session: GeckoSession, event: ContentBlocking.BlockEvent) {
                if (com.thousandlabs.uranus.BuildConfig.ESSAI && o.bloques < 3) android.util.Log.i("UranusEssai", "Pisteur bloqué sur ${o.url}")
                o.bloques += 1
                reglages.pisteursBloques = reglages.pisteursBloques + 1
            }
        })

        s.setScrollDelegate(object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                if (o !== courant || !reglages.masquerBarreAuDefilement) return
                val delta = scrollY - o.dernierDefilement
                o.dernierDefilement = scrollY
                if (scrollY < 40) barreVisible = true
                else if (delta > 12) barreVisible = false
                else if (delta < -12) barreVisible = true
            }
        })

        s.setPromptDelegate(Fenetres(o))

        s.setPermissionDelegate(object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(session: GeckoSession, permissions: Array<String>?, callback: GeckoSession.PermissionDelegate.Callback) {
                if (permissions.isNullOrEmpty()) { callback.grant(); return }
                demandeAndroid = Pair(permissions, callback)
            }

            override fun onContentPermissionRequest(session: GeckoSession, perm: GeckoSession.PermissionDelegate.ContentPermission): GeckoResult<Int>? {
                return when (perm.permission) {
                    // Lecture automatique : son coupé autorisé, son audible refusé (réglage Firefox par défaut)
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE ->
                        GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW)
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE ->
                        GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                    GeckoSession.PermissionDelegate.PERMISSION_TRACKING ->
                        GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                    GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS,
                    GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE,
                    GeckoSession.PermissionDelegate.PERMISSION_STORAGE_ACCESS,
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION,
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION,
                    GeckoSession.PermissionDelegate.PERMISSION_LOCAL_DEVICE_ACCESS,
                    GeckoSession.PermissionDelegate.PERMISSION_LOCAL_NETWORK_ACCESS,
                    GeckoSession.PermissionDelegate.PERMISSION_XR -> {
                        val r = GeckoResult<Int>()
                        invites.add(Invite.Autorisation(o, Uri.parse(perm.uri).host ?: perm.uri, perm.permission, r))
                        r
                    }
                    else -> GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                }
            }

            override fun onMediaPermissionRequest(
                session: GeckoSession, uri: String,
                video: Array<GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                invites.add(Invite.Media(o, Uri.parse(uri).host ?: uri, video, audio, callback))
            }
        })

        s.setMediaSessionDelegate(object : MediaSession.Delegate {
            override fun onActivated(session: GeckoSession, mediaSession: MediaSession) { o.media = mediaSession }
            override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
                o.media = null; o.lectureEnCours = false; LectureService.mettreAJour(app)
            }
            override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
                o.media = mediaSession; o.lectureEnCours = true; LectureService.mettreAJour(app)
            }
            override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
                o.lectureEnCours = false; LectureService.mettreAJour(app)
            }
            override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
                o.lectureEnCours = false; LectureService.mettreAJour(app)
            }
            override fun onMetadata(session: GeckoSession, mediaSession: MediaSession, meta: MediaSession.Metadata) {
                o.titreMedia = meta.title
                LectureService.mettreAJour(app)
            }
        })

        s.setTranslationsSessionDelegate(object : TranslationsController.SessionTranslation.Delegate {
            override fun onTranslationStateChange(session: GeckoSession, translationState: TranslationsController.SessionTranslation.TranslationState?) {
                val langue = translationState?.detectedLanguages?.docLangTag
                if (!langue.isNullOrBlank()) o.langue = langue
            }
        })
    }

    private fun relancer(o: Onglet) {
        runCatching { o.session.close() }
        val i = onglets.indexOf(o)
        if (i < 0) return
        val url = o.url
        val nouveau = Onglet(compteur++, o.prive, creerSession(o.prive))
        brancher(nouveau)
        nouveau.session.open(runtime)
        onglets[i] = nouveau
        if (url.isNotEmpty()) charger(nouveau, url)
        if (courant === o) selectionner(nouveau)
    }

    fun ouvrirAppExterne(uri: String) {
        try {
            val intent = if (uri.startsWith("intent:")) Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
            else Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            intent.addCategory(Intent.CATEGORY_BROWSABLE)
            intent.component = null
            intent.selector = null
            // Une page ne choisit ni les autorisations accordées, ni l'accès aux fichiers d'Uranus.
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            intent.clipData = null
            val schemaDonnee = intent.data?.scheme?.lowercase()
            if (schemaDonnee == "content" || schemaDonnee == "file") { annonce = "Lien d'application bloqué."; return }
            app.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Lien d'application : repli éventuel vers l'adresse web fournie par la page
            if (uri.startsWith("intent:")) {
                val repli = Regex("S\\.browser_fallback_url=([^;]+)").find(uri)?.groupValues?.get(1)
                val adresse = repli?.let { Uri.decode(it) }
                if (adresse != null && (adresse.startsWith("https://") || adresse.startsWith("http://"))) courant?.let { charger(it, adresse) }
            } else annonce = "Aucune application ne peut ouvrir ce lien."
        } catch (_: Exception) {
            annonce = "Lien d'application non valide."
        }
    }

    /** Fenêtre d'une extension (panneau de uBlock Origin, par exemple). */
    fun ouvrirPopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? {
        popupExtension?.let { runCatching { it.session.close() } }
        val o = Onglet(compteur++, courant?.prive ?: false, creerSession(courant?.prive ?: false), popup = true)
        brancher(o)
        o.session.open(runtime)
        o.titre = extension.metaData.name ?: "Extension"
        popupExtension = o
        return GeckoResult.fromValue(o.session)
    }

    /** Ouvre le panneau d'une extension, ou à défaut sa page de réglages. */
    fun ouvrirPanneauExtension(e: WebExtension, o: Onglet) {
        val action = Extensions.actions[e.id]
        if (action != null) {
            runtime.webExtensionController.setTabActive(o.session, true)
            action.click()
            return
        }
        val options = e.metaData.optionsPageUrl
        if (options != null) nouvelOnglet(options, prive = false, apres = o)
        else annonce = "Cette extension n'a pas de panneau."
    }

    fun fermerPopup() {
        popupExtension?.let { runCatching { it.session.close() } }
        popupExtension = null
    }

    private fun pageErreur(uri: String, erreur: WebRequestError): String {
        val (titre, detail) = when (erreur.code) {
            WebRequestError.ERROR_UNKNOWN_HOST -> "Site introuvable" to "Vérifiez l'adresse ou votre connexion. Le DNS chiffré choisi dans les réglages est peut-être injoignable."
            WebRequestError.ERROR_OFFLINE, WebRequestError.ERROR_NET_INTERRUPT, WebRequestError.ERROR_NET_TIMEOUT, WebRequestError.ERROR_NET_RESET ->
                "Connexion impossible" to "Le réseau ne répond pas. Vérifiez votre connexion puis réessayez."
            WebRequestError.ERROR_CONNECTION_REFUSED -> "Connexion refusée" to "Le serveur a refusé la connexion."
            WebRequestError.ERROR_SECURITY_SSL, WebRequestError.ERROR_SECURITY_BAD_CERT ->
                "Connexion non sécurisée" to "Le certificat de ce site n'est pas valide. Uranus a bloqué la page pour vous protéger."
            WebRequestError.ERROR_HTTPS_ONLY -> "Ce site ne propose pas de connexion sécurisée" to "Le mode HTTPS uniquement est actif. Vous pouvez le désactiver dans Réglages, Protection, si vous faites confiance à ce site."
            WebRequestError.ERROR_SAFEBROWSING_MALWARE_URI, WebRequestError.ERROR_SAFEBROWSING_PHISHING_URI,
            WebRequestError.ERROR_SAFEBROWSING_UNWANTED_URI, WebRequestError.ERROR_SAFEBROWSING_HARMFUL_URI ->
                "Site dangereux bloqué" to "Ce site est signalé comme frauduleux ou malveillant."
            WebRequestError.ERROR_MALFORMED_URI -> "Adresse incorrecte" to "Cette adresse n'est pas valide."
            WebRequestError.ERROR_UNKNOWN_PROTOCOL -> "Lien non pris en charge" to "Ce type de lien ne peut pas être ouvert dans le navigateur."
            else -> "Page indisponible" to "La page n'a pas pu être chargée (code ${erreur.code})."
        }
        val adresse = uri.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
        val lien = if (uri.startsWith("http://") || uri.startsWith("https://")) adresse else "about:blank"
        val html = """<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>$titre</title><style>
body{margin:0;font-family:system-ui,sans-serif;background:#061322;color:#E3F1F4;display:flex;min-height:100vh;align-items:center;justify-content:center}
main{max-width:520px;padding:32px}svg{width:56px;height:56px;stroke:#5ED9D6}h1{font-size:22px;margin:18px 0 8px}
p{color:#9DB7C2;line-height:1.5}code{display:block;margin-top:16px;color:#5F7D8A;word-break:break-all;font-size:13px}
a{display:inline-block;margin-top:24px;padding:12px 22px;border-radius:10px;background:#0E4A5E;color:#E3F1F4;text-decoration:none}
</style></head><body><main>
<svg viewBox="0 0 24 24" fill="none" stroke-width="1.6" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v6M12 16.5v.5"/></svg>
<h1>$titre</h1><p>$detail</p><code>$adresse</code><a href="$lien">Réessayer</a></main></body></html>"""
        return "data:text/html;charset=utf-8;base64," + Base64.encodeToString(html.toByteArray(), Base64.NO_WRAP)
    }

    // ---------- Sauvegarde des onglets (onglets privés jamais enregistrés) ----------

    private fun fichierOnglets() = File(app.filesDir, "onglets.json")

    fun sauvegarder() {
        if (!pret) return
        if (!reglages.restaurerOnglets) { fichierOnglets().delete(); return }
        val tableau = JSONArray()
        onglets.filter { !it.prive && !it.popup }.forEach { o ->
            tableau.put(JSONObject().apply {
                put("url", o.url); put("titre", o.titre); put("etat", o.etat ?: ""); put("actif", o === courant); put("groupe", o.groupe)
            })
        }
        runCatching { fichierOnglets().writeText(tableau.toString()) }
    }

    private fun restaurer() {
        val f = fichierOnglets()
        if (!f.exists()) return
        val tableau = runCatching { JSONArray(f.readText()) }.getOrNull() ?: return
        var actif: Onglet? = null
        for (i in 0 until tableau.length()) {
            val j = tableau.getJSONObject(i)
            val o = nouvelOnglet(null, prive = false, activer = false)
            o.url = j.optString("url")
            o.titre = j.optString("titre")
            o.groupe = j.optString("groupe")
            val etat = j.optString("etat")
            val restaure = etat.isNotEmpty() && runCatching {
                o.session.restoreState(GeckoSession.SessionState.fromString(etat)!!)
            }.isSuccess
            if (!restaure && o.url.isNotEmpty() && !o.accueil) charger(o, o.url)
            if (j.optBoolean("actif")) actif = o
        }
        (actif ?: onglets.lastOrNull())?.let { selectionner(it) }
    }

    /** Relance complète d'Uranus (nécessaire pour activer ou couper le mode Tor). */
    fun redemarrer(context: Context) {
        sauvegarder()
        val i = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val attente = android.app.PendingIntent.getActivity(context, 42, i, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_CANCEL_CURRENT)
        val alarmes = context.getSystemService(android.app.AlarmManager::class.java)
        alarmes?.set(android.app.AlarmManager.RTC, System.currentTimeMillis() + 600, attente)
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    /** Effacement des données de navigation. */
    fun effacerDonnees(historique: Boolean, cookies: Boolean, cache: Boolean, onFini: () -> Unit = {}) {
        if (historique) base.effacerHistorique()
        var drapeaux = 0L
        if (cookies) drapeaux = drapeaux or org.mozilla.geckoview.StorageController.ClearFlags.SITE_DATA or
            org.mozilla.geckoview.StorageController.ClearFlags.AUTH_SESSIONS
        if (cache) drapeaux = drapeaux or org.mozilla.geckoview.StorageController.ClearFlags.ALL_CACHES
        if (drapeaux == 0L) { onFini(); return }
        runtime.storageController.clearData(drapeaux).accept({ onFini() }, { onFini() })
    }
}

/** Fenêtres demandées par les pages : transmises à l'interface sous forme d'[Invite]. */
private class Fenetres(val o: Onglet) : PromptDelegate {
    private var compte = 0
    private var depuis = 0L

    private fun <T : Invite> ajouter(creer: (GeckoResult<PromptResponse>) -> T): GeckoResult<PromptResponse> {
        val r = GeckoResult<PromptResponse>()
        Navigateur.invites.add(creer(r))
        return r
    }

    /** Une page qui enchaîne les messages est réduite au silence (anti-harcèlement par alertes). */
    private fun tropDeMessages(): Boolean {
        val maintenant = System.currentTimeMillis()
        if (maintenant - depuis > 20_000) { depuis = maintenant; compte = 0 }
        compte++
        return compte > 4
    }

    override fun onAlertPrompt(session: GeckoSession, prompt: PromptDelegate.AlertPrompt): GeckoResult<PromptResponse> =
        if (tropDeMessages()) GeckoResult.fromValue(prompt.dismiss())
        else ajouter { Invite.Alerte(o, prompt.title, prompt.message ?: "", prompt, it) }

    override fun onButtonPrompt(session: GeckoSession, prompt: PromptDelegate.ButtonPrompt): GeckoResult<PromptResponse> =
        if (tropDeMessages()) GeckoResult.fromValue(prompt.confirm(PromptDelegate.ButtonPrompt.Type.NEGATIVE))
        else ajouter { Invite.Confirmation(o, prompt.title, prompt.message ?: "", prompt, it) }

    override fun onTextPrompt(session: GeckoSession, prompt: PromptDelegate.TextPrompt): GeckoResult<PromptResponse> =
        if (tropDeMessages()) GeckoResult.fromValue(prompt.dismiss())
        else ajouter { Invite.Saisie(o, prompt.title, prompt.message ?: "", prompt.defaultValue ?: "", prompt, it) }

    override fun onAuthPrompt(session: GeckoSession, prompt: PromptDelegate.AuthPrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Identification(o, prompt.title, prompt.message ?: "", prompt, it) }

    override fun onChoicePrompt(session: GeckoSession, prompt: PromptDelegate.ChoicePrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Choix(o, prompt, it) }

    override fun onColorPrompt(session: GeckoSession, prompt: PromptDelegate.ColorPrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Couleur(o, prompt, it) }

    override fun onDateTimePrompt(session: GeckoSession, prompt: PromptDelegate.DateTimePrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.DateHeure(o, prompt, it) }

    override fun onFilePrompt(session: GeckoSession, prompt: PromptDelegate.FilePrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Fichier(o, prompt, it) }

    override fun onPopupPrompt(session: GeckoSession, prompt: PromptDelegate.PopupPrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Fenetre(o, prompt.targetUri, prompt, it) }

    override fun onRepostConfirmPrompt(session: GeckoSession, prompt: PromptDelegate.RepostConfirmPrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Renvoi(o, prompt, it) }

    override fun onBeforeUnloadPrompt(session: GeckoSession, prompt: PromptDelegate.BeforeUnloadPrompt): GeckoResult<PromptResponse> =
        ajouter { Invite.Quitter(o, prompt, it) }
}
