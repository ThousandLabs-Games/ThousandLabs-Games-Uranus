package com.thousandlabs.uranus.moteur

import android.content.Context
import com.thousandlabs.uranus.donnees.Reglages
import com.thousandlabs.uranus.donnees.ResolveurDns
import com.thousandlabs.uranus.donnees.Theme
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import java.io.File

/**
 * Moteur Gecko (celui de Firefox) configuré pour la vie privée.
 * Les réglages qui n'ont pas d'équivalent dans l'interface Java de GeckoView
 * sont passés par un fichier de préférences écrit avant le démarrage.
 */
object Moteur {

    @Volatile private var instance: GeckoRuntime? = null

    fun runtime(context: Context, reglages: Reglages): GeckoRuntime {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            val config = ecrirePreferences(context.applicationContext, reglages)
            val r = GeckoRuntime.create(
                context.applicationContext,
                GeckoRuntimeSettings.Builder()
                    .configFilePath(config.absolutePath)
                    .contentBlocking(protection(reglages))
                    .globalPrivacyControlEnabled(reglages.gpc)
                    .javaScriptEnabled(reglages.javascript)
                    .allowInsecureConnections(if (reglages.httpsSeulement) GeckoRuntimeSettings.HTTPS_ONLY else GeckoRuntimeSettings.ALLOW_ALL)
                    .preferredColorScheme(couleurs(reglages))
                    .forceUserScalableEnabled(reglages.zoomForce)
                    .fontSizeFactor(reglages.tailleTexte / 100f)
                    .loginAutofillEnabled(true)
                    .extensionsWebAPIEnabled(true)
                    .aboutConfigEnabled(true)
                    .remoteDebuggingEnabled(false)
                    .consoleOutput(false)
                    .webManifest(true)
                    .locales(arrayOf("fr-FR", "fr", "en-US", "en"))
                    .build()
            )
            appliquerDns(r, reglages)
            appliquerEmpreinte(r, reglages)
            instance = r
            return r
        }
    }

    fun actuel(): GeckoRuntime? = instance

    fun couleurs(reglages: Reglages): Int = when (reglages.theme) {
        Theme.SOMBRE -> GeckoRuntimeSettings.COLOR_SCHEME_DARK
        Theme.CLAIR -> GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
        Theme.SYSTEME -> GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM
    }

    private fun protection(r: Reglages): ContentBlocking.Settings =
        ContentBlocking.Settings.Builder()
            .antiTracking(if (r.protectionStricte) ContentBlocking.AntiTracking.STRICT else ContentBlocking.AntiTracking.DEFAULT)
            .enhancedTrackingProtectionLevel(if (r.protectionStricte) ContentBlocking.EtpLevel.STRICT else ContentBlocking.EtpLevel.DEFAULT)
            .strictSocialTrackingProtection(r.protectionStricte)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .safeBrowsing(if (r.navigationSure) ContentBlocking.SafeBrowsing.DEFAULT else ContentBlocking.SafeBrowsing.NONE)
            .queryParameterStrippingEnabled(true)
            .queryParameterStrippingPrivateBrowsingEnabled(true)
            .emailTrackerBlockingPrivateMode(true)
            .bounceTrackingProtectionMode(ContentBlocking.BounceTrackingProtectionMode.BOUNCE_TRACKING_PROTECTION_MODE_ENABLED)
            .build()

    /** Applique à chaud les réglages modifiés dans l'écran Réglages. */
    fun appliquer(reglages: Reglages) {
        val r = instance ?: return
        val s = r.settings
        s.setGlobalPrivacyControl(reglages.gpc)
        s.setJavaScriptEnabled(reglages.javascript)
        s.setAllowInsecureConnections(if (reglages.httpsSeulement) GeckoRuntimeSettings.HTTPS_ONLY else GeckoRuntimeSettings.ALLOW_ALL)
        s.setPreferredColorScheme(couleurs(reglages))
        s.setForceUserScalableEnabled(reglages.zoomForce)
        s.setFontSizeFactor(reglages.tailleTexte / 100f)
        val cb = s.contentBlocking
        cb.setAntiTracking(if (reglages.protectionStricte) ContentBlocking.AntiTracking.STRICT else ContentBlocking.AntiTracking.DEFAULT)
        cb.setEnhancedTrackingProtectionLevel(if (reglages.protectionStricte) ContentBlocking.EtpLevel.STRICT else ContentBlocking.EtpLevel.DEFAULT)
        cb.setStrictSocialTrackingProtection(reglages.protectionStricte)
        cb.setSafeBrowsing(if (reglages.navigationSure) ContentBlocking.SafeBrowsing.DEFAULT else ContentBlocking.SafeBrowsing.NONE)
        appliquerDns(r, reglages)
        appliquerEmpreinte(r, reglages)
    }

    private fun appliquerDns(r: GeckoRuntime, reglages: Reglages) {
        val s = r.settings
        val dns = reglages.dns
        if (reglages.modeTor) {
            // En mode Tor, les noms de domaine sont résolus par le réseau Tor lui-même.
            s.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_DISABLED)
        } else if (dns == ResolveurDns.SYSTEME || dns.uri == null) {
            s.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF)
        } else {
            s.setTrustedRecursiveResolverUri(dns.uri)
            // DNS chiffré en priorité ; le DNS du téléphone ne sert qu'en secours si le service chiffré
            // est injoignable, pour ne jamais se retrouver sans connexion.
            s.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_FIRST)
        }
    }

    private fun appliquerEmpreinte(r: GeckoRuntime, reglages: Reglages) {
        val s = r.settings
        s.setFingerprintingProtection(reglages.antiEmpreinte)
        s.setFingerprintingProtectionPrivateBrowsing(true)
        s.setBaselineFingerprintingProtection(true)
    }

    /**
     * Préférences Gecko avancées (durcissement inspiré d'arkenfox, LibreWolf et Mullvad Browser),
     * choisies pour ne pas casser les sites courants.
     */
    private fun ecrirePreferences(context: Context, reglages: Reglages): File {
        val prefs = linkedMapOf<String, Any>(
            // Aucune télémétrie, aucune étude, aucun rapport
            "toolkit.telemetry.enabled" to false,
            "toolkit.telemetry.unified" to false,
            "toolkit.telemetry.archive.enabled" to false,
            "datareporting.healthreport.uploadEnabled" to false,
            "datareporting.policy.dataSubmissionEnabled" to false,
            "app.shield.optoutstudies.enabled" to false,
            "app.normandy.enabled" to false,
            "browser.crashReports.unsubmittedCheck.autoSubmit2" to false,
            "breakpad.reportURL" to "",
            "browser.ping-centre.telemetry" to false,
            "dom.private-attribution.submission.enabled" to false,
            // Réseau : pas de préchargement vers des sites non visités
            "network.prefetch-next" to false,
            "network.dns.disablePrefetch" to true,
            "network.dns.disablePrefetchFromHTTPS" to true,
            "network.predictor.enabled" to false,
            "network.predictor.enable-prefetch" to false,
            "network.http.speculative-parallel-limit" to 0,
            "browser.places.speculativeConnect.enabled" to false,
            "browser.urlbar.speculativeConnect.enabled" to false,
            "network.connectivity-service.enabled" to false,
            "network.captive-portal-service.enabled" to false,
            // Référents : on n'envoie que l'origine aux autres sites
            "network.http.referer.XOriginTrimmingPolicy" to 2,
            // WebRTC : ne révèle pas l'adresse IP locale
            "media.peerconnection.ice.default_address_only" to true,
            "media.peerconnection.ice.no_host" to true,
            "media.peerconnection.ice.proxy_only_if_behind_proxy" to true,
            // Pisteurs et balises
            "beacon.enabled" to false,
            "browser.send_pings" to false,
            "dom.battery.enabled" to false,
            "device.sensors.enabled" to false,
            "dom.gamepad.enabled" to false,
            "dom.vr.enabled" to false,
            "privacy.partition.network_state.ocsp_cache" to true,
            "privacy.query_stripping.enabled" to true,
            "privacy.query_stripping.enabled.pbmode" to true,
            "privacy.globalprivacycontrol.enabled" to reglages.gpc,
            "privacy.donottrackheader.enabled" to false,
            "privacy.userContext.enabled" to true,
            "privacy.bounceTrackingProtection.mode" to 1,
            "privacy.fingerprintingProtection" to reglages.antiEmpreinte,
            "privacy.fingerprintingProtection.pbmode" to true,
            // Bannières de cookies : refus automatique quand c'est possible
            "cookiebanners.service.mode" to if (reglages.refusCookies) 1 else 0,
            "cookiebanners.service.mode.privateBrowsing" to if (reglages.refusCookies) 1 else 0,
            "cookiebanners.cookieInjector.enabled" to reglages.refusCookies,
            // Sécurité TLS
            "security.ssl.require_safe_negotiation" to true,
            "security.tls.enable_0rtt_data" to false,
            "security.OCSP.require" to false,
            "security.cert_pinning.enforcement_level" to 2,
            "security.remote_settings.crlite_filters.enabled" to true,
            "security.pki.crlite_mode" to 2,
            "security.mixed_content.block_display_content" to true,
            "dom.security.https_only_mode" to reglages.httpsSeulement,
            "dom.security.https_only_mode_send_http_background_request" to false,
            "network.IDN_show_punycode" to true,
            // Formulaires et presse-papiers
            "dom.event.clipboardevents.enabled" to true,
            "signon.formlessCapture.enabled" to false,
            "network.auth.subresource-http-auth-allow" to 1,
            // Polices : limite l'empreinte par les polices installées
            "layout.css.font-visibility.private" to 1,
            "layout.css.font-visibility.standard" to 1,
            "layout.css.font-visibility.trackingprotection" to 1,
            // Divers
            "extensions.getAddons.showPane" to false,
            "extensions.htmlaboutaddons.recommendations.enabled" to false,
            "browser.contentblocking.report.lockwise.enabled" to false,
            "media.autoplay.default" to 5,
            "media.autoplay.blocking_policy" to 2,
            "general.smoothScroll" to true,
            "ui.prefersReducedMotion" to 0
        )
        if (reglages.modeTor) {
            // Mode Tor : tout passe par le proxy local de Tor, sans aucune connexion directe de secours.
            prefs["network.proxy.type"] = 1
            prefs["network.proxy.socks"] = "127.0.0.1"
            prefs["network.proxy.socks_port"] = Tor.PORT
            prefs["network.proxy.socks_version"] = 5
            prefs["network.proxy.socks_remote_dns"] = true
            prefs["network.proxy.failover_direct"] = false
            prefs["network.proxy.allow_bypass"] = false
            prefs["network.trr.mode"] = 5
            prefs["media.peerconnection.enabled"] = false
            prefs["network.dns.disabled"] = true
        }
        val texte = buildString {
            append("prefs:\n")
            for ((cle, valeur) in prefs) {
                val v = when (valeur) {
                    is String -> "\"" + valeur.replace("\"", "\\\"") + "\""
                    else -> valeur.toString()
                }
                append("  ").append(cle).append(": ").append(v).append('\n')
            }
        }
        val f = File(context.filesDir, "uranus-gecko.yaml")
        f.writeText(texte)
        return f
    }
}
