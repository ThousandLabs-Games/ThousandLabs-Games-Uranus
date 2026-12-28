package com.thousandlabs.uranus.moteur

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.thousandlabs.uranus.donnees.Reglages
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/** Ouvre la fenêtre d'une extension (par exemple le panneau de uBlock Origin). */
typealias OuvrirPopup = (WebExtension, WebExtension.Action) -> GeckoResult<GeckoSession>?

/** Demande d'installation d'une extension, affichée à l'utilisateur. */
class DemandeExtension(
    val extension: WebExtension,
    val permissions: List<String>,
    val origines: List<String>,
    val resultat: GeckoResult<WebExtension.PermissionPromptResponse>
)

/**
 * Extensions Firefox : uBlock Origin installé d'office, toutes les autres
 * depuis addons.mozilla.org, avec confirmation.
 */
object Extensions {

    const val ID_UBLOCK = "uBlock0@raymondhill.net"
    private const val URL_UBLOCK = "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
    const val ID_DARKREADER = "addon@darkreader.org"
    private const val URL_DARKREADER = "https://addons.mozilla.org/firefox/downloads/latest/darkreader/latest.xpi"
    /** Extension interne du mode lecture (fournie avec l'application, jamais téléchargée). */
    const val ID_LECTURE = "lecture@uranus.thousandlabs"
    private const val URL_LECTURE = "resource://android/assets/extensions/lecture/"
    const val URL_CATALOGUE = "https://addons.mozilla.org/android/"

    val liste = mutableStateListOf<WebExtension>()
    val demande = mutableStateOf<DemandeExtension?>(null)
    val message = mutableStateOf<String?>(null)

    /** Bouton de chaque extension (sert à ouvrir son panneau). */
    val actions = HashMap<String, WebExtension.Action>()

    /** Identifiants des extensions installées automatiquement (sans confirmation). */
    private val automatiques = HashSet<String>()

