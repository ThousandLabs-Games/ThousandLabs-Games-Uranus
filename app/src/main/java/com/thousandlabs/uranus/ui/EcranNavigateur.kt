package com.thousandlabs.uranus.ui

import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoEncryption
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.thousandlabs.uranus.donnees.Suggestion
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Onglet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/** Vue Gecko partagée, conservée pendant toute la vie de l'écran. */
object VueGecko {
    var vue: GeckoView? = null

    fun capturer(o: Onglet?) {
        val v = vue ?: return
        if (o == null || o.accueil) return
        runCatching {
            v.capturePixels().accept({ bmp: Bitmap? ->
                if (bmp != null) {
                    val l = 360
                    val h = (bmp.height * l / bmp.width.coerceAtLeast(1)).coerceAtMost(720)
                    o.miniature = Bitmap.createScaledBitmap(bmp, l, h.coerceAtLeast(1), true)
                    if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.i("UranusEssai", "Aperçu enregistré : ${o.url}")
                }
            }, { e -> if (com.thousandlabs.uranus.BuildConfig.ESSAI) android.util.Log.i("UranusEssai", "Aperçu impossible : $e") })
        }
    }
}

@Composable
fun EcranNavigateur(aller: (Ecran) -> Unit) {
    val o = Navigateur.courant ?: return
    val r = Navigateur.reglages
    var saisie by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var bouclier by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when {
            Navigateur.popupExtension != null -> Navigateur.fermerPopup()
            saisie -> saisie = false
            Navigateur.recherchePage -> { o.session.finder.clear(); Navigateur.recherchePage = false }
            Navigateur.pleinEcran -> o.session.exitFullScreen()
            o.peutRetour -> o.session.goBack()
            !o.accueil -> Navigateur.accueil(o)
            else -> aller(Ecran.QUITTER)
        }
    }

    val barre: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = (Navigateur.barreVisible || o.accueil || o.chargement) && !Navigateur.pleinEcran,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            BarreNavigation(
                o = o,
                enBas = r.barreEnBas,
                outils = r.barreOutils,
                onAdresse = { saisie = true },
                onOnglets = { VueGecko.capturer(o); aller(Ecran.ONGLETS) },
                onMenu = { menu = true },
                onBouclier = { bouclier = true }
            )
        }
    }

    val outils: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = r.barreOutils && (Navigateur.barreVisible || o.accueil || o.chargement) && !Navigateur.pleinEcran,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            BarreOutils(o, onOnglets = { VueGecko.capturer(o); aller(Ecran.ONGLETS) }, onMenu = { menu = true })
        }
    }

    // Aperçu de la page pour la liste des onglets, une fois le chargement terminé.
    LaunchedEffect(o.id, o.chargement, o.url) {
        if (!o.chargement && !o.accueil) { delay(1200); VueGecko.capturer(o) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (Navigateur.pleinEcran) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
            .imePadding()
    ) {
        if (!r.barreEnBas) barre()
        if (Navigateur.recherchePage) BarreRecherchePage(o)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            VuePage(o)
            if (o.accueil) Accueil(aller = aller, onRecherche = { saisie = true })
        }
        if (r.barreEnBas) barre()
        outils()
    }

    if (saisie) Saisie(o, onFermer = { saisie = false })
    if (menu) MenuPrincipal(o, aller = aller, onFermer = { menu = false })
    if (bouclier) PanneauBouclier(o, onFermer = { bouclier = false })
    Navigateur.popupExtension?.let { PanneauExtension(it) }
}

@Composable
private fun VuePage(o: Onglet) {
    val accentRafraichir = MaterialTheme.colorScheme.primary.toArgb()
    val fondRafraichir = MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val gecko = GeckoView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setAutofillEnabled(true)
            }
            VueGecko.vue = gecko
            // Tirer vers le bas, en haut de la page, pour recharger.
            androidx.swiperefreshlayout.widget.SwipeRefreshLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(gecko)
                setColorSchemeColors(accentRafraichir)
                setProgressBackgroundColorSchemeColor(fondRafraichir)
                setOnChildScrollUpCallback { _, _ ->
                    val c = Navigateur.courant
                    !Navigateur.reglages.tirerPourRecharger || c == null || c.accueil || c.dernierDefilement > 0 || Navigateur.pleinEcran
                }
                setOnRefreshListener {
                    Navigateur.courant?.session?.reload()
                    postDelayed({ isRefreshing = false }, 700)
                }
            }
        },
        update = {
            val v = VueGecko.vue ?: return@AndroidView
            if (v.session !== o.session) {
                v.releaseSession()
                v.setSession(o.session)
            }
        }
    )
    DisposableEffect(Unit) {
        onDispose {
            VueGecko.vue?.releaseSession()
            VueGecko.vue = null
        }
    }
}

