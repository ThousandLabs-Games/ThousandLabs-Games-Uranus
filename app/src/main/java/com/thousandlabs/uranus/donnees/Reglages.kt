package com.thousandlabs.uranus.donnees

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Moteurs de recherche proposés. DuckDuckGo par défaut. */
enum class MoteurRecherche(val nom: String, val modele: String, val suggestions: String?) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com/ac/?type=list&q=%s"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s", null),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?query=%s", null),
    QWANT("Qwant", "https://www.qwant.com/?q=%s", null),
    MOJEEK("Mojeek", "https://www.mojeek.com/search?q=%s", null),
    GOOGLE("Google", "https://www.google.com/search?q=%s", null);
}

/** Résolveurs DNS chiffrés (DNS over HTTPS) intégrés au navigateur. */
enum class ResolveurDns(val nom: String, val detail: String, val uri: String?) {
    MULLVAD_BLOCAGE("Mullvad (blocage des pubs)", "Sans compte, sans journal, filtre pubs et pisteurs", "https://adblock.dns.mullvad.net/dns-query"),
    QUAD9("Quad9", "Fondation suisse, bloque les sites malveillants", "https://dns.quad9.net/dns-query"),
    MULLVAD("Mullvad", "Sans filtrage", "https://dns.mullvad.net/dns-query"),
    ADGUARD("AdGuard DNS", "Blocage des pubs", "https://dns.adguard-dns.com/dns-query"),
    CLOUDFLARE("Cloudflare", "Rapide, sans filtrage", "https://cloudflare-dns.com/dns-query"),
    SYSTEME("Celui du téléphone", "Utilise le DNS privé d'Android", null);
}

enum class Theme(val nom: String) { SYSTEME("Comme le téléphone"), SOMBRE("Sombre"), CLAIR("Clair") }

/**
 * Réglages d'Uranus. Les clés de stockage ne doivent jamais être renommées.
 * Chaque valeur est un état observable par l'interface.
 */
class Reglages(context: Context) {
    private val p: SharedPreferences = context.getSharedPreferences("uranus_reglages", Context.MODE_PRIVATE)

    private fun b(cle: String, defaut: Boolean) = mutableStateOf(p.getBoolean(cle, defaut))
    private fun s(cle: String, defaut: String) = mutableStateOf(p.getString(cle, defaut) ?: defaut)
    private fun put(cle: String, v: Any) {
        p.edit().apply {
            when (v) {
                is Boolean -> putBoolean(cle, v)
                is String -> putString(cle, v)
                is Int -> putInt(cle, v)
                is Long -> putLong(cle, v)
            }
        }.apply()
    }

    // Recherche
    private val _moteur = s("moteur", MoteurRecherche.DUCKDUCKGO.name)
    var moteur: MoteurRecherche
        get() = runCatching { MoteurRecherche.valueOf(_moteur.value) }.getOrDefault(MoteurRecherche.DUCKDUCKGO)
        set(v) { _moteur.value = v.name; put("moteur", v.name) }

    private val _suggestions = b("suggestions", true)
    var suggestions: Boolean get() = _suggestions.value; set(v) { _suggestions.value = v; put("suggestions", v) }

    // Protection
    private val _bloqueur = b("bloqueur", true)
    /** uBlock Origin intégré. */
    var bloqueur: Boolean get() = _bloqueur.value; set(v) { _bloqueur.value = v; put("bloqueur", v) }

    private val _strict = b("protection_stricte", true)
    var protectionStricte: Boolean get() = _strict.value; set(v) { _strict.value = v; put("protection_stricte", v) }

    private val _empreinte = b("anti_empreinte", true)
    var antiEmpreinte: Boolean get() = _empreinte.value; set(v) { _empreinte.value = v; put("anti_empreinte", v) }

    private val _https = b("https_seul", true)
    var httpsSeulement: Boolean get() = _https.value; set(v) { _https.value = v; put("https_seul", v) }

    private val _gpc = b("gpc", true)
    var gpc: Boolean get() = _gpc.value; set(v) { _gpc.value = v; put("gpc", v) }

    private val _dns = s("dns", ResolveurDns.MULLVAD_BLOCAGE.name)
    var dns: ResolveurDns
        get() = runCatching { ResolveurDns.valueOf(_dns.value) }.getOrDefault(ResolveurDns.MULLVAD_BLOCAGE)
        set(v) { _dns.value = v.name; put("dns", v.name) }

    private val _tor = b("mode_tor", com.thousandlabs.uranus.BuildConfig.ESSAI_TOR)
    /** Tout le trafic passe par le réseau Tor (pris en compte au redémarrage). */
    var modeTor: Boolean get() = _tor.value; set(v) { _tor.value = v; put("mode_tor", v) }

    private val _navSure = b("navigation_sure", true)
    var navigationSure: Boolean get() = _navSure.value; set(v) { _navSure.value = v; put("navigation_sure", v) }

    private val _bannieres = b("bannieres_cookies", true)
    var refusCookies: Boolean get() = _bannieres.value; set(v) { _bannieres.value = v; put("bannieres_cookies", v) }

    private val _javascript = b("javascript", true)
    var javascript: Boolean get() = _javascript.value; set(v) { _javascript.value = v; put("javascript", v) }