    fun initialiser(runtime: GeckoRuntime, reglages: Reglages, onPopup: OuvrirPopup) {
        val c = runtime.webExtensionController
        c.setPromptDelegate(object : WebExtensionController.PromptDelegate {
            override fun onInstallPromptRequest(
                extension: WebExtension,
                permissions: Array<String>,
                origins: Array<String>,
                dataCollectionPermissions: Array<String>
            ): GeckoResult<WebExtension.PermissionPromptResponse> {
                if (extension.id in automatiques) {
                    return GeckoResult.fromValue(WebExtension.PermissionPromptResponse(true, true, false))
                }
                val r = GeckoResult<WebExtension.PermissionPromptResponse>()
                demande.value = DemandeExtension(extension, permissions.toList(), origins.toList(), r)
                return r
            }

            override fun onUpdatePrompt(
                extension: WebExtension,
                newPermissions: Array<String>,
                newOrigins: Array<String>,
                newDataCollectionPermissions: Array<String>
            ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(AllowOrDeny.ALLOW)

            override fun onOptionalPrompt(
                extension: WebExtension,
                permissions: Array<String>,
                origins: Array<String>,
                dataCollectionPermissions: Array<String>
            ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(AllowOrDeny.ALLOW)
        })
        c.setAddonManagerDelegate(object : WebExtensionController.AddonManagerDelegate {
            override fun onInstalled(extension: WebExtension) { rafraichir(runtime, onPopup) }
            override fun onUninstalled(extension: WebExtension) { rafraichir(runtime, onPopup) }
            override fun onEnabled(extension: WebExtension) { rafraichir(runtime, onPopup) }
            override fun onDisabled(extension: WebExtension) { rafraichir(runtime, onPopup) }
        })
        runtime.webExtensionController.ensureBuiltIn(URL_LECTURE, ID_LECTURE).accept({ e ->
            if (e != null) {
                runtime.webExtensionController.setAllowedInPrivateBrowsing(e, true)
                // Canal privé entre Uranus et le mode lecture : une page ne peut pas le déclencher elle-même.
                e.setMessageDelegate(object : WebExtension.MessageDelegate {
                    override fun onConnect(port: WebExtension.Port) {
                        val session = port.sender.session ?: return
                        Navigateur.portsLecture[session] = port
                        port.setDelegate(object : WebExtension.PortDelegate {
                            override fun onDisconnect(p: WebExtension.Port) {
                                if (Navigateur.portsLecture[session] === p) Navigateur.portsLecture.remove(session)
                            }
                        })
                    }
                }, "uranus")
            }
        }, { })
        rafraichir(runtime, onPopup) { installees ->
            if (reglages.bloqueur && installees.none { it.id == ID_UBLOCK }) installerUblock(runtime, onPopup)
            if (reglages.pagesSombres && installees.none { it.id == ID_DARKREADER }) installerAuto(runtime, ID_DARKREADER, URL_DARKREADER, "Dark Reader", onPopup)
            val jour = 24L * 3600 * 1000
            if (System.currentTimeMillis() - reglages.derniereMajExtensions > jour) {
                reglages.derniereMajExtensions = System.currentTimeMillis()
                installees.filter { !it.isBuiltIn }.forEach { e ->
                    c.update(e).accept({ }, { })
                }
            }
        }
    }

    fun installerUblock(runtime: GeckoRuntime, onPopup: OuvrirPopup) {
        automatiques += ID_UBLOCK
        runtime.webExtensionController.install(URL_UBLOCK, WebExtensionController.INSTALLATION_METHOD_MANAGER).accept(
            { e ->
                if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.i("UranusEssai", "uBlock Origin installé : ${e?.metaData?.version}")
                if (e != null) {
                    runtime.webExtensionController.setAllowedInPrivateBrowsing(e, true)
                    message.value = "uBlock Origin est installé et actif."
                }
                rafraichir(runtime, onPopup)
            },
            { t ->
                if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.w("UranusEssai", "uBlock Origin : échec", t)
                message.value = "uBlock Origin n'a pas pu être installé (pas de connexion ?). Nouvel essai au prochain lancement."
            }
        )
    }

    /** Installation sans confirmation d'une extension choisie par Uranus (Dark Reader…). */
    fun installerAuto(runtime: GeckoRuntime, id: String, url: String, nom: String, onPopup: OuvrirPopup) {
        automatiques += id
        runtime.webExtensionController.install(url, WebExtensionController.INSTALLATION_METHOD_MANAGER).accept(
            { e ->
                if (e != null) {
                    runtime.webExtensionController.setAllowedInPrivateBrowsing(e, true)
                    message.value = "$nom est installé et actif."
                }
                rafraichir(runtime, onPopup)
            },
            { message.value = "$nom n'a pas pu être installé (pas de connexion ?). Nouvel essai au prochain lancement." }
        )
    }

    /** Mode sombre forcé sur tous les sites : active, installe ou coupe Dark Reader. */
    fun modeSombreForce(runtime: GeckoRuntime, oui: Boolean, onPopup: OuvrirPopup) {
        val e = liste.firstOrNull { it.id == ID_DARKREADER }
        when {
            e != null -> activer(runtime, e, oui, onPopup)
            oui -> installerAuto(runtime, ID_DARKREADER, URL_DARKREADER, "Dark Reader", onPopup)
        }
    }

    fun installerDepuisUrl(runtime: GeckoRuntime, url: String, onPopup: OuvrirPopup) {
        runtime.webExtensionController.install(url, WebExtensionController.INSTALLATION_METHOD_MANAGER).accept(
            { e -> if (e != null) message.value = "${e.metaData.name ?: "Extension"} est installée."; rafraichir(runtime, onPopup) },
            { message.value = "Installation annulée ou impossible." }
        )
    }

    fun repondre(accepte: Boolean, privee: Boolean) {
        val d = demande.value ?: return
        demande.value = null
        d.resultat.complete(WebExtension.PermissionPromptResponse(accepte, privee, false))
    }

    fun rafraichir(
        runtime: GeckoRuntime,
        onPopup: OuvrirPopup,
        ensuite: (List<WebExtension>) -> Unit = {}
    ) {
        runtime.webExtensionController.list().accept({ l ->
            val extensions = l ?: emptyList()
            liste.clear()
            liste.addAll(extensions.filter { !it.isBuiltIn }.sortedBy { (it.metaData.name ?: it.id).lowercase() })
            extensions.forEach { e ->
                e.setActionDelegate(object : WebExtension.ActionDelegate {
                    override fun onBrowserAction(extension: WebExtension, session: GeckoSession?, action: WebExtension.Action) {
                        actions[extension.id] = action
                    }
                    override fun onTogglePopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
                        onPopup(extension, action)
                    override fun onOpenPopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
                        onPopup(extension, action)
                })
            }
            ensuite(extensions)
        }, { ensuite(emptyList()) })
    }

    fun activer(runtime: GeckoRuntime, e: WebExtension, actif: Boolean, onPopup: OuvrirPopup) {
        val c = runtime.webExtensionController
        val r = if (actif) c.enable(e, WebExtensionController.EnableSource.USER) else c.disable(e, WebExtensionController.EnableSource.USER)
        r.accept({ rafraichir(runtime, onPopup) }, { rafraichir(runtime, onPopup) })
    }

    fun autoriserPrive(runtime: GeckoRuntime, e: WebExtension, oui: Boolean, onPopup: OuvrirPopup) {
        runtime.webExtensionController.setAllowedInPrivateBrowsing(e, oui).accept({ rafraichir(runtime, onPopup) }, { })
    }

    fun desinstaller(runtime: GeckoRuntime, e: WebExtension, onPopup: OuvrirPopup) {
        runtime.webExtensionController.uninstall(e).accept({ rafraichir(runtime, onPopup) }, { rafraichir(runtime, onPopup) })
    }

    /** Adresse d'un fichier d'extension Firefox à installer (lien « Ajouter » d'addons.mozilla.org). */
    fun estFichierExtension(url: String): Boolean {
        val u = url.substringBefore('?').lowercase()
        return u.endsWith(".xpi") && (url.startsWith("https://addons.mozilla.org/") || url.startsWith("https://addons.cdn.mozilla.net/"))
    }
}