@Composable
private fun BarreNavigation(
    o: Onglet,
    enBas: Boolean,
    outils: Boolean,
    onAdresse: () -> Unit,
    onOnglets: () -> Unit,
    onMenu: () -> Unit,
    onBouclier: () -> Unit
) {
    val fond = if (o.prive) VioletPrive else MaterialTheme.colorScheme.surfaceContainer
    Surface(color = fond, tonalElevation = 2.dp) {
        Column {
            if (o.chargement && !enBas) Progression(o)
            if (enBas) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (o.chargement && enBas) Progression(o)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(
                            if (o.prive) Color(0x33FFFFFF) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = onAdresse)
                        .pointerInput(o.id) {
                            // Glisser sur la barre : onglet suivant ou précédent.
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = {
                                    if (Navigateur.reglages.gestesBarre && kotlin.math.abs(total) > 120f) Navigateur.ongletVoisin(if (total < 0) 1 else -1)
                                },
                                onHorizontalDrag = { _, d -> total += d }
                            )
                        }
                        .padding(start = 4.dp, end = 12.dp)
                ) {
                    IconButton(onClick = onBouclier, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Shield, contentDescription = "Protection",
                                tint = if (o.prive) VioletPriveClair else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            if (o.bloques > 0) {
                                Text(
                                    if (o.bloques > 99) "99" else o.bloques.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 3.dp)
                                )
                            }
                        }
                    }
                    if (!o.accueil) {
                        Icon(
                            if (o.securise) Icons.Outlined.Lock else Icons.Outlined.NoEncryption,
                            contentDescription = if (o.securise) "Connexion sécurisée" else "Connexion non sécurisée",
                            tint = if (o.securise) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    if (o.prive) {
                        Icon(Icons.Outlined.VisibilityOff, null, tint = VioletPriveClair, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        if (o.accueil) (if (outils) "Rechercher ou saisir une adresse" else "Recherche ou adresse") else hote(o.url),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (o.accueil) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (!o.accueil) {
                        Icon(
                            if (o.chargement) Icons.Outlined.Close else Icons.Outlined.Refresh,
                            contentDescription = if (o.chargement) "Arrêter" else "Recharger",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clickable { if (o.chargement) o.session.stop() else o.session.reload() }
                        )
                    }
                }
                if (!outils) {
                    Spacer(Modifier.width(4.dp))
                    CompteurOnglets(o, onOnglets)
                    IconButton(onClick = onMenu) { Icon(Icons.Outlined.MoreVert, contentDescription = "Menu") }
                }
            }
        }
    }
}

/** Compteur d'onglets : un carré arrondi avec le nombre d'onglets ouverts. */
@Composable
private fun CompteurOnglets(o: Onglet, onOnglets: () -> Unit) {
    IconButton(onClick = onOnglets) {
        val n = Navigateur.onglets.count { it.prive == o.prive && !it.popup }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp)) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.6.dp, MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.size(22.dp)
            ) {}
            Text(if (n > 99) ":D" else n.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** Barre d'outils du bas, comme sur Brave : précédent, accueil, nouvel onglet, onglets, menu. */
@Composable
private fun BarreOutils(o: Onglet, onOnglets: () -> Unit, onMenu: () -> Unit) {
    val fond = if (o.prive) VioletPrive else MaterialTheme.colorScheme.surfaceContainer
    Surface(color = fond) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            IconButton(onClick = { o.session.goBack() }, enabled = o.peutRetour) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Page précédente")
            }
            IconButton(onClick = { Navigateur.accueil(o) }, enabled = !o.accueil) {
                Icon(Icons.Outlined.Home, contentDescription = "Accueil")
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(if (o.prive) VioletPriveClair else MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    .clickable { Navigateur.nouvelOnglet(null, prive = o.prive) }
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Nouvel onglet", tint = if (o.prive) VioletPrive else MaterialTheme.colorScheme.onPrimary)
            }
            CompteurOnglets(o, onOnglets)
            IconButton(onClick = onMenu) { Icon(Icons.Outlined.MoreVert, contentDescription = "Menu") }
        }
    }
}

@Composable
private fun Progression(o: Onglet) {
    LinearProgressIndicator(
        progress = { o.progression.coerceIn(5, 100) / 100f },
        modifier = Modifier.fillMaxWidth().height(2.dp),
        color = if (o.prive) VioletPriveClair else MaterialTheme.colorScheme.primary,
        trackColor = Color.Transparent,
        drawStopIndicator = {}
    )
}