    // Confidentialité
    private val _effacerSortie = b("effacer_sortie", false)
    var effacerALaSortie: Boolean get() = _effacerSortie.value; set(v) { _effacerSortie.value = v; put("effacer_sortie", v) }

    private val _historique = b("historique", true)
    var garderHistorique: Boolean get() = _historique.value; set(v) { _historique.value = v; put("historique", v) }

    private val _verrou = b("verrou", false)
    var verrouillage: Boolean get() = _verrou.value; set(v) { _verrou.value = v; put("verrou", v) }

    private val _verrouPrive = b("verrou_prive", true)
    var verrouOngletsPrives: Boolean get() = _verrouPrive.value; set(v) { _verrouPrive.value = v; put("verrou_prive", v) }

    private val _captures = b("bloquer_captures", true)
    var bloquerCapturesPrive: Boolean get() = _captures.value; set(v) { _captures.value = v; put("bloquer_captures", v) }

    // Apparence et confort
    private val _theme = s("theme", Theme.SOMBRE.name)
    var theme: Theme
        get() = runCatching { Theme.valueOf(_theme.value) }.getOrDefault(Theme.SOMBRE)
        set(v) { _theme.value = v.name; put("theme", v.name) }

    /** Palettes choisies pour le mode sombre et le mode clair (nom de la palette). */
    private val _paletteSombre = s("palette_sombre", "Uranus")
    var paletteSombre: String get() = _paletteSombre.value; set(v) { _paletteSombre.value = v; put("palette_sombre", v) }
    private val _paletteClaire = s("palette_claire", "Uranus clair")
    var paletteClaire: String get() = _paletteClaire.value; set(v) { _paletteClaire.value = v; put("palette_claire", v) }

    /** Barre d'outils en bas de l'écran (précédent, accueil, nouvel onglet, onglets, menu), comme sur Brave. */
    private val _barreOutils = b("barre_outils", true)
    var barreOutils: Boolean get() = _barreOutils.value; set(v) { _barreOutils.value = v; put("barre_outils", v) }

    private val _pagesSombres = b("pages_sombres", false)
    var pagesSombres: Boolean get() = _pagesSombres.value; set(v) { _pagesSombres.value = v; put("pages_sombres", v) }

    private val _barreBas = b("barre_bas", true)
    var barreEnBas: Boolean get() = _barreBas.value; set(v) { _barreBas.value = v; put("barre_bas", v) }

    private val _masquerBarre = b("masquer_barre", true)
    var masquerBarreAuDefilement: Boolean get() = _masquerBarre.value; set(v) { _masquerBarre.value = v; put("masquer_barre", v) }

    private val _tirer = b("tirer_recharger", true)
    var tirerPourRecharger: Boolean get() = _tirer.value; set(v) { _tirer.value = v; put("tirer_recharger", v) }

    private val _gestes = b("gestes_barre", true)
    /** Glisser sur la barre d'adresse pour passer d'un onglet à l'autre. */
    var gestesBarre: Boolean get() = _gestes.value; set(v) { _gestes.value = v; put("gestes_barre", v) }

    private val _arrierePlan = b("lecture_arriere_plan", true)
    var lectureArrierePlan: Boolean get() = _arrierePlan.value; set(v) { _arrierePlan.value = v; put("lecture_arriere_plan", v) }

    private val _zoom = b("zoom_force", true)
    var zoomForce: Boolean get() = _zoom.value; set(v) { _zoom.value = v; put("zoom_force", v) }

    private val _taille = mutableStateOf(p.getInt("taille_texte", 100))
    var tailleTexte: Int get() = _taille.value; set(v) { _taille.value = v; put("taille_texte", v) }

    private val _restaurer = b("restaurer_onglets", true)
    var restaurerOnglets: Boolean get() = _restaurer.value; set(v) { _restaurer.value = v; put("restaurer_onglets", v) }

    private val _majAuto = b("maj_auto", true)
    var verifierMisesAJour: Boolean get() = _majAuto.value; set(v) { _majAuto.value = v; put("maj_auto", v) }

    // Données internes (non affichées)
    var premierLancementFait: Boolean
        get() = p.getBoolean("premier_lancement", false)
        set(v) = put("premier_lancement", v)

    var derniereMajExtensions: Long
        get() = p.getLong("maj_extensions", 0L)
        set(v) = put("maj_extensions", v)

    var derniereVerificationMaj: Long
        get() = p.getLong("verif_maj", 0L)
        set(v) = put("verif_maj", v)

    var versionVue: String
        get() = p.getString("version_vue", "") ?: ""
        set(v) = put("version_vue", v)

    var codeVerrou: String
        get() = p.getString("code_verrou", "") ?: ""
        set(v) = put("code_verrou", v)

    /** Essais de code ratés, et verrouillage temporaire (conservés même si l'appli est relancée). */
    var essaisCode: Int
        get() = p.getInt("essais_code", 0)
        set(v) = put("essais_code", v)

    var bloqueJusqua: Long
        get() = p.getLong("bloque_jusqua", 0L)
        set(v) = put("bloque_jusqua", v)

    var pisteursBloques: Long
        get() = p.getLong("total_bloques", 0L)
        set(v) = put("total_bloques", v)

    fun urlRecherche(texte: String): String =
        moteur.modele.replace("%s", android.net.Uri.encode(texte))
}
