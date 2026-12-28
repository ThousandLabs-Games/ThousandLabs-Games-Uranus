package com.thousandlabs.uranus.ui

import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoEncryption
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.thousandlabs.uranus.donnees.Visite
import com.thousandlabs.uranus.moteur.Extensions
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Onglet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoView

/** Logo d'Uranus (l'icône du moment), sur son fond. */
@Composable
fun LogoUranus(taille: Int = 72) {
    val icone = remember { com.thousandlabs.uranus.IconeDuMoment.voulue() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(taille.dp).clip(RoundedCornerShape((taille * 0.26).dp))
    ) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(com.thousandlabs.uranus.R.drawable.ic_fond), null,
            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop
        )
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(icone.dessin), null,
            modifier = Modifier.size((taille * 1.25).dp)
        )
    }
}

/** Page d'accueil des nouveaux onglets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Accueil(aller: (Ecran) -> Unit, onRecherche: () -> Unit) {
    val o = Navigateur.courant ?: return
    var frequents by remember { mutableStateOf<List<Visite>>(emptyList()) }
    var favoris by remember { mutableStateOf<List<com.thousandlabs.uranus.donnees.Favori>>(emptyList()) }
    LaunchedEffect(o.id) {
        frequents = withContext(Dispatchers.IO) { Navigateur.base.sitesFrequents(8) }
        favoris = withContext(Dispatchers.IO) { Navigateur.base.favoris().take(8) }
    }
    val fondAccueil = if (o.prive) Brush.verticalGradient(listOf(Color(0xFF241552), Color(0xFF120B2E)))
        else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    Surface(
        color = Color.Transparent, contentColor = if (o.prive) Color.White else MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize().background(if (o.prive) Color(0xFF120B2E) else MaterialTheme.colorScheme.background).background(fondAccueil)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(48.dp))
            LogoUranus(84)
            Spacer(Modifier.height(10.dp))
            Text("Uranus", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
            if (o.prive) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.VisibilityOff, null, tint = VioletPriveClair, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Onglet privé", color = VioletPriveClair, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ni historique, ni cookies, ni cache conservés à la fermeture. Captures d'écran bloquées.",
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.widthIn(max = 420.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
                    .clickable(onClick = onRecherche)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("Rechercher avec ${Navigateur.reglages.moteur.nom}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val raccourcis = if (frequents.isNotEmpty()) frequents.map { it.url to it.titre } else RACCOURCIS_DE_DEPART
            if (!o.prive) {
                Spacer(Modifier.height(28.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    maxItemsInEachRow = 4,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                ) {
                    raccourcis.forEach { (url, titre) -> Raccourci(url, titre) { Navigateur.charger(o, url) } }
                }
            }
            if (!o.prive && favoris.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Favoris", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    maxItemsInEachRow = 4,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                ) {
                    favoris.forEach { f -> Raccourci(f.url, f.titre) { Navigateur.charger(o, f.url) } }
                }
            }
            Spacer(Modifier.height(28.dp))
            val n = Navigateur.reglages.pisteursBloques
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (o.prive) 0.35f else 0.9f),
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().clickable { aller(Ecran.PROTECTION) }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Statistique(nombre(n.toLong()), "Pisteurs et pubs bloqués", Modifier.weight(1f))
                        Statistique(octets(n * 40_000L), "Données économisées", Modifier.weight(1f))
                        Statistique(duree(n * 50L), "Temps gagné", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (Navigateur.reglages.modeTor) "Mode Tor : " + when (com.thousandlabs.uranus.moteur.Tor.etat.value) {
                                com.thousandlabs.uranus.moteur.Tor.Etat.CONNECTE -> "connecté, adresse IP masquée"
                                com.thousandlabs.uranus.moteur.Tor.Etat.CONNEXION -> "connexion au réseau Tor…"
                                else -> "arrêté"
                            } else "Protection stricte, uBlock Origin et DNS chiffré actifs",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Raccourcis proposés tant qu'aucun site n'a été visité. */
private val RACCOURCIS_DE_DEPART = listOf(
    "https://www.youtube.com/" to "YouTube",
    "https://fr.wikipedia.org/" to "Wikipédia",
    "https://github.com/" to "GitHub",
    "https://web.whatsapp.com/" to "WhatsApp"
)

private fun nombre(n: Long) = "%,d".format(n).replace(',', ' ')

/** Estimation façon Brave : environ 40 Ko et 50 ms épargnés par élément bloqué. */
private fun octets(o: Long): String = when {
    o >= 1_000_000_000L -> "%.1f Go".format(o / 1e9)
    o >= 1_000_000L -> "%.1f Mo".format(o / 1e6)
    else -> "${o / 1000} Ko"
}

private fun duree(ms: Long): String {
    val s = ms / 1000
    return when {
        s >= 3600 -> "${s / 3600} h ${(s % 3600) / 60} min"
        s >= 60 -> "${s / 60} min"
        else -> "$s s"
    }
}