/** Saisie d'adresse ou de recherche, avec suggestions. */
@Composable
private fun Saisie(o: Onglet, onFermer: () -> Unit) {
    val context = LocalContext.current
    val initial = if (o.accueil) "" else o.url
    var texte by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    var locales by remember { mutableStateOf<List<Suggestion>>(emptyList()) }
    var distantes by remember { mutableStateOf<List<String>>(emptyList()) }
    val focus = remember { FocusRequester() }
    val r = Navigateur.reglages

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(texte.text) {
        val t = texte.text.trim()
        if (t == initial || t.isEmpty()) { locales = emptyList(); distantes = emptyList(); return@LaunchedEffect }
        delay(120)
        locales = withContext(Dispatchers.IO) { Navigateur.base.suggestions(t) }
        val modele = r.moteur.suggestions
        distantes = if (r.suggestions && !o.prive && modele != null) withContext(Dispatchers.IO) {
            runCatching {
                val adresse = java.net.URL(modele.replace("%s", android.net.Uri.encode(t)))
                // En mode Tor, les suggestions passent elles aussi par Tor (jamais de connexion directe).
                val c = (if (r.modeTor) adresse.openConnection(java.net.Proxy(java.net.Proxy.Type.SOCKS, java.net.InetSocketAddress("127.0.0.1", com.thousandlabs.uranus.moteur.Tor.PORT)))
                    else adresse.openConnection()) as java.net.HttpURLConnection
                c.connectTimeout = 3000; c.readTimeout = 3000
                c.setRequestProperty("User-Agent", "Mozilla/5.0")
                val json = c.inputStream.use { String(it.readBytes()) }
                c.disconnect()
                val a = JSONArray(json).getJSONArray(1)
                List(a.length().coerceAtMost(6)) { a.getString(it) }
            }.getOrDefault(emptyList())
        } else emptyList()
    }

    fun valider(v: String) {
        Navigateur.ouvrir(v, o)
        onFermer()
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onFermer) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
                TextField(
                    value = texte,
                    onValueChange = { texte = it },
                    singleLine = true,
                    placeholder = { Text("Rechercher avec ${r.moteur.nom} ou saisir une adresse") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onGo = { valider(texte.text) }),
                    trailingIcon = {
                        if (texte.text.isNotEmpty()) IconButton(onClick = { texte = TextFieldValue("") }) { Icon(Icons.Outlined.Close, "Effacer") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier.weight(1f).focusRequester(focus)
                )
            }
            val colle = remember { lirePressePapiers(context)?.trim() }
            LazyColumn(Modifier.weight(1f)) {
                if (texte.text.isEmpty() || texte.text == initial) {
                    if (!o.accueil) {
                        item {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Puce(Icons.Outlined.ContentCopy, "Copier l'adresse") { copier(context, o.url); onFermer() }
                            }
                        }
                    }
                    if (!colle.isNullOrEmpty() && colle.length < 2000) {
                        item {
                            LigneAction(Icons.Outlined.ContentPaste, "Coller et aller", colle.take(80), fleche = false) { valider(colle) }
                        }
                    }
                }
                items(distantes) { s ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { valider(s) }.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(16.dp))
                        Text(s, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(
                            Icons.AutoMirrored.Outlined.CallMade, "Compléter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clickable { texte = TextFieldValue("$s ", TextRange(s.length + 1)) }
                        )
                    }
                }
                items(locales) { s ->
                    LigneSite(s.url, s.titre, onClic = { valider(s.url) }) {
                        Icon(
                            if (s.favori) Icons.Outlined.StarOutline else Icons.Outlined.History, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Puce(icone: androidx.compose.ui.graphics.vector.ImageVector, texte: String, onClic: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.clickable(onClick = onClic)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Icon(icone, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(texte, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BarreRecherchePage(o: Onglet) {
    var texte by remember { mutableStateOf("") }
    var resultat by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun chercher(sens: Int) {
        if (texte.isEmpty()) { o.session.finder.clear(); resultat = ""; return }
        o.session.finder.find(texte, sens).accept({ f ->
            resultat = if (f == null || !f.found) "0/0" else "${f.current}/${f.total}"
        }, { })
    }

    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            TextField(
                value = texte,
                onValueChange = { texte = it; chercher(0) },
                singleLine = true,
                placeholder = { Text("Rechercher dans la page") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { chercher(0) }),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f).focusRequester(focus)
            )
            Text(resultat, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = { chercher(GeckoSession.FINDER_FIND_BACKWARDS) }) { Icon(Icons.Outlined.KeyboardArrowUp, "Précédent") }
            IconButton(onClick = { chercher(0) }) { Icon(Icons.Outlined.KeyboardArrowDown, "Suivant") }
            IconButton(onClick = { o.session.finder.clear(); Navigateur.recherchePage = false }) { Icon(Icons.Outlined.Close, "Fermer") }
        }
    }
}

/** Boutons de navigation du menu : retour, avancer, accueil, recharger. */
@Composable
fun RangeeNavigation(o: Onglet, onFait: () -> Unit) {
    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        IconButton(enabled = o.peutRetour, onClick = { o.session.goBack(); onFait() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
        IconButton(enabled = o.peutAvancer, onClick = { o.session.goForward(); onFait() }) { Icon(Icons.AutoMirrored.Outlined.ArrowForward, "Avancer") }
        IconButton(onClick = { Navigateur.accueil(o); onFait() }) { Icon(Icons.Outlined.Home, "Accueil") }
        IconButton(enabled = !o.accueil, onClick = { o.session.reload(); onFait() }) { Icon(Icons.Outlined.Refresh, "Recharger") }
    }
}
