package com.thousandlabs.uranus.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Https
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.BuildConfig
import com.thousandlabs.uranus.donnees.MoteurRecherche
import com.thousandlabs.uranus.donnees.ResolveurDns
import com.thousandlabs.uranus.donnees.Theme
import com.thousandlabs.uranus.moteur.Moteur
import com.thousandlabs.uranus.moteur.Navigateur

@Composable
fun EcranReglages(onRetour: () -> Unit, aller: (Ecran) -> Unit, onOuvrir: (String) -> Unit, onCode: () -> Unit) {
    val r = Navigateur.reglages
    val context = LocalContext.current
    var choixMoteur by remember { mutableStateOf(false) }
    var choixTheme by remember { mutableStateOf(false) }
    var effacer by remember { mutableStateOf(false) }
    fun appliquer() = Moteur.appliquer(r)

    EcranSecondaire("Réglages", onRetour) { marges ->
        Column(Modifier.padding(marges).fillMaxSize().verticalScroll(rememberScrollState())) {
            TitreSection("Recherche")
            LigneAction(Icons.Outlined.Search, "Moteur de recherche", r.moteur.nom) { choixMoteur = true }
            LigneInterrupteur(Icons.Outlined.Tune, "Suggestions de recherche", "Propositions pendant la saisie (jamais en onglet privé)", r.suggestions) { r.suggestions = it }

            TitreSection("Protection")
            LigneAction(Icons.Outlined.Shield, "Protection et vie privée", "Bloqueur, pisteurs, DNS chiffré, empreinte") { aller(Ecran.PROTECTION) }

            TitreSection("Confidentialité")
            LigneInterrupteur(Icons.Outlined.History, "Garder l'historique", null, r.garderHistorique) { r.garderHistorique = it }
            LigneInterrupteur(Icons.Outlined.AutoDelete, "Tout effacer en quittant", "Historique, cookies et cache effacés à la fermeture d'Uranus", r.effacerALaSortie) { r.effacerALaSortie = it }
            LigneAction(Icons.Outlined.DeleteSweep, "Effacer les données de navigation", null) { effacer = true }
            LigneInterrupteur(Icons.Outlined.Lock, "Verrouiller Uranus", "Code ou empreinte à l'ouverture", r.verrouillage) {
                if (it && r.codeVerrou.isEmpty()) onCode() else r.verrouillage = it
            }
            LigneInterrupteur(Icons.Outlined.VisibilityOff, "Verrouiller les onglets privés", "Code ou empreinte pour les afficher", r.verrouOngletsPrives) {
                if (it && r.codeVerrou.isEmpty()) onCode() else r.verrouOngletsPrives = it
            }
            LigneInterrupteur(Icons.Outlined.PrivacyTip, "Bloquer les captures d'écran en privé", "Les onglets privés n'apparaissent pas non plus dans les applications récentes", r.bloquerCapturesPrive) { r.bloquerCapturesPrive = it }
            if (r.codeVerrou.isNotEmpty()) LigneAction(Icons.Outlined.Lock, "Changer le code", null) { onCode() }

            TitreSection("Apparence et confort")
            LigneAction(Icons.Outlined.Palette, "Thème", r.theme.nom) { choixTheme = true }
            LigneAction(Icons.Outlined.Apps, "Icône de l'application",
                if (com.thousandlabs.uranus.IconeDuMoment.fixe < 0) "Selon l'heure, plage par plage" else "Toujours : " + com.thousandlabs.uranus.IconeDuMoment.voulue().nom) { aller(Ecran.ICONE) }
            LigneInterrupteur(Icons.Outlined.DarkMode, "Mode sombre sur tous les sites", "Assombrit aussi les sites qui n'ont pas de version sombre (Dark Reader)", r.pagesSombres) {
                r.pagesSombres = it
                com.thousandlabs.uranus.moteur.Extensions.modeSombreForce(Navigateur.runtime, it, Navigateur::ouvrirPopup)
            }
            LigneInterrupteur(Icons.Outlined.VerticalAlignBottom, "Barre d'adresse en bas", "Plus facile à atteindre d'une main", r.barreEnBas) { r.barreEnBas = it }
            LigneInterrupteur(Icons.Outlined.UnfoldLess, "Masquer la barre en faisant défiler", null, r.masquerBarreAuDefilement) { r.masquerBarreAuDefilement = it }
            LigneInterrupteur(Icons.Outlined.Refresh, "Tirer vers le bas pour recharger", "En haut de la page", r.tirerPourRecharger) { r.tirerPourRecharger = it }
            LigneInterrupteur(Icons.Outlined.SwipeLeft, "Glisser sur la barre pour changer d'onglet", "Vers la gauche : onglet suivant, vers la droite : précédent", r.gestesBarre) { r.gestesBarre = it }
            LigneInterrupteur(Icons.Outlined.MusicNote, "Lecture en arrière-plan", "Les vidéos et la musique continuent écran éteint ou dans une autre application", r.lectureArrierePlan) { r.lectureArrierePlan = it }
            LigneInterrupteur(Icons.Outlined.ZoomIn, "Zoom sur tous les sites", "Même ceux qui l'interdisent", r.zoomForce) { r.zoomForce = it; appliquer() }
            var taille by remember { mutableFloatStateOf(r.tailleTexte.toFloat()) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                androidx.compose.material3.Icon(Icons.Outlined.FormatSize, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Taille du texte : ${taille.toInt()} %")
                    Slider(value = taille, onValueChange = { taille = it }, valueRange = 70f..200f, steps = 12,
                        onValueChangeFinished = { r.tailleTexte = taille.toInt(); appliquer() })
                }
            }
            LigneInterrupteur(Icons.Outlined.Restore, "Rouvrir les onglets au démarrage", "Les onglets privés ne sont jamais conservés", r.restaurerOnglets) { r.restaurerOnglets = it }

            TitreSection("Avancé")
            LigneInterrupteur(Icons.Outlined.Code, "JavaScript", "Le désactiver casse la plupart des sites", r.javascript) { r.javascript = it; appliquer() }
            LigneAction(Icons.Outlined.Code, "Configuration avancée (about:config)", "Pour les utilisateurs avertis") {
                onOuvrir("about:config")
            }

            TitreSection("À propos")
            LigneInterrupteur(Icons.Outlined.SystemUpdate, "Vérifier les mises à jour", "Une fois par jour, sur le dépôt officiel", r.verifierMisesAJour) { r.verifierMisesAJour = it }
            LigneAction(Icons.Outlined.SystemUpdate, "Mises à jour", "Version ${BuildConfig.VERSION_NAME}") { aller(Ecran.MISES_A_JOUR) }
            LigneAction(Icons.Outlined.NewReleases, "Nouveautés", null) { aller(Ecran.NOUVEAUTES) }
            LigneAction(Icons.AutoMirrored.Outlined.HelpOutline, "Guide d'Uranus", null) { aller(Ecran.GUIDE) }
            LigneAction(Icons.Outlined.Info, "Code source", URL_DEPOT) { onOuvrir(URL_DEPOT) }
            Text(
                "Uranus ${BuildConfig.VERSION_NAME} · Thousand Labs Games\nMoteur Gecko (Firefox). Aucune publicité, aucune télémétrie, aucune donnée envoyée à Thousand Labs.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }

    if (choixMoteur) {
        AlertDialog(
            onDismissRequest = { choixMoteur = false },
            title = { Text("Moteur de recherche") },
            text = {
                Column {
                    MoteurRecherche.entries.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { r.moteur = m; choixMoteur = false }.padding(vertical = 6.dp)) {
                            RadioButton(selected = r.moteur == m, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(m.nom)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choixMoteur = false }) { Text("Fermer") } }
        )
    }
    if (choixTheme) {
        AlertDialog(
            onDismissRequest = { choixTheme = false },
            title = { Text("Thème") },
            text = {
                Column {
                    Theme.entries.forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { r.theme = t; appliquer(); choixTheme = false }.padding(vertical = 6.dp)) {
                            RadioButton(selected = r.theme == t, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(t.nom)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choixTheme = false }) { Text("Fermer") } }
        )
    }
    if (effacer) {
        var historique by remember { mutableStateOf(true) }
        var cookies by remember { mutableStateOf(true) }
        var cache by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { effacer = false },
            title = { Text("Effacer les données") },
            text = {
                Column {
                    Case("Historique", historique) { historique = it }
                    Case("Cookies et données des sites (déconnexion des comptes)", cookies) { cookies = it }
                    Case("Images et fichiers en cache", cache) { cache = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Navigateur.effacerDonnees(historique, cookies, cache) { Navigateur.annonce = "Données effacées" }
                    effacer = false
                }) { Text("Effacer") }
            },
            dismissButton = { TextButton(onClick = { effacer = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun Case(texte: String, valeur: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onChange(!valeur) }) {
        Checkbox(checked = valeur, onCheckedChange = onChange)
        Text(texte)
    }
}

@Composable
fun EcranProtection(onRetour: () -> Unit, onUblock: () -> Unit) {
    val r = Navigateur.reglages
    var choixDns by remember { mutableStateOf(false) }
    var confirmerTor by remember { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current
    fun appliquer() = Moteur.appliquer(r)
    EcranSecondaire("Protection", onRetour) { marges ->
        Column(Modifier.padding(marges).fillMaxSize().verticalScroll(rememberScrollState())) {
            CarteInfo(
                Icons.Outlined.GppGood,
                "%,d".format(r.pisteursBloques).replace(',', ' ') + " pisteurs bloqués depuis l'installation. Uranus cumule quatre couches : uBlock Origin, la protection stricte de Firefox, un DNS chiffré et la résistance à l'empreinte numérique.",
                modifier = Modifier.padding(16.dp)
            )
            TitreSection("Blocage")
            LigneInterrupteur(Icons.Outlined.AdsClick, "Bloqueur de publicités (uBlock Origin)", "Le meilleur bloqueur existant, avec ses listes de filtres mises à jour automatiquement", r.bloqueur) {
                r.bloqueur = it
                val e = com.thousandlabs.uranus.moteur.Extensions.liste.firstOrNull { x -> x.id == com.thousandlabs.uranus.moteur.Extensions.ID_UBLOCK }
                if (e != null) com.thousandlabs.uranus.moteur.Extensions.activer(Navigateur.runtime, e, it, Navigateur::ouvrirPopup)
                else if (it) com.thousandlabs.uranus.moteur.Extensions.installerUblock(Navigateur.runtime, Navigateur::ouvrirPopup)
            }
            LigneAction(Icons.Outlined.Tune, "Réglages de uBlock Origin", "Listes de filtres, règles personnalisées") { onUblock() }
            LigneInterrupteur(Icons.Outlined.Shield, "Protection stricte contre le pistage", "Pisteurs, réseaux sociaux, mineurs, empreinte : tout bloqué", r.protectionStricte) { r.protectionStricte = it; appliquer() }
            LigneInterrupteur(Icons.Outlined.Cookie, "Refuser les bannières de cookies", "Clique « Refuser » pour vous quand le site le permet (au prochain démarrage)", r.refusCookies) { r.refusCookies = it }
            LigneInterrupteur(Icons.Outlined.Fingerprint, "Résistance à l'empreinte numérique", "Empêche les sites de vous reconnaître sans cookies", r.antiEmpreinte) { r.antiEmpreinte = it; appliquer() }
            LigneInterrupteur(Icons.Outlined.PrivacyTip, "Global Privacy Control", "Signale aux sites que vous refusez la vente de vos données", r.gpc) { r.gpc = it; appliquer() }

            TitreSection("Connexion")
            LigneInterrupteur(
                Icons.Outlined.Hub, "Mode Tor",
                "Tous les onglets passent par le réseau Tor : adresse IP et position masquées, sites bloqués accessibles. Navigation plus lente. Uranus redémarre.",
                r.modeTor
            ) { confirmerTor = it }
            if (!r.modeTor) LigneAction(Icons.Outlined.Dns, "DNS chiffré", r.dns.nom) { choixDns = true }
            LigneInterrupteur(Icons.Outlined.Https, "HTTPS uniquement", "Toujours une connexion chiffrée ; avertit si le site n'en a pas", r.httpsSeulement) { r.httpsSeulement = it; appliquer() }
            LigneInterrupteur(Icons.Outlined.GppGood, "Navigation sûre", "Bloque les sites d'hameçonnage et les logiciels malveillants connus", r.navigationSure) { r.navigationSure = it; appliquer() }
            Spacer(Modifier.padding(12.dp))
        }
    }
    confirmerTor?.let { activer ->
        AlertDialog(
            onDismissRequest = { confirmerTor = null },
            title = { Text(if (activer) "Activer le mode Tor ?" else "Couper le mode Tor ?") },
            text = {
                Text(
                    if (activer) "Uranus va redémarrer et faire passer toute la navigation par le réseau Tor. Les sites verront une adresse IP d'un autre pays et certains (banques, Google) peuvent demander des vérifications supplémentaires. Vos onglets sont conservés."
                    else "Uranus va redémarrer et reprendre une connexion directe, avec le DNS chiffré."
                )
            },
            confirmButton = {
                TextButton(onClick = { r.modeTor = activer; confirmerTor = null; Navigateur.redemarrer(context) }) { Text("Redémarrer") }
            },
            dismissButton = { TextButton(onClick = { confirmerTor = null }) { Text("Annuler") } }
        )
    }
    if (choixDns) {
        AlertDialog(
            onDismissRequest = { choixDns = false },
            title = { Text("DNS chiffré") },
            text = {
                Column {
                    ResolveurDns.entries.forEach { d ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { r.dns = d; appliquer(); choixDns = false }.padding(vertical = 6.dp)) {
                            RadioButton(selected = r.dns == d, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(d.nom)
                                Text(d.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choixDns = false }) { Text("Fermer") } }
        )
    }
}