@Composable
private fun Statistique(valeur: String, libelle: String, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(valeur, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        Text(libelle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun Raccourci(url: String, titre: String, onClic: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp).clickable(onClick = onClic).padding(vertical = 4.dp)
    ) {
        Initiale(url, 48)
        Spacer(Modifier.height(6.dp))
        Text(
            titre.ifBlank { hote(url) }, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center
        )
    }
}

/** Menu principal (bouton à trois points). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuPrincipal(o: Onglet, aller: (Ecran) -> Unit, onFermer: () -> Unit) {
    val context = LocalContext.current
    var favori by remember { mutableStateOf(false) }
    LaunchedEffect(o.url) { favori = !o.accueil && withContext(Dispatchers.IO) { Navigateur.base.estFavori(o.url) } }
    ModalBottomSheet(onDismissRequest = onFermer, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            RangeeNavigation(o, onFermer)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FlowRow(
                maxItemsInEachRow = 4,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp)
            ) {
                Tuile(Icons.Outlined.Add, "Nouvel onglet") { Navigateur.nouvelOnglet(null, prive = false); onFermer() }
                Tuile(Icons.Outlined.VisibilityOff, "Onglet privé") { Navigateur.nouvelOnglet(null, prive = true); onFermer() }
                Tuile(Icons.Outlined.Bookmarks, "Favoris") { onFermer(); aller(Ecran.FAVORIS) }
                Tuile(Icons.Outlined.History, "Historique") { onFermer(); aller(Ecran.HISTORIQUE) }
                Tuile(Icons.Outlined.Download, "Téléchargements") { onFermer(); aller(Ecran.TELECHARGEMENTS) }
                Tuile(Icons.Outlined.Extension, "Extensions") { onFermer(); aller(Ecran.EXTENSIONS) }
                Tuile(Icons.Outlined.Shield, "Protection") { onFermer(); aller(Ecran.PROTECTION) }
                Tuile(Icons.Outlined.Settings, "Réglages") { onFermer(); aller(Ecran.REGLAGES) }
            }
            if (!o.accueil) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LigneAction(if (favori) Icons.Outlined.Star else Icons.Outlined.StarOutline, if (favori) "Retirer des favoris" else "Ajouter aux favoris", fleche = false) {
                    if (favori) Navigateur.base.retirerFavori(o.url) else Navigateur.base.ajouterFavori(o.url, o.titre)
                    Navigateur.annonce = if (favori) "Retiré des favoris" else "Ajouté aux favoris"
                    onFermer()
                }
                LigneAction(Icons.Outlined.FindInPage, "Rechercher dans la page", fleche = false) { Navigateur.recherchePage = true; onFermer() }
                LigneAction(Icons.AutoMirrored.Outlined.ChromeReaderMode, "Mode lecture", "L'article seul, sans publicité ni distraction", fleche = false) {
                    Navigateur.lecture(o); onFermer()
                }
                LigneAction(
                    Icons.Outlined.Translate,
                    if (o.traduit) "Afficher la page d'origine" else "Traduire en français",
                    "Traduction sur le téléphone, la page n'est envoyée à personne", fleche = false
                ) { Navigateur.traduire(o); onFermer() }
                LigneAction(Icons.Outlined.Computer, if (o.bureau) "Version mobile" else "Version ordinateur", fleche = false) {
                    Navigateur.basculerBureau(o); onFermer()
                }
                LigneAction(Icons.Outlined.Share, "Partager", fleche = false) { partagerTexte(context, o.url, o.titre); onFermer() }
                LigneAction(Icons.Outlined.PictureAsPdf, "Enregistrer en PDF", fleche = false) {
                    enregistrerPdf(context, o); onFermer()
                }
                LigneAction(Icons.AutoMirrored.Outlined.OpenInNew, "Ouvrir dans une autre application", fleche = false) {
                    Navigateur.ouvrirAppExterne(o.url); onFermer()
                }
            }
            val avecAction = Extensions.liste.filter { it.metaData.enabled }
            if (avecAction.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                avecAction.forEach { e ->
                    LigneAction(Icons.Outlined.Extension, e.metaData.name ?: e.id, "Ouvrir le panneau de l'extension", fleche = false) {
                        onFermer()
                        Navigateur.ouvrirPanneauExtension(e, o)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun androidx.compose.foundation.layout.FlowRowScope.Tuile(icone: androidx.compose.ui.graphics.vector.ImageVector, texte: String, onClic: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f).clickable(onClick = onClic).padding(vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(46.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(14.dp))
        ) { Icon(icone, null, tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(6.dp))
        Text(
            texte, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), textAlign = TextAlign.Center,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}

private fun enregistrerPdf(context: android.content.Context, o: Onglet) {
    Navigateur.annonce = "Création du PDF…"
    o.session.saveAsPdf().accept({ flux ->
        if (flux == null) { Navigateur.annonce = "PDF impossible pour cette page."; return@accept }
        Thread {
            try {
                val nom = (o.titre.ifBlank { hote(o.url) }).replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80) + ".pdf"
                val v = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nom)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Uranus")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)!!
                context.contentResolver.openOutputStream(uri)!!.use { sortie -> flux.use { it.copyTo(sortie) } }
                Navigateur.annonce = "PDF enregistré dans Téléchargements/Uranus"
            } catch (_: Exception) {
                Navigateur.annonce = "Enregistrement du PDF impossible."
            }
        }.start()
    }, { Navigateur.annonce = "PDF impossible pour cette page." })
}

/** Panneau du bouclier : état de la protection sur la page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanneauBouclier(o: Onglet, onFermer: () -> Unit) {
    val r = Navigateur.reglages
    ModalBottomSheet(onDismissRequest = onFermer) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (o.accueil) "Uranus" else hote(o.url), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${o.bloques} pisteur${if (o.bloques > 1) "s" else ""} bloqué${if (o.bloques > 1) "s" else ""} sur cette page",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!o.accueil && o.url.startsWith("http")) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Protection sur ce site", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            if (o.protectionCoupee) "Coupée : les pisteurs de ce site ne sont plus bloqués par Uranus."
                            else "Active. À couper seulement si le site ne fonctionne pas.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = !o.protectionCoupee,
                        onCheckedChange = { Navigateur.basculerProtectionSite(o) },
                        enabled = o.permissionPistage != null
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
            }
            if (!o.accueil) {
                Etat(
                    if (o.securise) Icons.Outlined.Lock else Icons.Outlined.NoEncryption,
                    if (o.securise) "Connexion chiffrée" else "Connexion non chiffrée",
                    if (o.securise) "Les échanges avec ce site ne peuvent pas être lus en chemin." else "Évitez d'y saisir des informations personnelles.",
                    o.securise
                )
            }
            Etat(Icons.Outlined.Shield, if (r.protectionStricte) "Protection stricte" else "Protection standard",
                "Pisteurs, mineurs de cryptomonnaie, empreinte numérique et cookies tiers isolés.", true)
            Etat(Icons.Outlined.Extension, if (Extensions.liste.any { it.id == Extensions.ID_UBLOCK && it.metaData.enabled }) "uBlock Origin actif" else "uBlock Origin inactif",
                "Publicités et scripts indésirables bloqués avant leur chargement.",
                Extensions.liste.any { it.id == Extensions.ID_UBLOCK && it.metaData.enabled })
            if (r.modeTor) {
                val t = com.thousandlabs.uranus.moteur.Tor.etat.value
                Etat(Icons.Outlined.Lock,
                    when (t) { com.thousandlabs.uranus.moteur.Tor.Etat.CONNECTE -> "Réseau Tor : connecté"; com.thousandlabs.uranus.moteur.Tor.Etat.CONNEXION -> "Réseau Tor : connexion en cours…"; else -> "Réseau Tor : arrêté" },
                    "Votre adresse IP et votre position sont masquées aux sites et à votre opérateur.",
                    t == com.thousandlabs.uranus.moteur.Tor.Etat.CONNECTE)
            } else {
                Etat(Icons.Outlined.Lock, "DNS chiffré : ${r.dns.nom}", "Votre opérateur ne voit plus les sites que vous visitez.", true)
            }
            Spacer(Modifier.height(8.dp))
            if (r.modeTor) {
                LigneAction(Icons.Outlined.Hub, "Nouvelle identité Tor", "Nouvelle adresse IP, cookies et cache effacés", fleche = false) {
                    onFermer(); Navigateur.nouvelleIdentite()
                }
            }
            Extensions.liste.firstOrNull { it.id == Extensions.ID_UBLOCK && it.metaData.enabled }?.let { e ->
                LigneAction(Icons.Outlined.Settings, "Ouvrir uBlock Origin pour ce site", "Couper le bloqueur de pubs ici (bouton d'alimentation), masquer un élément") {
                    onFermer(); Navigateur.ouvrirPanneauExtension(e, o)
                }
            }
        }
    }
}

@Composable
private fun Etat(icone: androidx.compose.ui.graphics.vector.ImageVector, titre: String, detail: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Icon(icone, null, tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(titre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Fenêtre d'une extension (panneau uBlock Origin…) affichée en bas de l'écran. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanneauExtension(o: Onglet) {
    ModalBottomSheet(
        onDismissRequest = { Navigateur.fermerPopup() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
                Icon(Icons.Outlined.Extension, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(o.titre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { Navigateur.fermerPopup() }) { Icon(Icons.Outlined.Close, "Fermer") }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(520.dp),
                factory = { ctx ->
                    GeckoView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        setSession(o.session)
                    }
                },
                onRelease = { it.releaseSession() }
            )
        }
    }
}
