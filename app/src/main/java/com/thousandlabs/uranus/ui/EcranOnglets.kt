package com.thousandlabs.uranus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Onglet

@Composable
fun EcranOnglets(onRetour: () -> Unit, onVerrouPrive: (() -> Unit) -> Unit) {
    var prives by remember { mutableStateOf(Navigateur.courant?.prive ?: false) }
    val liste = Navigateur.onglets.filter { it.prive == prives && !it.popup }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
                    TabRow(
                        selectedTabIndex = if (prives) 1 else 0,
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.weight(1f)
                    ) {
                        Tab(selected = !prives, onClick = { prives = false }, text = {
                            Text("Onglets (${Navigateur.onglets.count { !it.prive && !it.popup }})")
                        }, icon = { Icon(Icons.Outlined.Tab, null) })
                        Tab(selected = prives, onClick = {
                            if (Navigateur.reglages.verrouOngletsPrives && Navigateur.reglages.codeVerrou.isNotEmpty()) onVerrouPrive { prives = true }
                            else prives = true
                        }, text = {
                            Text("Privés (${Navigateur.onglets.count { it.prive }})")
                        }, icon = { Icon(Icons.Outlined.VisibilityOff, null) })
                    }
                    if (liste.isNotEmpty()) {
                        IconButton(onClick = { Navigateur.fermerTout(prives) }) { Icon(Icons.Outlined.DeleteSweep, "Tout fermer") }
                    }
                }
                if (liste.isEmpty()) {
                    MessageVide(
                        if (prives) Icons.Outlined.VisibilityOff else Icons.Outlined.Tab,
                        if (prives) "Aucun onglet privé" else "Aucun onglet",
                        if (prives) "Les onglets privés ne gardent ni historique, ni cookies, ni cache." else "Ouvrez un nouvel onglet avec le bouton ci-dessous."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(liste, key = { it.id }) { o ->
                            CarteOnglet(o, actif = o === Navigateur.courant, onOuvrir = {
                                Navigateur.selectionner(o); onRetour()
                            }, onFermer = { Navigateur.fermer(o) })
                        }
                    }
                }
            }
            ExtendedFloatingActionButton(
                onClick = { Navigateur.nouvelOnglet(null, prives); onRetour() },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(if (prives) "Onglet privé" else "Nouvel onglet") },
                containerColor = if (prives) VioletPrive else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (prives) VioletPriveClair else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
            )
        }
    }
}

@Composable
private fun CarteOnglet(o: Onglet, actif: Boolean, onOuvrir: () -> Unit, onFermer: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (actif) BorderStroke(2.dp, if (o.prive) VioletPriveClair else MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOuvrir)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp)) {
                if (!o.accueil) Initiale(o.url, 20)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (o.accueil) "Nouvel onglet" else o.titre.ifBlank { hote(o.url) },
                    style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onFermer, modifier = Modifier.size(36.dp)) { Icon(Icons.Outlined.Close, "Fermer l'onglet", modifier = Modifier.size(18.dp)) }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                val m = o.miniature
                if (m != null) {
                    Image(m.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
                } else if (o.accueil) {
                    LogoUranus(56)
                } else {
                    Initiale(o.url, 56)
                }
            }
        }
    }
}
